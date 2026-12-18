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
    onFavoritesClick: () -> Unit,
    onScreenshotClick: (ScreenshotEntity) -> Unit,
    onRequestPermission: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val wide = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp >= 720
    val recent = @Composable {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Recent", Modifier.weight(1f), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                TextButton(onSeeAllClick) { Text("See all") }
            }
            if (recentScreenshots.isEmpty()) {
                Text(if (isScanning) "Looking for screenshots…" else "New screenshots will appear here.",
                    color = colors.secondary, modifier = Modifier.padding(vertical = 20.dp))
            }
            recentScreenshots.chunked(2).forEach { pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(bottom = 10.dp)) {
                    pair.forEach { item ->
                        Box(Modifier.weight(1f).aspectRatio(.78f).clip(RoundedCornerShape(9.dp))
                            .background(colors.surfaceContainer).clickable { onScreenshotClick(item) }) {
                            AsyncImage(item.contentUriString, item.displayName, Modifier.fillMaxSize(),
                                alignment = Alignment.TopCenter, contentScale = ContentScale.Crop)
                            if (item.favorite) Icon(Icons.Default.Star, "Favorite",
                                Modifier.align(Alignment.TopEnd).padding(8.dp).background(Color(0xFFFFDF80),
                                    RoundedCornerShape(50)).padding(4.dp).size(18.dp), tint = Color(0xFF694200))
                        }
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
    }
    val categories = @Composable {
        Column {
            Text("Categories", Modifier.padding(vertical = 12.dp), fontSize = 26.sp,
                style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Categories.ALL.forEach { name ->
                val tint = getCategoryColor(name)
                Row(Modifier.fillMaxWidth().clickable { onCategoryClick(name) }.padding(vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Icon(getCategoryIcon(name), null, Modifier.background(tint.copy(alpha = .13f),
                        RoundedCornerShape(12.dp)).padding(10.dp), tint = tint)
                    Text(name, Modifier.weight(1f).padding(start = 14.dp), fontWeight = FontWeight.Medium)
                    Text((categoryCounts[name] ?: 0).toString(), color = colors.secondary)
                    Icon(Icons.Default.ChevronRight, null, tint = colors.secondary)
                }
                HorizontalDivider(color = colors.outlineVariant.copy(alpha = .45f))
            }
        }
    }
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.AutoAwesomeMotion, null, Modifier.size(28.dp), tint = colors.primary)
            Text("SnapSort", Modifier.padding(start = 10.dp), style = MaterialTheme.typography.headlineLarge, fontSize = 34.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.weight(1f))
            Text("${categoryCounts.values.sum()} saved", color = colors.secondary, style = MaterialTheme.typography.labelMedium)
            if (isScanning) CircularProgressIndicator(Modifier.padding(start = 14.dp).size(18.dp), strokeWidth = 2.dp)
        }
        Surface(onClick = onSearchClick, shape = RoundedCornerShape(10.dp), color = colors.primaryContainer) {
            Row(Modifier.fillMaxWidth().padding(17.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Search, null)
                Text("Search screenshots and notes", Modifier.padding(start = 12.dp))
            }
        }
        if (!permissionGranted) {
            Button(onRequestPermission) { Text("Allow screenshot access") }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(onFavoritesClick, Modifier.weight(1f).heightIn(min = 50.dp),
                shape = RoundedCornerShape(14.dp), contentPadding = PaddingValues(6.dp)) {
                Icon(Icons.Default.Star, null, tint = Color(0xFFEBA51A))
                Text(" Favorites")
            }
            FilledTonalButton(onNeedsReviewClick, Modifier.weight(1f).heightIn(min = 50.dp),
                shape = RoundedCornerShape(14.dp), contentPadding = PaddingValues(6.dp)) {
                Icon(Icons.Default.CheckBox, null)
                Text(" Review · $needsReviewCount")
            }
        }
        if (wide) Row(horizontalArrangement = Arrangement.spacedBy(28.dp)) {
            Box(Modifier.weight(1f)) { recent() }
            Box(Modifier.weight(1f)) { categories() }
        } else {
            recent()
            categories()
        }
    }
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
