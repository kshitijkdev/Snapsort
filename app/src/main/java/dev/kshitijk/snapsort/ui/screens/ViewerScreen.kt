package dev.kshitijk.snapsort.ui.screens

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import dev.kshitijk.snapsort.data.Categories
import dev.kshitijk.snapsort.data.ScreenshotEntity
import java.text.DateFormat
import java.util.Date

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ViewerScreen(
    screenshot: ScreenshotEntity?,
    items: List<ScreenshotEntity>,
    onSimilar: () -> Unit,
    onSaveNote: (Long, String) -> Unit,
    onFavorite: (Long, Boolean) -> Unit,
    onBackClick: () -> Unit,
    onCategoryChange: (Long, String) -> Unit,
    onUndoClick: () -> Unit,
    canUndo: Boolean
) {
    if (screenshot == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            TextButton(onBackClick) { Text("Return to library") }
        }
        return
    }
    val id = screenshot.id
    var details by rememberSaveable(id) { mutableStateOf(false) }
    var editing by rememberSaveable(id) { mutableStateOf(false) }
    var menu by remember { mutableStateOf(false) }
    var scale by remember(id) { mutableFloatStateOf(1f) }
    var offset by remember(id) { mutableStateOf(Offset.Zero) }
    var collect by remember { mutableStateOf(false) }
    var controls by remember(id) { mutableStateOf(true) }
    var failed by remember(id) { mutableStateOf(false) }
    val context = LocalContext.current
    DisposableEffect(controls) {
        val window = (context as? android.app.Activity)?.window
        val bars = androidx.core.view.WindowInsetsCompat.Type.systemBars()
        val controller = window?.let { androidx.core.view.WindowCompat.getInsetsController(it, it.decorView) }
        if (!controls) controller?.hide(bars)
        onDispose { if (!controls) controller?.show(bars) }
    }
    Box(Modifier.fillMaxSize().background(Color.Black)) {
        AsyncImage(
            model = screenshot.contentUriString, contentDescription = screenshot.displayName,
            contentScale = ContentScale.Fit,
            onError = { failed = true }, onSuccess = { failed = false },
            modifier = Modifier.fillMaxSize()
                .pointerInput(id) {
                    detectTapGestures(onTap = { controls = !controls }, onDoubleTap = { point ->
                        scale = if (scale == 1f) 2f else 1f
                        offset = (Offset(size.width / 2f, size.height / 2f) - point) * (scale - 1)
                    })
                }
                .pointerInput(id) {
                    detectTransformGestures { center, pan, zoom, _ ->
                        val next = (scale * zoom).coerceIn(1f, 6f)
                        val middle = Offset(size.width / 2f, size.height / 2f)
                        val position = offset + pan + (center - middle - offset) * (1 - next / scale)
                        val bound = middle * (next - 1)
                        offset = Offset(position.x.coerceIn(-bound.x, bound.x), position.y.coerceIn(-bound.y, bound.y))
                        scale = next
                    }
                }
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    translationX = offset.x
                    translationY = offset.y
                }
        )
        if (failed) Text("Original unavailable. Check photo access.", Modifier.align(Alignment.Center), color = Color.White)
        if (controls) Row(Modifier.fillMaxWidth().background(Color.Black.copy(alpha = .65f)),
            verticalAlignment = Alignment.CenterVertically) {
            IconButton(onBackClick) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = Color.White) }
            Text(screenshot.category, Modifier.weight(1f), color = Color.White)
            if (scale > 1f) TextButton({ scale = 1f; offset = Offset.Zero }) { Text("Reset zoom", color = Color.White) }
            IconButton({ onFavorite(id, !screenshot.favorite) }) {
                if (screenshot.favorite) Icon(Icons.Default.Star, "Remove favorite", tint = Color(0xFFFFD461))
                else Icon(Icons.Default.StarBorder, "Add favorite", tint = Color.White)
            }
        }
        if (controls) Button({ details = true }, Modifier.align(Alignment.BottomCenter).padding(12.dp)) {
            Icon(Icons.Default.KeyboardArrowUp, null)
            Text(" Details & text")
        }
    }
    if (details) ModalBottomSheet(onDismissRequest = { details = false },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(screenshot.displayName, style = MaterialTheme.typography.titleMedium)
            Text(DateFormat.getDateTimeInstance().format(Date(screenshot.dateTaken)))
            Row {
                TextButton({ collect = true }) { Text("Collections") }
                TextButton({ details = false; onSimilar() }, enabled = screenshot.signature.isNotBlank()) { Text("Find similar") }
            }
            if (screenshot.collections.isNotBlank()) Text(screenshot.collections.lines().joinToString(" · "))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(getCategoryIcon(screenshot.category), null, tint = getCategoryColor(screenshot.category))
                Text(screenshot.category, Modifier.weight(1f).padding(start = 8.dp))
                Box {
                    TextButton({ menu = true }) { Text("Change") }
                    DropdownMenu(menu, { menu = false }) {
                        Categories.ALL.forEach { name ->
                            DropdownMenuItem({ Text(name) }, {
                                menu = false
                                if (name != screenshot.category) onCategoryChange(id, name)
                            })
                        }
                    }
                }
            }
            if (canUndo) TextButton(onUndoClick) { Text("Undo category change") }
            HorizontalDivider()
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Note", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                TextButton({ editing = true }) { Text(if (screenshot.note.isEmpty()) "Add note" else "Edit note") }
            }
            if (screenshot.note.isNotEmpty()) Text(screenshot.note)
            HorizontalDivider()
            var showText by rememberSaveable(id) { mutableStateOf(false) }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(!showText, { showText = false }, { Text("Overview") })
                FilterChip(showText, { showText = true }, { Text("Extracted text") })
            }
            if (!showText) AssistantPanel(screenshot) else {
                val text = screenshot.ocrText
                if (text.isBlank()) Text("No text available yet.") else {
                    Row {
                        TextButton({
                            copyText(context, text)
                        }) { Icon(Icons.Default.ContentCopy, null); Text(" Copy all") }
                        TextButton({
                            val intent = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
                            context.startActivity(Intent.createChooser(intent, "Share extracted text"))
                        }) { Icon(Icons.Default.Share, null); Text(" Share text") }
                    }
                    SelectionContainer { Text(text, Modifier.padding(bottom = 12.dp)) }
                }
            }
        }
    }
    if (collect) CollectionDialog(items, listOf(screenshot)) { collect = false }
    if (editing) {
        var draft by rememberSaveable(id) { mutableStateOf(screenshot.note) }
        AlertDialog(onDismissRequest = { editing = false }, title = { Text("Note") },
            text = {
                OutlinedTextField(draft, { draft = it }, minLines = 3, maxLines = 7,
                    placeholder = { Text("Add a searchable note") })
            }, confirmButton = {
                TextButton({
                    onSaveNote(id, draft.trim())
                    editing = false
                }) { Text("Save") }
            }, dismissButton = { TextButton({ editing = false }) { Text("Cancel") } })
    }
}
