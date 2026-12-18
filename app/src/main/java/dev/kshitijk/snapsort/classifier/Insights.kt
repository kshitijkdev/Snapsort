package dev.kshitijk.snapsort.classifier

import dev.kshitijk.snapsort.data.ScreenshotEntity
import java.time.*
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

object Insights {
    private val currency = Regex("""(?i)(?:₹|rs\.?|inr|\$|usd|€|£)\s*[\d,]+(?:\.\d{1,2})?""")
    private val ref = Regex("""(?i)\b(?:utr|upi ref(?:erence)?|txn|transaction|invoice|order)(?:\s*(?:no\.?|id|number))?[\s:#-]+([a-z0-9-]*\d[a-z0-9-]{3,})""")
    private val date = Regex("""(?i)\b(?:\d{4}-\d{2}-\d{2}|\d{1,2}[-/.]\d{1,2}[-/.]\d{4}|\d{1,2}\s+[a-z]{3,9},?\s+\d{4})\b""")
    private val dates = listOf("uuuu-MM-dd", "d/M/uuuu", "d-M-uuuu", "d.M.uuuu", "d MMM uuuu", "d MMMM uuuu")
        .map { java.time.format.DateTimeFormatterBuilder().parseCaseInsensitive().appendPattern(it)
            .toFormatter(Locale.ENGLISH).withResolverStyle(java.time.format.ResolverStyle.STRICT) }
    fun eventDate(text: String): LocalDate? = date.findAll(text).firstNotNullOfOrNull { hit ->
        dates.firstNotNullOfOrNull { runCatching { LocalDate.parse(hit.value.replace(",", ""), it) }.getOrNull() }
    }

    private val phone = Regex("""(?<!\d)(?:\+\d{1,3}[ -]?)?(?:\d[ -]?){9}\d(?!\d)""")
    private val notPhone = Regex("""(?i)\b(utr|txn|transaction|invoice|order|reference|ref|account|tracking|total|payment|amount|otp|inr)\b|[₹$]""")
    fun dialCandidate(text: String): String? = text.lineSequence()
        .filterNot { notPhone.containsMatchIn(it) || it.contains("://") }
        .mapNotNull { phone.find(it)?.value }.firstOrNull()

    fun receipt(text: String): Map<String, String> {
        val lines = text.lines()
        val total = lines.lastOrNull { Regex("""(?i)\b(total|paid|amount|payment)\b""").containsMatchIn(it) &&
            !it.contains("sub", true) && currency.containsMatchIn(it) }
        val amount = currency.find(total ?: text)?.value
        val reference = ref.find(text)?.groupValues?.get(1)
        if (amount == null && reference == null) return emptyMap()
        val merchant = lines.firstOrNull { Regex("""(?i)^(paid to|merchant|payee|seller)\b""").containsMatchIn(it) }
        return listOf("Amount" to amount, "Reference" to reference,
            "Payee" to merchant?.replaceFirst(Regex("""(?i)^(paid to|merchant|payee|seller)\s*:?\s*"""), ""),
            "Date" to date.find(text)?.value).mapNotNull { (k,v) ->
                if (v.isNullOrBlank()) null else k to v
            }.toMap()
    }

    private fun colors(signature: String): String {
        if (signature.length != 288) return ""
        val counts = mutableMapOf<String, Int>()
        for (i in signature.indices step 3) {
            val r = signature[i].code - 32
            val g = signature[i+1].code - 32
            val b = signature[i+2].code - 32
            val high = maxOf(r, g, b)
            val color = when {
                high < 50 -> "black"
                high - minOf(r, g, b) < 30 -> if (high > 220) "white" else "gray"
                high == g && b > .8 * g -> "teal"
                high == g -> "green"
                high == b -> if (r > .6 * b) "purple" else "blue"
                g > .8 * r -> "yellow"
                b > .6 * r -> "pink"
                g > .5 * r -> "orange"
                else -> "red"
            }
            counts[color] = (counts[color] ?: 0) + 1
        }
        return counts.entries.filter { it.value >= 5 }.sortedByDescending { it.value }
            .take(3).joinToString(", ") { it.key }
    }

