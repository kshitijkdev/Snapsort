package dev.kshitijk.snapsort

import android.Manifest
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.foundation.layout.*
import androidx.navigation.compose.currentBackStackEntryAsState
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material.icons.automirrored.filled.FactCheck
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import dev.kshitijk.snapsort.ui.theme.Appearance
import androidx.compose.foundation.background
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.core.content.ContextCompat
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import dev.kshitijk.snapsort.scanner.MediaStoreObserver
import dev.kshitijk.snapsort.ui.screens.GalleryScreen
import dev.kshitijk.snapsort.ui.screens.HomeScreen
import dev.kshitijk.snapsort.ui.screens.NeedsReviewScreen
import dev.kshitijk.snapsort.ui.screens.SearchScreen
import dev.kshitijk.snapsort.ui.screens.SettingsScreen
import dev.kshitijk.snapsort.ui.screens.ViewerScreen
import dev.kshitijk.snapsort.ui.theme.SnapSortTheme
import dev.kshitijk.snapsort.ui.viewmodel.MainViewModel
import dev.kshitijk.snapsort.ui.viewmodel.MainViewModelFactory

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels {
        MainViewModelFactory((application as SnapSortApplication).repository)
    }

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val isGranted = permissions.values.any { it }
        viewModel.updatePermissionStatus(isGranted)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        checkAndRequestPermissions()

        setContent {
            val prefs = remember { getSharedPreferences("appearance", MODE_PRIVATE) }
            var appearance by remember {
                mutableStateOf(Appearance.entries.find { it.name == prefs.getString("theme", null) } ?: Appearance.System)
            }
            val dark = when (appearance) {
                Appearance.System -> isSystemInDarkTheme()
                Appearance.Light -> false
                Appearance.Dark -> true
            }
            androidx.compose.runtime.SideEffect {
                androidx.core.view.WindowCompat.getInsetsController(window, window.decorView).apply {
                    isAppearanceLightStatusBars = !dark
                    isAppearanceLightNavigationBars = !dark
                }
            }
            SnapSortTheme(darkTheme = dark) {
                val scope = rememberCoroutineScope()
                DisposableEffect(Unit) {
                    val observer = MediaStoreObserver(
                        context = this@MainActivity,
                        repository = (application as SnapSortApplication).repository,
                        scope = scope
                    )
                    contentResolver.registerContentObserver(
                        MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                        true,
                        observer
                    )
                    onDispose {
                        contentResolver.unregisterContentObserver(observer)
                    }
                }

                Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface).safeDrawingPadding()) {
                    MainAppContent(
                        appearance = appearance,
                        onAppearanceChange = {
                            appearance = it
                            prefs.edit().putString("theme", it.name).apply()
                        },
                        viewModel = viewModel,
                        onRequestPermission = { checkAndRequestPermissions() }
                    )
                }
            }
        }
    }

    private fun checkAndRequestPermissions() {
        val permissionsToRequest = when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE -> arrayOf(
                Manifest.permission.READ_MEDIA_IMAGES,
                Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED
            )
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> arrayOf(
                Manifest.permission.READ_MEDIA_IMAGES
            )
            else -> arrayOf(
                Manifest.permission.READ_EXTERNAL_STORAGE
            )
        }

        val hasPermission = permissionsToRequest.any {
            ContextCompat.checkSelfPermission(this, it) == PackageManager.PERMISSION_GRANTED
        }

        viewModel.updatePermissionStatus(hasPermission)

        if (!hasPermission) {
            permissionLauncher.launch(permissionsToRequest)
        }
    }
}

