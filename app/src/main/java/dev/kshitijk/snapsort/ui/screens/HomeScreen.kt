package dev.kshitijk.snapsort.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import dev.kshitijk.snapsort.data.Categories
import dev.kshitijk.snapsort.data.ScreenshotEntity
import dev.kshitijk.snapsort.ui.theme.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HomeScreen(
    recentScreenshots: List<ScreenshotEntity>,
    categoryCounts: Map<String, Int>,
    needsReviewCount: Int,
    isScanning: Boolean,
    permissionGranted: Boolean,
    onSearchClick: () -> Unit,
    onCategoryClick: (String) -> Unit,
    onSeeAllClick: () -> Unit,
    onNeedsReviewClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onScreenshotClick: (ScreenshotEntity) -> Unit,
    onRequestPermission: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val round = RoundedCornerShape(12.dp)
    Surface(modifier = modifier.fillMaxSize(), color = colors.surface) {
        Column(Modifier.fillMaxSize()) {
            Column(
                Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Desk", Modifier.weight(1f), fontSize = 32.sp, fontWeight = FontWeight.Bold)
                    IconButton(onClick = onSettingsClick, modifier = Modifier.background(colors.surfaceContainerLow, RoundedCornerShape(50))) {
                        Icon(Icons.Default.Tune, "Settings")
                    }
                }
                val status = if (!permissionGranted) "access needed" else if (isScanning) "scanning" else "scanning idle"
                Text("${categoryCounts.values.sum()} indexed · $needsReviewCount need review · $status",
                    fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall, color = colors.secondary)
                if (!permissionGranted) {
                    TextButton(onClick = onRequestPermission) { Text("Allow photo access") }
                }
                HorizontalDivider(Modifier.padding(vertical = 16.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("RECENTLY FILED", Modifier.weight(1f), style = MaterialTheme.typography.labelMedium)
                    TextButton(onClick = onSeeAllClick) { Text("See all") }
                }
                if (recentScreenshots.isEmpty()) {
                    Text(if (permissionGranted) "Take a screenshot to get started." else "Grant photo access to view screenshots.",
                        Modifier.padding(vertical = 16.dp), color = colors.secondary)
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        for (item in recentScreenshots.take(3)) {
                            Column(Modifier.weight(1f).clickable { onScreenshotClick(item) }) {
                                AsyncImage(model = item.contentUriString, contentDescription = item.displayName,
                                    contentScale = ContentScale.Crop, modifier = Modifier.fillMaxWidth().aspectRatio(0.75f)
                                        .clip(round).background(colors.surfaceContainerLow).border(1.dp, colors.outline, round))
                                Text(categoryCode(item.category) + " · " + SimpleDateFormat("d MMM", Locale.getDefault()).format(Date(item.dateTaken)),
                                    fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.labelSmall)
                                Text(item.displayName, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                    color = colors.secondary, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                        repeat(3 - minOf(3, recentScreenshots.size)) { Spacer(Modifier.weight(1f)) }
                    }
                }
                Spacer(Modifier.height(24.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("INDEX DRAWERS", style = MaterialTheme.typography.labelMedium)
                    Text("7 CATEGORIES", fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.labelSmall)
                }
                Spacer(Modifier.height(8.dp))
                Column(Modifier.fillMaxWidth().clip(round).background(colors.surfaceContainerLow).border(1.dp, colors.outline, round)) {
                    Categories.ALL.forEachIndexed { index, category ->
                        Row(Modifier.fillMaxWidth().clickable { onCategoryClick(category) }.heightIn(min = 52.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            Spacer(Modifier.width(3.dp).height(52.dp).background(getCategoryColor(category)))
                            Text(categoryCode(category), Modifier.padding(horizontal = 12.dp), fontFamily = FontFamily.Monospace,
                                style = MaterialTheme.typography.labelSmall, color = colors.secondary)
                            Text(category, Modifier.weight(1f))
                            Text((categoryCounts[category] ?: 0).toString(), Modifier.padding(horizontal = 14.dp),
                                style = MaterialTheme.typography.titleLarge)
                        }
                        if (index < Categories.ALL.lastIndex) HorizontalDivider(color = colors.outline)
                    }
                }
            }
            HorizontalDivider(color = colors.outline)
            Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(Modifier.fillMaxWidth().clip(round).background(colors.surfaceContainerLow).border(1.dp, colors.outline, round)
                    .clickable(onClick = onSearchClick).heightIn(min = 48.dp).padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Search, null)
                    Text("Search screenshot text", Modifier.padding(start = 10.dp), color = colors.secondary)
                }
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(50)).background(colors.surfaceContainer).padding(4.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f).background(colors.primaryContainer, RoundedCornerShape(50)).heightIn(min = 48.dp),
                        contentAlignment = Alignment.Center) { Text("Desk", color = colors.onPrimaryContainer) }
                    TextButton(onClick = onSearchClick, modifier = Modifier.weight(1f)) { Text("Search") }
                    TextButton(onClick = onNeedsReviewClick, modifier = Modifier.weight(1f)) {
                        Text(if (needsReviewCount > 0) "Review $needsReviewCount" else "Review")
                    }
                }
            }
        }
    }
}

private fun categoryCode(category: String) = when (category) {
    Categories.SHOPPING -> "SHP"
    Categories.FOOD -> "FOD"
    Categories.TRAVEL -> "TRV"
    else -> category.take(3).uppercase(Locale.ROOT)
}

fun getCategoryIcon(category: String): ImageVector {
    return when (category) {
        Categories.MEDICAL -> Icons.Default.LocalHospital
        Categories.SHOPPING -> Icons.Default.ShoppingBag
        Categories.FOOD -> Icons.Default.Fastfood
        Categories.EDUCATION -> Icons.Default.School
        Categories.FINANCE -> Icons.Default.AccountBalanceWallet
        Categories.TRAVEL -> Icons.Default.FlightTakeoff
        else -> Icons.Default.Folder
    }
}

@Composable
fun getCategoryColor(category: String): Color {
    if (MaterialTheme.colorScheme.surface == dev.kshitijk.snapsort.ui.theme.DarkSurface) {
        return when (category) {
            Categories.MEDICAL -> Color(0xFF83DACE)
            Categories.SHOPPING -> Color(0xFFFFAFA0)
            Categories.FOOD -> Color(0xFFFFCA88)
            Categories.EDUCATION -> Color(0xFFADC7FF)
            Categories.FINANCE -> Color(0xFF94DEAC)
            Categories.TRAVEL -> Color(0xFF91CBFF)
            else -> Color(0xFFC2CBD6)
        }
    }
    return when (category) {
        Categories.MEDICAL -> MedicalColor
        Categories.SHOPPING -> ShoppingColor
        Categories.FOOD -> FoodColor
        Categories.EDUCATION -> EducationColor
        Categories.FINANCE -> FinanceColor
        Categories.TRAVEL -> TravelColor
        else -> OtherColor
    }
}
