package dev.kshitijk.snapsort.classifier

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import dev.kshitijk.snapsort.data.Categories
import dev.kshitijk.snapsort.data.ProcessingState
import kotlinx.coroutines.tasks.await

data class ClassificationResult(
    val category: String,
    val tags: List<String>,
    val extractedText: String,
    val processingState: String,
    val labels: String = "",
    val qr: String = "",
    val digest: String = "",
    val signature: String = ""
)

object ScreenshotClassifier {

    const val VERSION = 4

    private val recognizer by lazy {
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    }

    private fun decodeSampledBitmapFromUri(context: Context, uri: Uri, reqWidth: Int = 1280, reqHeight: Int = 1280): Bitmap? {
        return try {
            val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, options)
            }

            var inSampleSize = 1
            val (height: Int, width: Int) = options.outHeight to options.outWidth
            if (height > reqHeight || width > reqWidth) {
                val halfHeight: Int = height / 2
                val halfWidth: Int = width / 2
                while (halfHeight / inSampleSize >= reqHeight || halfWidth / inSampleSize >= reqWidth) {
                    inSampleSize *= 2
                }
            }

            val decodeOptions = BitmapFactory.Options().apply {
                this.inSampleSize = inSampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }

            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOptions)
            }
        } catch (e: Exception) {
            null
        }
    }

    suspend fun processImage(context: Context, contentUriString: Uri): ClassificationResult {
        val bitmap = decodeSampledBitmapFromUri(context, contentUriString)
            ?: return ClassificationResult(
                category = Categories.OTHER,
                tags = emptyList(),
                extractedText = "",
                processingState = ProcessingState.FAILED
            )

        return try {
            val inputImage = InputImage.fromBitmap(bitmap, 0)
            val base = recognizer.process(inputImage).await().text
            val extra = Vision.analyze(context, contentUriString, bitmap, inputImage)
            val text = (base.lines() + extra.hindi.lines()).filter(String::isNotBlank).distinct().joinToString("\n")
            val rule = context.getSharedPreferences("rules", Context.MODE_PRIVATE).all.entries
                .filter { text.contains(it.key, ignoreCase = true) }.maxByOrNull { it.key.length }?.value as? String
            val result = classifyText(text)
            result.copy(category = rule ?: result.category,
                processingState = if (rule == null) result.processingState else ProcessingState.COMPLETED,
                labels = extra.labels, qr = extra.qr, digest = extra.digest, signature = extra.signature)
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            ClassificationResult(
                category = Categories.OTHER,
                tags = emptyList(),
                extractedText = "",
                processingState = ProcessingState.FAILED
            )
        } finally {
            bitmap.recycle()
        }
    }

    fun classifyText(text: String): ClassificationResult {
        if (text.isBlank()) {
            return ClassificationResult(
                category = Categories.OTHER,
                tags = emptyList(),
                extractedText = "",
                processingState = ProcessingState.COMPLETED
            )
        }

        val lowerText = text.lowercase()

        val medicalKeywords = listOf("doctor", "prescription", "rx", "hospital", "clinic", "mg", "tablet", "capsule", "patient", "blood test", "diagnosis", "pharmacy", "medicine", "dosage", "dr.", "lab report")
        val financeKeywords = listOf("payment", "bank", "transaction", "transfer", "paid", "credit", "debit", "balance", "upi", "invoice", "account", "$", "₹", "€", "£", "order total", "billing", "statement", "receipt", "subtotal")
        val shoppingKeywords = listOf("cart", "item", "checkout", "amazon", "flipkart", "order", "delivery", "shipping", "add to cart", "buy now", "discount", "promo", "price", "store", "walmart", "target")
        val foodKeywords = listOf("restaurant", "menu", "uber eats", "doordash", "zomato", "swiggy", "food", "ingredients", "recipe", "calories", "protein", "dish", "pizza", "burger", "coffee", "meal")
        val educationKeywords = listOf("lecture", "assignment", "chapter", "exam", "university", "school", "course", "grade", "quiz", "homework", "slides", "pdf", "professor", "study", "formula", "math")
        val travelKeywords = listOf("flight", "boarding pass", "hotel", "booking", "gate", "seat", "departure", "arrival", "ticket", "reservation", "airbnb", "maps", "destination", "airline", "train", "pnr")

        fun score(keywords: List<String>): Int {
            return keywords.count { lowerText.contains(it) }
        }

        val words = lowerText.replace(Regex("""[^\p{L}\p{N}]+"""), " ").trim()
        fun has(phrase: String) = " $words ".contains(" $phrase ")
        val foodHits = foodKeywords.count(::has)
        val usageSummary = has("screen time") || has("most used app categories")
        val rideSearch = has("searching cab drivers") || has("ride confirmation")
        val groceryShop = has("groceries") || has("grocery") ||
            (listOf("biscuits", "cereals", "juices", "grooming").count(::has) >= 2 &&
                (has("off") || has("see all")))
        val scores = mapOf(
            Categories.MEDICAL to score(medicalKeywords),
            Categories.FINANCE to score(financeKeywords),
            Categories.SHOPPING to score(shoppingKeywords) + (if (groceryShop) 4 else 0),
            Categories.FOOD to (if (foodHits >= 2 || has("recipe") || has("ingredients")) foodHits else 0),
            Categories.EDUCATION to score(educationKeywords),
            Categories.TRAVEL to score(travelKeywords) + (if (rideSearch) 5 else 0)
        )

        val maxEntry = scores.maxByOrNull { it.value }
        val topCategory = if (!usageSummary && maxEntry != null && maxEntry.value > 0) maxEntry.key else Categories.OTHER
        val topScore = maxEntry?.value ?: 0

        val tags = mutableListOf<String>()
        if (lowerText.contains("receipt") || lowerText.contains("total") || lowerText.contains("invoice")) tags.add("Receipt")
        if (lowerText.contains("prescription") || lowerText.contains("rx") || lowerText.contains("doctor")) tags.add("Prescription")
        if (lowerText.contains("ticket") || lowerText.contains("boarding pass") || lowerText.contains("flight")) tags.add("Ticket")
        if (lowerText.contains("assignment") || lowerText.contains("chapter") || lowerText.contains("document")) tags.add("Document")

        // If score is weak or 1 match only, flag for Needs Review
        val processingState = if (topScore in 1..2 && topCategory != Categories.OTHER) {
            ProcessingState.NEEDS_REVIEW
        } else {
            ProcessingState.COMPLETED
        }

        return ClassificationResult(
            category = topCategory,
            tags = tags.distinct(),
            extractedText = text,
            processingState = processingState
        )
    }
}
