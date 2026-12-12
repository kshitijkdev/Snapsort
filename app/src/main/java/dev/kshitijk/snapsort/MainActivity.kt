package dev.kshitijk.snapsort

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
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
    val categoryFilteredScreenshots by viewModel.categoryFilteredScreenshots.collectAsState()
    val selectedScreenshot by viewModel.selectedScreenshot.collectAsState()
    val lastCategoryChange by viewModel.lastCategoryChange.collectAsState()
    val totalCount by viewModel.totalCount.collectAsState()

    val configuration = LocalConfiguration.current
    val isTabletWidth = configuration.screenWidthDp >= 600

    if (isTabletWidth) {
        // Two-pane split view for wide screens (Tablet/Landscape)
        Surface(modifier = Modifier.fillMaxSize()) {
            Row(modifier = Modifier.fillMaxSize()) {
                Box(modifier = Modifier.width(360.dp).fillMaxHeight()) {
                    HomeScreen(
                        recentScreenshots = recentScreenshots.take(10),
                        categoryCounts = categoryCounts,
                        needsReviewCount = needsReviewCount.size,
                        isScanning = isScanning,
                        permissionGranted = permissionGranted,
                        onSearchClick = {
                            navController.navigate("search") {
                                launchSingleTop = true
                            }
                        },
                        onCategoryClick = { cat ->
                            viewModel.selectCategory(cat)
                            navController.navigate("gallery") {
                                launchSingleTop = true
                            }
                        },
                        onSeeAllClick = {
                            viewModel.selectCategory(null)
                            navController.navigate("gallery") {
                                launchSingleTop = true
                            }
                        },
                        onNeedsReviewClick = {
                            navController.navigate("needs_review") {
                                launchSingleTop = true
                            }
                        },
                        onSettingsClick = {
                            navController.navigate("settings") {
                                launchSingleTop = true
                            }
                        },
                        onScreenshotClick = { screenshot ->
                            viewModel.selectScreenshot(screenshot)
                            navController.navigate("viewer") {
                                launchSingleTop = true
                            }
                        },
                        onRequestPermission = onRequestPermission
                    )
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    NavHost(navController = navController, startDestination = "gallery") {
                        composable("gallery") {
                            GalleryScreen(
                                title = selectedCategory ?: "All Screenshots",
                                screenshots = categoryFilteredScreenshots,
                                selectedCategory = selectedCategory,
                                onCategoryFilterChange = { cat -> viewModel.selectCategory(cat) },
                                onBackClick = { viewModel.selectCategory(null) },
                                onScreenshotClick = { screenshot ->
                                    viewModel.selectScreenshot(screenshot)
                                    navController.navigate("viewer")
                                }
                            )
                        }

                        composable("search") {
                            SearchScreen(
                                query = searchQuery,
                                results = searchResults,
                                onQueryChange = { query -> viewModel.onSearchQueryChange(query) },
                                onBackClick = { navController.popBackStack() },
                                onScreenshotClick = { screenshot ->
                                    viewModel.selectScreenshot(screenshot)
                                    navController.navigate("viewer")
                                }
                            )
                        }

                        composable("viewer") {
                            ViewerScreen(
                                screenshot = selectedScreenshot,
                                onBackClick = { navController.popBackStack() },
                                onCategoryChange = { id, newCat ->
                                    viewModel.updateCategoryManual(id, newCat)
                                },
                                onUndoClick = { viewModel.undoCategoryChange() },
                                canUndo = lastCategoryChange != null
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
    } else {
        // Single pane navigation for phones
        NavHost(navController = navController, startDestination = "home") {
            composable("home") {
                HomeScreen(
                    recentScreenshots = recentScreenshots.take(10),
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
                    onSettingsClick = { navController.navigate("settings") },
                    onScreenshotClick = { screenshot ->
                        viewModel.selectScreenshot(screenshot)
                        navController.navigate("viewer")
                    },
                    onRequestPermission = onRequestPermission
                )
            }

            composable("gallery") {
                GalleryScreen(
                    title = selectedCategory ?: "All Screenshots",
                    screenshots = categoryFilteredScreenshots,
                    selectedCategory = selectedCategory,
                    onCategoryFilterChange = { cat -> viewModel.selectCategory(cat) },
                    onBackClick = { navController.popBackStack() },
                    onScreenshotClick = { screenshot ->
                        viewModel.selectScreenshot(screenshot)
                        navController.navigate("viewer")
                    }
                )
            }

            composable("search") {
                SearchScreen(
                    query = searchQuery,
                    results = searchResults,
                    onQueryChange = { query -> viewModel.onSearchQueryChange(query) },
                    onBackClick = { navController.popBackStack() },
                    onScreenshotClick = { screenshot ->
                        viewModel.selectScreenshot(screenshot)
                        navController.navigate("viewer")
                    }
                )
            }

            composable("viewer") {
                ViewerScreen(
                    screenshot = selectedScreenshot,
                    onBackClick = { navController.popBackStack() },
                    onCategoryChange = { id, newCat ->
                        viewModel.updateCategoryManual(id, newCat)
                    },
                    onUndoClick = { viewModel.undoCategoryChange() },
                    canUndo = lastCategoryChange != null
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
