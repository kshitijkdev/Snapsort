package dev.kshitijk.snapsort.ui.screens

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.sp
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import dev.kshitijk.snapsort.data.Categories
import dev.kshitijk.snapsort.data.ScreenshotEntity

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun GalleryScreen(
    title: String,
    items: List<ScreenshotEntity>,
    favoritesOnly: Boolean,
    onEdit: (List<Long>, Boolean?, String?) -> Unit,
    selectedCategory: String?,
    onCategoryFilterChange: (String?) -> Unit,
    onBackClick: () -> Unit,
    onScreenshotClick: (ScreenshotEntity) -> Unit,
    similar: Boolean = false,
    onSearch: (() -> Unit)? = null,
    onSettings: (() -> Unit)? = null,
    onLight: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val home = onSearch != null
    val dark = MaterialTheme.colorScheme.surface == dev.kshitijk.snapsort.ui.theme.DarkSurface
    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.surface
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            var collection by rememberSaveable { mutableStateOf<String?>(null) }
            var reminders by rememberSaveable { mutableStateOf(false) }
            var cleanup by rememberSaveable { mutableStateOf(false) }
            var chooseCollection by remember { mutableStateOf(false) }
            var showCollections by remember { mutableStateOf(false) }
            val groups = remember(items) { names(items) }
            val copies = remember(items) { duplicates(items) }
            val visible = remember(items, cleanup, collection, reminders) {
                when {
                    reminders -> items.filter { it.reminder > 0 }.sortedBy { it.reminder }
                    cleanup -> copies
                    collection != null -> items.filter { collection in it.collections.lines() }
                    else -> items
                }
            }
            var selection by rememberSaveable { mutableStateOf(longArrayOf()) }
            var selecting by rememberSaveable { mutableStateOf(false) }
            var categories by remember { mutableStateOf(false) }
            fun finish() {
                selection = longArrayOf()
                selecting = false
                categories = false
                chooseCollection = false
            }
            fun resetGroup() {
                collection = null
                reminders = false
                cleanup = false
                showCollections = false
                finish()
            }
            BackHandler(collection != null || cleanup || reminders) { resetGroup() }
            BackHandler(selecting) { finish() }
            fun toggle(id: Long) {
                selecting = true
                selection = if (id in selection) selection.filterNot { it == id }.toLongArray() else selection + id
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!home || selecting) IconButton(onClick = { if (selecting) finish() else if (collection != null || cleanup || reminders) resetGroup() else onBackClick() }) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back"
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (selecting) "Select screenshots" else if (reminders) "Reminders" else if (cleanup) "Duplicates" else collection ?: title,
                    maxLines = 1,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold,
                        fontSize = if (home && !selecting) 27.sp else 21.sp),
                    modifier = Modifier.weight(1f)
                )
                if (!selecting && home) {
                    if (androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp >= 360) IconButton(requireNotNull(onLight)) { Icon(Icons.Default.LightMode, "Use light theme") }
                    IconButton(requireNotNull(onSettings)) { Icon(Icons.Default.Settings, "Settings") }
                    IconButton(requireNotNull(onSearch)) { Icon(Icons.Default.Search, "Search") }
                }
                if (!selecting && !favoritesOnly && !home) Box {
                    IconButton({ showCollections = true }) { Icon(Icons.Default.FolderOpen, "Collections and cleanup") }
                    DropdownMenu(showCollections, { showCollections = false }) {
                        DropdownMenuItem({ Text("All screenshots") }, { resetGroup() })
                        DropdownMenuItem({ Text("Clean up duplicates · ${copies.size}") }, {
                            resetGroup()
                            cleanup = true
                            onCategoryFilterChange(null)
                        })
                        DropdownMenuItem({ Text("Reminders · " + items.count { it.reminder > 0 }) }, {
                            resetGroup()
                            reminders = true
                            onCategoryFilterChange(null)
                        })
                        groups.forEach { name ->
                            DropdownMenuItem({ Text(name) }, {
                                resetGroup()
                                collection = name
                                onCategoryFilterChange(null)
                            })
                        }
                        if (groups.isEmpty()) DropdownMenuItem({ Text("Select images to create a collection") },
                            { showCollections = false; selecting = true })
                    }
                }
                if (!selecting) TextButton({ selecting = true }, contentPadding = PaddingValues(6.dp)) { Text("Select", fontSize = 16.sp) }
            }

            if (!home && !favoritesOnly && !cleanup && !reminders && collection == null && !selecting) {
                Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    fun openGroup() {
                        resetGroup()
                        onCategoryFilterChange(null)
                    }
                    LibraryShortcut("Clean up", copies.size, Icons.Default.CleaningServices) {
                        openGroup()
                        cleanup = true
                    }
                    LibraryShortcut("Reminders", items.count { it.reminder > 0 }, Icons.Default.NotificationsNone) {
                        openGroup()
                        reminders = true
                    }
                    groups.forEach { name ->
                        LibraryShortcut(name, items.count { name in it.collections.lines() }, Icons.Default.Folder) {
                            openGroup()
                            collection = name
                        }
                    }
                }
            }
            if (cleanup) Text(
                if (copies.isEmpty()) "No spare copies found." else
                    "Exact copies only · ${copies.sumOf { it.size } / 1024} KB. One original stays. Select up to 200 copies to review.",
                Modifier.padding(horizontal = 16.dp), style = MaterialTheme.typography.bodySmall)
            LibraryFilters(visible, selectedCategory, onCategoryFilterChange, favoritesOnly) { screenshots, active ->
                val selected = remember(selection, screenshots) {
                    if (selection.isEmpty()) return@remember emptySet<Long>()
                    val ids = selection.toSet()
                    screenshots.filter { it.id in ids }.map { it.id }.toSet()
                }
                val picked = remember(selected, screenshots) { screenshots.filter { it.id in selected } }
                if (chooseCollection && picked.isNotEmpty()) CollectionDialog(items, picked) { finish() }
                if (selecting) {
                    Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        Text("${selected.size} selected", style = MaterialTheme.typography.labelLarge)
                        val all = selected.size == screenshots.size
                        TextButton({
                            selection = if (all) longArrayOf() else screenshots.map { it.id }.toLongArray()
                        }) { Text(if (all) "Clear" else "Select all") }
                        if (cleanup) CleanupButton(picked, items) { finish() }
                        else {
                            IconButton({ chooseCollection = true }, enabled = selected.isNotEmpty()) {
                                Icon(Icons.Default.CreateNewFolder, "Add to collection")
                            }
                            Box {
                                TextButton({ categories = true }, enabled = selected.isNotEmpty()) { Text("Categorize") }
                                DropdownMenu(categories, { categories = false }) {
                                    Categories.ALL.forEach { name ->
                                        DropdownMenuItem({ Text(name) }, {
                                            onEdit(selected.toList(), null, name)
                                            finish()
                                        })
                                    }
                                }
                            }
                            val add = screenshots.any { it.id in selected && !it.favorite }
                            TextButton({
                                onEdit(selected.toList(), add, null)
                                finish()
                            }, enabled = selected.isNotEmpty()) {
                                Icon(if (add || selected.isEmpty()) Icons.Default.StarBorder else Icons.Default.Star,
                                    if (add || selected.isEmpty()) "Favorite" else "Unfavorite")
                            }
                        }
                    }
                }

                // Thumbnail Grid
                if (screenshots.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = when {
                                active -> "No screenshots match these filters."
                                cleanup -> "All caught up."
                                reminders -> "Open a screenshot and tap Remind me to schedule a reminder."
                                similar -> "No other images indexed yet."
                                favoritesOnly -> "Tap the star on a screenshot to save it here."
                                else -> "No screenshots found."
                            },
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                } else {
                    val today = java.time.LocalDate.now()
                    val zone = java.time.ZoneId.systemDefault()
                    val days = remember(screenshots, zone, reminders, similar) {
                        if (similar) mapOf(today to screenshots)
                        else screenshots.groupBy { java.time.Instant.ofEpochMilli(if (reminders) it.reminder else it.dateTaken).atZone(zone).toLocalDate() }
                    }
                    LazyVerticalGrid(
                        columns = if (dark && androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp < 600) GridCells.Fixed(3) else GridCells.Adaptive(104.dp),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        days.forEach { (date, group) ->
                            item(span = { GridItemSpan(maxLineSpan) }) {
                                val label = if (similar) "Closest visual matches" else when (date) {
                                    today -> "Today"
                                    today.minusDays(1) -> "Yesterday"
                                    else -> date.format(java.time.format.DateTimeFormatter.ofPattern("d MMM yyyy"))
                                }
                                Text(label, Modifier.padding(vertical = 8.dp), style = if (dark) MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold)
                            }
                            items(group, key = { it.id }) { screenshot ->
                                val checked = screenshot.id in selected
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(if (dark) .67f else .61f)
                                        .combinedClickable(
                                            onClick = { if (selecting) toggle(screenshot.id) else onScreenshotClick(screenshot) },
                                            onLongClick = { toggle(screenshot.id) }
                                        ),
                                    border = if (checked) androidx.compose.foundation.BorderStroke(3.dp, MaterialTheme.colorScheme.primary) else null,
                                    shape = RoundedCornerShape(10.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceContainer
                                    )
                                ) {
                                    if (dark) Box(Modifier.fillMaxSize()) {
                                        AsyncImage(screenshot.contentUriString, screenshot.displayName,
                                            modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop,
                                            alignment = Alignment.TopCenter)
                                        if (selecting || screenshot.favorite) {
                                            val badge = if (selecting) {
                                                if (checked) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked
                                            } else Icons.Default.Star
                                            Icon(badge, if (selecting) "Selected $checked" else "Favorite",
                                                Modifier.align(Alignment.TopEnd).padding(4.dp)
                                                    .background(if (selecting) MaterialTheme.colorScheme.primary else Color(0xFFFFDE55),
                                                        RoundedCornerShape(50)).padding(2.dp).size(17.dp),
                                                tint = Color.Black)
                                        }
                                    } else Column {
                                        AsyncImage(
                                            model = Uri.parse(screenshot.contentUriString),
                                            contentDescription = screenshot.displayName,
                                            alignment = Alignment.TopCenter,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .weight(1f)
                                                .clip(RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp))
                                        )
                                        Column(modifier = Modifier.padding(8.dp)) {
                                            Text(
                                                text = (if (checked) "✓ " else "") + (if (screenshot.favorite) "★ " else "") + screenshot.category,
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = getCategoryColor(screenshot.category)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LibraryShortcut(label: String, count: Int, icon: androidx.compose.ui.graphics.vector.ImageVector, click: () -> Unit) {
    Surface(onClick = click, color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(12.dp)) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.primary)
            Text(label, style = MaterialTheme.typography.titleSmall)
            Text(count.toString(), color = MaterialTheme.colorScheme.secondary)
        }
    }
}