    fun summary(item: ScreenshotEntity): String {
        val lines = item.ocrText.lineSequence().map { it.trim() }
            .filter { it.length >= 4 && it.any(Char::isLetter) }.distinct().toList()
        if (lines.isEmpty()) return item.labels.takeIf { it.isNotBlank() }?.let { "Possible subjects · $it" }
            ?: if (item.qr.isNotBlank()) "QR code" else colors(item.signature).let {
                if (it.isBlank()) "" else "Dominant colors · $it"
            }
        val priority = Regex("""(?i)payment|amount|total|due|expires|deadline|meeting|flight|ticket|order|booking|delivery|appointment|exam|invoice""")
        val chosen = lines.withIndex().sortedByDescending { (i, line) ->
            (if (i == 0) 4 else 0) + (if (priority.containsMatchIn(line)) 3 else 0) +
                (if (date.containsMatchIn(line) || currency.containsMatchIn(line)) 3 else 0) +
                (if (line.length in 15..120) 1 else 0)
        }.take(3).sortedBy { it.index }.joinToString(" · ") { it.value.take(100) }
        return chosen.take(260)
    }

    fun distance(a: ScreenshotEntity, b: ScreenshotEntity): Double {
        if (a.signature.isEmpty() || a.signature.length != b.signature.length) return Double.MAX_VALUE
        val pixels = a.signature.indices.sumOf { abs(a.signature[it] - b.signature[it]) }.toDouble() / a.signature.length
        val common = a.labels.split(", ").filter(String::isNotBlank).intersect(b.labels.split(", ").toSet())
        // Similar pale backgrounds alone should not equate a document with a blank loading screen.
        val linesA = a.ocrText.count { it == '\n' }
        val linesB = b.ocrText.count { it == '\n' }
        val layout = 18.0 * abs(linesA - linesB) / (1 + maxOf(linesA, linesB))
        val category = if (a.category != "Other" && a.category == b.category) .45 else 0.0
        return (pixels + layout) / (1 + .25 * common.size + category)
    }

    private val filler = "please where is was are were do you can get all containing a an the that my me show find with from of in for to on at screenshots screenshot saved i took last containing about".split(" ").toSet()
    private val aliases = mapOf(
        "payment" to listOf("paid", "transaction", "receipt", "upi", "payment"),
        "payments" to listOf("finance", "payment"), "tickets" to listOf("ticket", "boarding"),
        "flight" to listOf("flight", "boarding pass"), "food" to listOf("food", "restaurant"),
        "shoe" to listOf("shoe", "sneaker"), "shoes" to listOf("shoe", "sneaker"),
        "photos" to listOf("photo", "photograph"), "bills" to listOf("bill","invoice","receipt")
    )
    fun search(items: List<ScreenshotEntity>, input: String, today: LocalDate = LocalDate.now(),
               zone: ZoneId = ZoneId.systemDefault()): List<ScreenshotEntity> {
        if (input.isBlank()) return emptyList()
        var q = input.lowercase().trim()
        val week = today.with(DayOfWeek.MONDAY)
        val month = today.withDayOfMonth(1)
        val windows = mapOf("last week" to (week.minusWeeks(1) to week), "this week" to (week to week.plusWeeks(1)),
            "last month" to (month.minusMonths(1) to month), "this month" to (month to month.plusMonths(1)),
            "yesterday" to (today.minusDays(1) to today), "today" to (today to today.plusDays(1)))
        val window = windows.entries.firstOrNull { q.contains(it.key) }
        if (window != null) q = q.replace(window.key, " ")
        val favorite = Regex("""\bfavou?rites?\b""")
        val starred = favorite.containsMatchIn(q)
        q = q.replace(favorite, " ")
        val tokens = q.replace(",", "").split(Regex("""[^\p{L}\p{M}\p{N}._-]+""")).filter { it.isNotBlank() && it !in filler }
        val terms = if (tokens.isEmpty() && !starred && window == null) listOf(input.trim().lowercase()) else tokens
        val numbers = terms.filter { it.all(Char::isDigit) }.associateWith {
            Regex("(?<![0-9])$it(?![0-9])")
        }
        return items.filter { item ->
            if (starred && !item.favorite) return@filter false
            if (window != null) {
                val day = Instant.ofEpochMilli(item.dateTaken).atZone(zone).toLocalDate()
                if (day < window.value.first || day >= window.value.second) return@filter false
            }
            val body = listOf(colors(item.signature), item.note, item.category, item.displayName, item.tags, item.ocrText,
                item.labels, item.collections, item.qr).joinToString(" ").lowercase().replace(",", "")
            terms.all { term ->
                if (term in numbers) numbers.getValue(term).containsMatchIn(body)
                else (aliases[term] ?: listOf(term)).any { body.contains(it) }
            }
        }
    }
}
