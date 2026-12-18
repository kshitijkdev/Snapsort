package dev.kshitijk.snapsort.ui.screens

import android.app.DatePickerDialog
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
    Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box {
            FilterChip(category != null, { menu = true }, { Text(category ?: "Category") })
            DropdownMenu(menu, { menu = false }) {
                (listOf(null) + Categories.ALL).forEach { name ->
                    DropdownMenuItem({ Text(name ?: "All categories") }, {
                        changeCategory(name)
                        menu = false
                    })
                }
            }
        }
        if (!favoritesOnly) FilterChip(favorites, { favorites = !favorites }, { Text("Favorites") },
            leadingIcon = { Icon(Icons.Default.Star, null, Modifier.size(18.dp)) })
        FilterChip(from != null, { picker = "From" }, { Text(from?.let { "From ${format.format(it)}" } ?: "From") })
        FilterChip(to != null, { picker = "To" }, { Text(to?.let { "To ${format.format(it)}" } ?: "To") })
        if (active) TextButton({
            favorites = false
            from = null
            to = null
            changeCategory(null)
        }) { Text("Reset") }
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
