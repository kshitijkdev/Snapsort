package dev.kshitijk.snapsort.classifier

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.util.Base64
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.label.ImageLabeling
import com.google.mlkit.vision.label.defaults.ImageLabelerOptions
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.devanagari.DevanagariTextRecognizerOptions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import java.security.MessageDigest

internal data class VisualData(val hindi: String, val labels: String, val qr: String,
    val digest: String, val signature: String)

internal object Vision {
    private val hindi by lazy { TextRecognition.getClient(DevanagariTextRecognizerOptions.Builder().build()) }
    private val codes by lazy {
        BarcodeScanning.getClient(BarcodeScannerOptions.Builder().setBarcodeFormats(Barcode.FORMAT_QR_CODE).build())
    }
    private val labeler by lazy { ImageLabeling.getClient(ImageLabelerOptions.DEFAULT_OPTIONS) }

    private inline fun optional(block: () -> String) = try {
        block()
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        ""
    }

    fun digest(context: Context, uri: Uri): String = optional {
        context.contentResolver.openInputStream(uri)?.use { stream ->
            val sha = MessageDigest.getInstance("SHA-256")
            val buf = ByteArray(32768)
            while (true) {
                val n = stream.read(buf)
                if (n < 0) break
                sha.update(buf, 0, n)
            }
            Base64.encodeToString(sha.digest(), Base64.NO_WRAP)
        }.orEmpty()
    }

    suspend fun analyze(context: Context, uri: Uri, bitmap: Bitmap, image: InputImage): VisualData {
        // Downsample in stages so text and edges influence each cell of the color grid.
        var tiny = bitmap
        while (tiny.width > 8 || tiny.height > 12) {
            val next = Bitmap.createScaledBitmap(tiny, maxOf(8, tiny.width / 2), maxOf(12, tiny.height / 2), true)
            if (tiny !== bitmap) tiny.recycle()
            tiny = next
        }
        if (tiny.width != 8 || tiny.height != 12) tiny = Bitmap.createScaledBitmap(tiny, 8, 12, true)
        val signature = buildString {
            for (y in 0..11) for (x in 0..7) {
                val rgb = tiny.getPixel(x, y)
                for (shift in 16 downTo 0 step 8) append(((rgb ushr shift) and 255).plus(32).toChar())
            }
        }
        if (tiny !== bitmap) tiny.recycle()
        val script = optional {
            hindi.process(image).await().text.lines().filter { line ->
                line.any { it.code in 0x0900..0x097F }
            }.joinToString("\n")
        }
        val qr = optional { codes.process(image).await().mapNotNull { it.rawValue }.distinct().joinToString("\n") }
        val labels = optional {
            labeler.process(image).await().filter { it.confidence >= .65f }
                .sortedByDescending { it.confidence }.take(6).joinToString(", ") { it.text }
        }
        return VisualData(script, labels, qr, digest(context, uri), signature)
    }
}
