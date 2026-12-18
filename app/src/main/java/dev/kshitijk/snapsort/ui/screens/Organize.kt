package dev.kshitijk.snapsort.ui.screens

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import dev.kshitijk.snapsort.SnapSortApplication
import dev.kshitijk.snapsort.classifier.Vision
import dev.kshitijk.snapsort.data.ScreenshotEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal fun names(items: List<ScreenshotEntity>) =
    items.flatMap { it.collections.lines() }.filter(String::isNotBlank).distinct().sorted()

@Composable
internal fun CollectionDialog(items: List<ScreenshotEntity>, selected: List<ScreenshotEntity>, close: () -> Unit) {
    val dao = SnapSortApplication.instance.database.screenshotDao()
    val scope = rememberCoroutineScope()
    var name by rememberSaveable { mutableStateOf("") }
    fun apply(value: String, add: Boolean) {
        scope.launch {
            withContext(Dispatchers.IO) { dao.collection(selected.map { it.id }, value, add) }
            close()
        }
    }
    AlertDialog(onDismissRequest = close, title = { Text("Collections") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(name, { name = it.filterNot(Char::isISOControl).take(48) },
                    singleLine = true, label = { Text("New collection") })
                names(items).forEach { value ->
                    val included = selected.all { value in it.collections.lines() }
                    TextButton({ apply(value, !included) }) {
                        Text((if (included) "Remove from " else "Add to ") + value)
                    }
                }
            }
        }, confirmButton = {
            TextButton({ apply(name.trim(), true) }, enabled = name.isNotBlank()) { Text("Add") }
        }, dismissButton = { TextButton(close) { Text("Cancel") } })
}

internal fun duplicates(items: List<ScreenshotEntity>): List<ScreenshotEntity> =
    items.filter { it.digest.isNotEmpty() }.groupBy { it.digest }.values.flatMap { copies ->
        // Keep one original, prioritizing personal edits. Never propose annotated copies.
        copies.sortedByDescending { it.favorite || it.note.isNotBlank() || it.collections.isNotBlank() ||
            it.reminder > 0 || it.isManualOverride }.drop(1).filter {
            !it.favorite && it.note.isBlank() && it.collections.isBlank() && it.reminder == 0L && !it.isManualOverride
        }
    }

@Composable
internal fun CleanupButton(selected: List<ScreenshotEntity>, all: List<ScreenshotEntity>, done: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val dao = SnapSortApplication.instance.database.screenshotDao()
    var ids by rememberSaveable { mutableStateOf(longArrayOf()) }
    var busy by remember { mutableStateOf(false) }
    val trash = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val removed = ids.toList()
            scope.launch {
                withContext(Dispatchers.IO) { removed.chunked(900).forEach(dao::forget) }
                done()
            }
        }
        ids = longArrayOf()
        busy = false
    }
    if (Build.VERSION.SDK_INT >= 30) {
        TextButton(enabled = !busy && selected.size in 1..200, onClick = {
            busy = true
            scope.launch {
                try {
                    val safe = withContext(Dispatchers.IO) {
                        val copies = all.filterNot { it in selected }.groupBy { it.digest }
                        selected.all { item ->
                            item.digest.isNotEmpty() &&
                                Vision.digest(context, Uri.parse(item.contentUriString)) == item.digest &&
                                copies[item.digest].orEmpty().any {
                                    Vision.digest(context, Uri.parse(it.contentUriString)) == item.digest
                                }
                        }
                    }
                    if (!safe) error("Original unavailable")
                    ids = selected.map { it.id }.toLongArray()
                    val request = MediaStore.createTrashRequest(context.contentResolver,
                        selected.map { Uri.parse(it.contentUriString) }, true)
                    trash.launch(IntentSenderRequest.Builder(request.intentSender).build())
                } catch (_: Exception) {
                    busy = false
                    Toast.makeText(context, "Couldn’t verify all copies. Check access and try again.", Toast.LENGTH_LONG).show()
                }
            }
        }) { Text(if (busy) "Checking…" else "Move to trash") }
    } else {
        TextButton(enabled = selected.size == 1, onClick = {
            val view = Intent(Intent.ACTION_VIEW, Uri.parse(selected.first().contentUriString))
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            try {
                context.startActivity(view)
            } catch (_: android.content.ActivityNotFoundException) {
                Toast.makeText(context, "No gallery app installed.", Toast.LENGTH_SHORT).show()
            } catch (_: SecurityException) {
                Toast.makeText(context, "Check photo access.", Toast.LENGTH_SHORT).show()
            }
        }) { Text("Open in Gallery") }
    }
}
