package dev.kshitijk.snapsort.ui.screens

import android.net.Uri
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
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.surface
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            var selection by rememberSaveable { mutableStateOf(longArrayOf()) }
            var selecting by rememberSaveable { mutableStateOf(false) }
            var categories by remember { mutableStateOf(false) }
            fun finish() {
                selection = longArrayOf()
                selecting = false
                categories = false
            }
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
                IconButton(onClick = { if (selecting) finish() else onBackClick() }) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back"
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (selecting) "Select screenshots" else title,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    modifier = Modifier.weight(1f)
                )
                if (!selecting) TextButton({ selecting = true }) { Text("Select") }
            }

            LibraryFilters(items, selectedCategory, onCategoryFilterChange, favoritesOnly) { screenshots, active ->
                val selected = remember(selection, screenshots) {
                    val ids = selection.toSet()
                    screenshots.filter { it.id in ids }.map { it.id }.toSet()
                }
                if (selecting) {
                    Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        Text("${selected.size} selected", style = MaterialTheme.typography.labelLarge)
                        val all = selected.size == screenshots.size
                        TextButton({
                            selection = if (all) longArrayOf() else screenshots.map { it.id }.toLongArray()
                        }) { Text(if (all) "Clear" else "Select all") }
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
                            Text(if (add || selected.isEmpty()) "Favorite" else "Unfavorite")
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
                            text = if (active) "No screenshots match these filters." else if (favoritesOnly) "Tap the star on a screenshot to save it here." else "No screenshots found.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                } else {
                    val today = java.time.LocalDate.now()
                    val zone = java.time.ZoneId.systemDefault()
                    val days = remember(screenshots, zone) {
                        screenshots.groupBy { java.time.Instant.ofEpochMilli(it.dateTaken).atZone(zone).toLocalDate() }
                    }
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(104.dp),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        days.forEach { (date, group) ->
                            item(span = { GridItemSpan(maxLineSpan) }) {
                                val label = when (date) {
                                    today -> "Today"
                                    today.minusDays(1) -> "Yesterday"
                                    else -> date.format(java.time.format.DateTimeFormatter.ofPattern("d MMM yyyy"))
                                }
                                Text(label, Modifier.padding(vertical = 8.dp), style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold)
                            }
                            items(group, key = { it.id }) { screenshot ->
                                val checked = screenshot.id in selected
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(0.61f)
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
                                    Column {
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