@Composable
fun MainAppContent(
    appearance: Appearance,
    onAppearanceChange: (Appearance) -> Unit,
    viewModel: MainViewModel,
    onRequestPermission: () -> Unit
) {
    val navController = rememberNavController()

    val permissionGranted by viewModel.permissionGranted.collectAsState()
    val isScanning by viewModel.isScanning.collectAsState()
    val recentScreenshots by viewModel.allScreenshots.collectAsState()
    val categoryCounts by viewModel.categoryCounts.collectAsState()
    val needsReviewCount by viewModel.needsReviewScreenshots.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val searchResults by viewModel.searchResults.collectAsState()
    val selectedCategory by viewModel.selectedCategory.collectAsState()
    val selectedScreenshot by viewModel.selectedScreenshot.collectAsState()
    val lastCategoryChange by viewModel.lastCategoryChange.collectAsState()
    val totalCount by viewModel.totalCount.collectAsState()

    val entry by navController.currentBackStackEntryAsState()
    val current = entry?.destination?.route
    val activity = androidx.compose.ui.platform.LocalContext.current as? MainActivity
    androidx.compose.runtime.LaunchedEffect(current, recentScreenshots) {
        val request = activity?.intent ?: return@LaunchedEffect
        if (current == null || !request.hasExtra("reminder")) return@LaunchedEffect
        val id = request.getLongExtra("reminder", -1)
        recentScreenshots.find { it.id == id && it.reminder <= System.currentTimeMillis() }?.let {
            request.removeExtra("reminder")
            viewModel.selectScreenshot(it)
            navController.navigate("viewer") { launchSingleTop = true }
        }
    }
    val dark = MaterialTheme.colorScheme.surface == dev.kshitijk.snapsort.ui.theme.DarkSurface
    val tabs = if (dark) listOf("home" to Icons.Default.Home, "gallery" to Icons.Default.GridView,
        "needs_review" to Icons.AutoMirrored.Filled.FactCheck) else listOf("home" to Icons.Default.Home, "gallery" to Icons.Default.GridView,
        "favorites" to Icons.Default.Star, "settings" to Icons.Default.Settings)
    val labels = if (dark) listOf("Home", "Library", "Review") else listOf("Home", "Library", "Favorites", "Settings")
    fun go(route: String) {
        if (route == current) return
        viewModel.selectCategory(null)
        navController.navigate(route) {
            popUpTo("home")
            launchSingleTop = true
        }
    }
    val wide = LocalConfiguration.current.screenWidthDp >= 720
    val showTabs = tabs.any { it.first == current }
    Row(Modifier.fillMaxSize()) {
        if (wide && showTabs) NavigationRail {
            tabs.forEachIndexed { i, (route, icon) ->
                NavigationRailItem(current == route, { go(route) }, { Icon(icon, null) },
                    label = { Text(labels[i]) })
            }
        }
        Scaffold(
            modifier = Modifier.weight(1f),
            contentWindowInsets = WindowInsets(0),
            bottomBar = {
                if (!wide && showTabs) NavigationBar {
                    tabs.forEachIndexed { i, (route, icon) ->
                        NavigationBarItem(current == route, { go(route) }, { Icon(icon, null) },
                            colors = if (!dark) NavigationBarItemDefaults.colors() else NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.surfaceContainer
                            ),
                            label = { Text(labels[i], maxLines = 1) })
                    }
                }
            }
        ) { inset ->
            NavHost(navController, "home", Modifier.padding(inset)) {
                composable("home") {
                    if (dark) {
                        var category by remember { mutableStateOf<String?>(null) }
                        Column {
                            if (!permissionGranted) TextButton(onRequestPermission) { Text("Allow screenshot access") }
                            GalleryScreen(
                                title = "SnapSort", items = recentScreenshots, favoritesOnly = false,
                                onEdit = viewModel::editSelection, selectedCategory = category,
                                onCategoryFilterChange = { category = it },
                                onBackClick = { category = null },
                                onScreenshotClick = { viewModel.selectScreenshot(it); navController.navigate("viewer") },
                                onSearch = { navController.navigate("search") },
                                onSettings = { navController.navigate("settings") },
                                onLight = { onAppearanceChange(Appearance.Light) }
                            )
                        }
                    } else HomeScreen(
                        onTheme = { onAppearanceChange(Appearance.Dark) },
                        recentScreenshots = recentScreenshots.take(4),
                        categoryCounts = categoryCounts,
                        needsReviewCount = needsReviewCount.size,
                        isScanning = isScanning,
                        permissionGranted = permissionGranted,
                        onSearchClick = { navController.navigate("search") },
                        onCategoryClick = { cat ->
                            viewModel.selectCategory(cat)
                            navController.navigate("gallery")
                        },
                        onSeeAllClick = {
                            viewModel.selectCategory(null)
                            navController.navigate("gallery")
                        },
                        onNeedsReviewClick = { navController.navigate("needs_review") },
                        onFavoritesClick = { go("favorites") },
                        onScreenshotClick = { screenshot ->
                            viewModel.selectScreenshot(screenshot)
                            navController.navigate("viewer")
                        },
                        onRequestPermission = onRequestPermission
                    )
                }

                listOf("gallery", "favorites").forEach { route ->
                    composable(route) {
                        val favorites = route == "favorites"
                        GalleryScreen(
                            title = if (favorites) "Favorites" else "Library",
                            items = if (favorites) recentScreenshots.filter { it.favorite } else recentScreenshots,
                            favoritesOnly = favorites,
                            onEdit = viewModel::editSelection,
                            selectedCategory = selectedCategory,
                            onCategoryFilterChange = { cat -> viewModel.selectCategory(cat) },
                            onBackClick = { navController.popBackStack() },
                            onScreenshotClick = { screenshot ->
                                viewModel.selectScreenshot(screenshot)
                                navController.navigate("viewer")
                            }
                        )
                    }

                }
                composable("search") {
                    SearchScreen(
                        query = searchQuery,
                        results = if (searchQuery.isBlank()) recentScreenshots else searchResults,
                        onQueryChange = { query -> viewModel.onSearchQueryChange(query) },
                        onBackClick = { navController.popBackStack() },
                        onScreenshotClick = { screenshot ->
                            viewModel.selectScreenshot(screenshot)
                            navController.navigate("viewer")
                        }
                    )
                }

                composable("similar") {
                    val source = selectedScreenshot
                    val sorted by androidx.compose.runtime.produceState(emptyList<dev.kshitijk.snapsort.data.ScreenshotEntity>(), source, recentScreenshots) {
                        value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
                            if (source == null) emptyList() else recentScreenshots.asSequence()
                                .filter { it.id != source.id && it.signature.isNotBlank() }
                                .map { it to dev.kshitijk.snapsort.classifier.Insights.distance(source, it) }
                                .sortedBy { it.second }.take(24).map { it.first }.toList()
                        }
                    }
                    var category by remember { mutableStateOf<String?>(null) }
                    GalleryScreen("Similar", sorted, true, viewModel::editSelection, category, { category = it },
                        { navController.popBackStack() }, { item ->
                            viewModel.selectScreenshot(item)
                            navController.popBackStack()
                        }, similar = true)
                }
                composable("viewer") {
                    ViewerScreen(
                        screenshot = selectedScreenshot,
                        items = recentScreenshots,
                        onSimilar = { navController.navigate("similar") },
                        onSaveNote = viewModel::saveNote,
                        onFavorite = { id, value -> viewModel.editSelection(listOf(id), value, null) },
                        onBackClick = { navController.popBackStack() },
                        onCategoryChange = { id, newCat ->
                            viewModel.updateCategoryManual(id, newCat)
                        },
                        onUndoClick = { viewModel.undoCategoryChange() },
                        canUndo = lastCategoryChange?.first == selectedScreenshot?.id && lastCategoryChange != null
                    )
                }

                composable("needs_review") {
                    NeedsReviewScreen(
                        items = needsReviewCount,
                        onBackClick = { navController.popBackStack() },
                        onConfirmCategory = { id, cat ->
                            viewModel.updateCategoryManual(id, cat)
                        },
                        onChooseOther = { screenshot ->
                            viewModel.selectScreenshot(screenshot)
                            navController.navigate("viewer")
                        }
                    )
                }

                composable("settings") {
                    SettingsScreen(
                        appearance = appearance,
                        onAppearanceChange = onAppearanceChange,
                        permissionGranted = permissionGranted,
                        totalCount = totalCount,
                        onBackClick = { navController.popBackStack() },
                        onRescanClick = { viewModel.triggerScan() },
                        onResetIndexClick = { viewModel.resetIndex() },
                        onRequestPermission = onRequestPermission
                    )
                }
            }
        }
    }
}
