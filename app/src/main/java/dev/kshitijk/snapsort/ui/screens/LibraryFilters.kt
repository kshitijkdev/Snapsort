package dev.kshitijk.snapsort.ui.screens

import android.app.DatePickerDialog
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import dev.kshitijk.snapsort.data.Categories
import dev.kshitijk.snapsort.data.ScreenshotEntity
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

internal fun filterItems(
    items: List<ScreenshotEntity>, category: String?, favorites: Boolean,
    from: LocalDate?, untilInclusive: LocalDate?, zone: ZoneId = ZoneId.systemDefault()
): List<ScreenshotEntity> {
    val start = from?.atStartOfDay(zone)?.toInstant()?.toEpochMilli() ?: Long.MIN_VALUE
    val end = untilInclusive?.plusDays(1)?.atStartOfDay(zone)?.toInstant()?.toEpochMilli() ?: Long.MAX_VALUE
    return items.filter {
        (!favorites || it.favorite) && (category == null || it.category == category) &&
            it.dateTaken >= start && it.dateTaken < end
    }
}

@Composable
internal fun LibraryFilters(
    items: List<ScreenshotEntity>, category: String?, changeCategory: (String?) -> Unit,
    favoritesOnly: Boolean = false,
    content: @Composable (List<ScreenshotEntity>, Boolean) -> Unit
) {
    var favorites by rememberSaveable { mutableStateOf(false) }
    var from by rememberSaveable { mutableStateOf<LocalDate?>(null) }
    var to by rememberSaveable { mutableStateOf<LocalDate?>(null) }
    var menu by remember { mutableStateOf(false) }
    var picker by remember { mutableStateOf<String?>(null) }
    val active = favorites || category != null || from != null || to != null
    val format = remember { DateTimeFormatter.ofLocalizedDate(FormatStyle.SHORT) }
    var dateMenu by remember { mutableStateOf(false) }
    val dark = MaterialTheme.colorScheme.surface == dev.kshitijk.snapsort.ui.theme.DarkSurface
    val dateLabel = when {
        from != null && from == to -> if (from == LocalDate.now()) "Today" else format.format(from)
        from == LocalDate.now().minusDays(6) && to == LocalDate.now() -> "Last 7 days"
        from == LocalDate.now().minusDays(29) && to == LocalDate.now() -> "Last 30 days"
        from != null && to != null -> "${format.format(from)} – ${format.format(to)}"
        from != null -> "From ${format.format(from)}"
        to != null -> "To ${format.format(to)}"
        else -> "Date"
    }
    Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Pill("All", !active, dark) {
            favorites = false
            from = null
            to = null
            changeCategory(null)
        }
        if (!favoritesOnly) Pill("Favorites", favorites, dark, star = true) { favorites = !favorites }
        Box {
            Pill(category ?: "Category", category != null, dark, arrow = true) { menu = true }
            DropdownMenu(menu, { menu = false }) {
                (listOf(null) + Categories.ALL).forEach { name ->
                    DropdownMenuItem({ Text(name ?: "All categories") }, {
                        changeCategory(name)
                        menu = false
                    })
                }
            }
        }
        Box {
            Pill(dateLabel, from != null || to != null, dark, arrow = true) { dateMenu = true }
            DropdownMenu(dateMenu, { dateMenu = false }) {
                listOf("Today", "Last 7 days", "Last 30 days", "From", "To", "Clear dates").forEach { choice ->
                    DropdownMenuItem({ Text(choice) }, {
                        dateMenu = false
                        val today = LocalDate.now()
                        when (choice) {
                            "From", "To" -> picker = choice
                            "Clear dates" -> { from = null; to = null }
                            else -> {
                                to = today
                                from = today.minusDays(when (choice) {
                                    "Today" -> 0L
                                    "Last 7 days" -> 6L
                                    else -> 29L
                                })
                            }
                        }
                    })
                }
            }
        }
    }
    picker?.let { label ->
        val context = LocalContext.current
        DisposableEffect(label) {
            val first = label == "From"
            val initial = (if (first) from ?: to else to ?: from) ?: LocalDate.now()
            val dialog = DatePickerDialog(context, { _, y, m, d ->
                val date = LocalDate.of(y, m + 1, d)
                if (first) from = date else to = date
            }, initial.year, initial.monthValue - 1, initial.dayOfMonth)
            val zone = ZoneId.systemDefault()
            if (first) to?.let { dialog.datePicker.maxDate = it.atStartOfDay(zone).toInstant().toEpochMilli() }
            else from?.let { dialog.datePicker.minDate = it.atStartOfDay(zone).toInstant().toEpochMilli() }
            dialog.setButton(android.content.DialogInterface.BUTTON_NEUTRAL, "Clear") { _, _ ->
                if (first) from = null else to = null
            }
            dialog.setOnDismissListener { picker = null }
            dialog.show()
            onDispose { dialog.dismiss() }
        }
    }
    val filtered = remember(items, category, favorites, from, to) {
        if (active) filterItems(items, category, favorites, from, to) else items
    }
    content(filtered, active)
}

@Composable
private fun Pill(label: String, active: Boolean, dark: Boolean, star: Boolean = false,
                 arrow: Boolean = false, click: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(onClick = click, shape = CircleShape,
        color = if (active) colors.primary else colors.surface,
        contentColor = if (active) colors.onPrimary else colors.onSurface,
        border = if (active) null else androidx.compose.foundation.BorderStroke(1.dp, colors.outline)) {
        Row(Modifier.heightIn(min = 34.dp).padding(horizontal = if (label == "All") 16.dp else 10.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(label, fontSize = 14.sp, fontWeight = if (active) FontWeight.Bold else FontWeight.Normal)
            if (arrow) Icon(Icons.Default.KeyboardArrowDown, null, Modifier.size(16.dp))
            if (star) Icon(Icons.Default.Star, null, Modifier.size(16.dp),
                tint = if (active && dark) Color.Black else Color(0xFFFFBD26))
        }
    }
}
