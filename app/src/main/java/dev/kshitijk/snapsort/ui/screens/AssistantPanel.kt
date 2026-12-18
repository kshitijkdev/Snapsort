package dev.kshitijk.snapsort.ui.screens

import android.content.*
import android.net.Uri
import android.os.PersistableBundle
import android.provider.CalendarContract
import android.util.Patterns
import android.widget.Toast
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import dev.kshitijk.snapsort.classifier.Insights
import dev.kshitijk.snapsort.data.Categories
import dev.kshitijk.snapsort.data.ScreenshotEntity
import java.text.DateFormat
import java.time.ZoneId
import java.util.Date

internal fun copyText(context: Context, text: String) {
    val clip = ClipData.newPlainText("SnapSort", text)
    clip.description.extras = PersistableBundle().apply { putBoolean("android.content.extra.IS_SENSITIVE", true) }
    context.getSystemService(ClipboardManager::class.java).setPrimaryClip(clip)
    if (android.os.Build.VERSION.SDK_INT < 33) Toast.makeText(context, "Copied", Toast.LENGTH_SHORT).show()
}

private fun Context.open(intent: Intent) {
    try { startActivity(intent) } catch (_: ActivityNotFoundException) {
        Toast.makeText(this, "No compatible app installed.", Toast.LENGTH_SHORT).show()
    } catch (_: SecurityException) {
        Toast.makeText(this, "This action is unavailable.", Toast.LENGTH_SHORT).show()
    }
}

@Composable
internal fun AssistantPanel(item: ScreenshotEntity) {
    val context = LocalContext.current
    val text = item.ocrText
    val summary = remember(item) { Insights.summary(item) }
    val date = remember(text) { Insights.eventDate(text) }
    val receipt = remember(text) { Insights.receipt(text) }
    if (summary.isNotBlank()) {
        Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.primaryContainer) {
            Column(Modifier.fillMaxWidth().padding(14.dp)) {
                Text("At a glance", style = MaterialTheme.typography.titleMedium)
                Text(summary)
                if (item.labels.isNotBlank() && !summary.contains(item.labels))
                    Text("Possible subjects · " + item.labels, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
    if (item.reminder != 0L) Text("Reminder · " + DateFormat.getDateTimeInstance().format(Date(item.reminder)))
    Row(Modifier.horizontalScroll(rememberScrollState())) {
        ReminderButton(item, date)
        TextButton({
            val intent = Intent(Intent.ACTION_INSERT, CalendarContract.Events.CONTENT_URI)
                .putExtra(CalendarContract.Events.TITLE, item.note.ifBlank { summary }.take(80).ifBlank { item.category })
            date?.let {
                val start = it.atTime(9, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
                intent.putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, start)
                intent.putExtra(CalendarContract.EXTRA_EVENT_END_TIME, start + 3600000)
            }
            context.open(intent)
        }) { Text("Add to calendar") }
        RuleButton(item)
    }
    if (receipt.isNotEmpty()) {
        Text("Possible receipt · check details", style = MaterialTheme.typography.titleMedium)
        receipt.forEach { (key, value) ->
            TextButton({ copyText(context, value) }) { Text("$key · $value   /   Copy") }
        }
    }
    if (item.qr.isNotBlank()) {
        Text("QR code", style = MaterialTheme.typography.titleMedium)
        SelectionContainer { Text(item.qr) }
        TextButton({ copyText(context, item.qr) }) { Text("Copy QR content") }
    }
    val actions = remember(text, item.qr) {
        val input = text + "\n" + item.qr
        buildList {
            Regex("""https?://[^\s<>]+""", RegexOption.IGNORE_CASE).findAll(input).take(4).forEach {
                val url = it.value.trimEnd('.', ',', ')')
                if (Patterns.WEB_URL.matcher(url).matches()) add("Open" to url)
            }
            val email = Patterns.EMAIL_ADDRESS.matcher(input)
            if (email.find()) add("Email" to email.group())
            Insights.dialCandidate(text)?.let { add("Dial" to it) }
            Regex("""[\w.-]+@[\w-]+\b(?!\.)""").find(input)?.let { add("Copy ID" to it.value) }
            Regex("""(?im)^address\s*:\s*(.+)$""").find(input)?.let { add("Map" to it.groupValues[1]) }
        }.distinct()
    }
    actions.forEach { (action, value) ->
        OutlinedButton({
            when (action) {
                "Open" -> context.open(Intent(Intent.ACTION_VIEW, Uri.parse(value)))
                "Email" -> context.open(Intent(Intent.ACTION_SENDTO, Uri.fromParts("mailto", value, null)))
                "Dial" -> context.open(Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", value, null)))
                "Map" -> context.open(Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=" + Uri.encode(value))))
                else -> copyText(context, value)
            }
        }) { Text("$action · $value", maxLines = 3) }
    }
}

@Composable
private fun RuleButton(item: ScreenshotEntity) {
    val prefs = LocalContext.current.getSharedPreferences("rules", Context.MODE_PRIVATE)
    var show by remember { mutableStateOf(false) }
    TextButton({ show = true }) { Text("Filing rules") }
    if (!show) return
    var keyword by remember { mutableStateOf("") }
    var names by remember { mutableStateOf(prefs.all.keys.sorted()) }
    var category by remember { mutableStateOf(item.category) }
    var expanded by remember { mutableStateOf(false) }
    AlertDialog(onDismissRequest = { show = false }, title = { Text("Filing rules") },
        text = {
            androidx.compose.foundation.lazy.LazyColumn {
                item {
                    Text("For new screenshots, the longest matching phrase wins. Manual changes always stay.")
                    OutlinedTextField(keyword, { keyword = it.take(80) }, label = { Text("Text contains") }, singleLine = true)
                    Box {
                        TextButton({ expanded = true }) { Text("File under · $category") }
                        DropdownMenu(expanded, { expanded = false }) {
                            Categories.ALL.forEach { name ->
                                DropdownMenuItem({ Text(name) }, { category = name; expanded = false })
                            }
                        }
                    }
                }
                items(names.size) { i ->
                    val name = names[i]
                    TextButton({
                        prefs.edit().remove(name).apply()
                        names = prefs.all.keys.sorted()
                    }) { Text("$name → " + prefs.getString(name, "") + " · Remove") }
                }
            }
        }, confirmButton = {
            TextButton({
                prefs.edit().putString(keyword.trim().lowercase(), category).apply()
                show = false
            }, enabled = keyword.isNotBlank()) { Text("Save rule") }
        }, dismissButton = { TextButton({ show = false }) { Text("Close") } })
}
