package net.robertoaiello.spiagge_italia_v2.ui.navigation

import android.content.res.Configuration
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Luggage
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Luggage
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import kotlinx.coroutines.launch
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import net.robertoaiello.spiagge_italia_v2.R
import net.robertoaiello.spiagge_italia_v2.di.AppContainer
import net.robertoaiello.spiagge_italia_v2.ui.custom.AddEditBeachScreen
import net.robertoaiello.spiagge_italia_v2.ui.custom.AddEditBeachViewModel
import net.robertoaiello.spiagge_italia_v2.ui.detail.BeachDetailScreen
import net.robertoaiello.spiagge_italia_v2.ui.detail.BeachDetailViewModel
import net.robertoaiello.spiagge_italia_v2.ui.explore.ExploreScreen
import net.robertoaiello.spiagge_italia_v2.ui.explore.ExploreViewModel
import net.robertoaiello.spiagge_italia_v2.ui.favorites.FavoritesScreen
import net.robertoaiello.spiagge_italia_v2.ui.favorites.FavoritesTab
import net.robertoaiello.spiagge_italia_v2.ui.favorites.FavoritesViewModel
import net.robertoaiello.spiagge_italia_v2.ui.info.InfoScreen
import net.robertoaiello.spiagge_italia_v2.ui.map.AllBeachesMapScreen
import net.robertoaiello.spiagge_italia_v2.ui.map.AllBeachesMapViewModel
import net.robertoaiello.spiagge_italia_v2.ui.regions.RegionBeachesScreen
import net.robertoaiello.spiagge_italia_v2.ui.regions.RegionBeachesViewModel
import net.robertoaiello.spiagge_italia_v2.ui.regions.RegionsScreen
import net.robertoaiello.spiagge_italia_v2.ui.regions.RegionsViewModel
import net.robertoaiello.spiagge_italia_v2.ui.trips.TripDetailScreen
import net.robertoaiello.spiagge_italia_v2.ui.trips.TripDetailViewModel
import net.robertoaiello.spiagge_italia_v2.ui.trips.TripsScreen
import net.robertoaiello.spiagge_italia_v2.ui.trips.TripsViewModel

private object Routes {
    const val EXPLORE = "explore"
    const val REGIONS = "regions"
    const val MAP = "map"
    const val TRIPS = "trips"
    const val FAVORITES = "favorites"
    const val REGION_BEACHES = "region/{regionId}"
    const val BEACH_DETAIL = "beach/{beachId}"
    const val TRIP_DETAIL = "trip/{tripId}"
    const val ADD_EDIT_BEACH = "add_beach?beachId={beachId}"
    const val INFO = "info"

    fun regionBeaches(regionId: Int): String = "region/$regionId"
    fun beachDetail(beachId: Int): String = "beach/$beachId"
    fun tripDetail(tripId: Long): String = "trip/$tripId"
    fun addBeach(): String = "add_beach?beachId=-1"
    fun editBeach(beachId: Int): String = "add_beach?beachId=$beachId"
}

private data class TopLevelDestination(
    val route: String,
    @StringRes val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
)

private val topLevelDestinations = listOf(
    TopLevelDestination(Routes.EXPLORE, R.string.nav_explore, Icons.Filled.Explore, Icons.Outlined.Explore),
    TopLevelDestination(Routes.REGIONS, R.string.nav_regions, Icons.Filled.Public, Icons.Outlined.Public),
    TopLevelDestination(Routes.MAP, R.string.nav_map, Icons.Filled.Map, Icons.Outlined.Map),
    TopLevelDestination(Routes.TRIPS, R.string.nav_trips, Icons.Filled.Luggage, Icons.Outlined.Luggage),
    TopLevelDestination(Routes.FAVORITES, R.string.nav_favorites, Icons.Filled.Favorite, Icons.Outlined.FavoriteBorder),
)

@Composable
fun SpiaggeNavHost(container: AppContainer) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val showBottomBar = topLevelDestinations.any { dest ->
        currentDestination?.hierarchy?.any { it.route == dest.route } == true
    }
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    var pendingFavoritesTab by remember { mutableStateOf<FavoritesTab?>(null) }

    val navigateToFavoritesTab: (FavoritesTab) -> Unit = { tab ->
        pendingFavoritesTab = tab
        navController.navigate(Routes.FAVORITES) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val showFavoriteAddedSnackbar: () -> Unit = {
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            val result = snackbarHostState.showSnackbar(
                message = context.getString(R.string.snackbar_added_to_favorites),
                actionLabel = context.getString(R.string.snackbar_open_favorites),
                duration = SnackbarDuration.Short,
            )
            if (result == SnackbarResult.ActionPerformed) {
                navigateToFavoritesTab(FavoritesTab.SAVED)
            }
        }
    }

    val showVisitedAddedSnackbar: () -> Unit = {
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            val result = snackbarHostState.showSnackbar(
                message = context.getString(R.string.snackbar_marked_visited),
                actionLabel = context.getString(R.string.snackbar_open_diary),
                duration = SnackbarDuration.Short,
            )
            if (result == SnackbarResult.ActionPerformed) {
                navigateToFavoritesTab(FavoritesTab.VISITED)
            }
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            if (showBottomBar && !isLandscape) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                ) {
                    topLevelDestinations.forEach { dest ->
                        val selected = currentDestination?.hierarchy?.any { it.route == dest.route } == true
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                navController.navigate(dest.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                    contentDescription = stringResource(dest.labelRes),
                                )
                            },
                            label = { Text(stringResource(dest.labelRes)) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            ),
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding()),
        ) {
            if (showBottomBar && isLandscape) {
                NavigationRail(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier
                        .fillMaxHeight()
                        .statusBarsPadding(),
                ) {
                    topLevelDestinations.forEach { dest ->
                        val selected = currentDestination?.hierarchy?.any { it.route == dest.route } == true
                        NavigationRailItem(
                            selected = selected,
                            onClick = {
                                navController.navigate(dest.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                    contentDescription = stringResource(dest.labelRes),
                                )
                            },
                            label = { Text(stringResource(dest.labelRes)) },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            ),
                        )
                    }
                }
            }
            NavHost(
                navController = navController,
                startDestination = Routes.EXPLORE,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            ) {
            composable(Routes.EXPLORE) {
                val vm: ExploreViewModel = viewModel(
                    factory = ExploreViewModel.Factory(container.repository, container.locationProvider),
                )
                ExploreScreen(
                    viewModel = vm,
                    onBeachClick = { id -> navController.navigate(Routes.beachDetail(id)) },
                    onInfoClick = { navController.navigate(Routes.INFO) },
                    onAddBeachClick = { navController.navigate(Routes.addBeach()) },
                    onFavoriteAdded = showFavoriteAddedSnackbar,
                    onVisitedAdded = showVisitedAddedSnackbar,
                )
            }

            composable(Routes.REGIONS) {
                val vm: RegionsViewModel = viewModel(
                    factory = RegionsViewModel.Factory(container.repository),
                )
                RegionsScreen(
                    viewModel = vm,
                    onRegionClick = { regionId -> navController.navigate(Routes.regionBeaches(regionId)) },
                    onInfoClick = { navController.navigate(Routes.INFO) },
                )
            }

            composable(
                route = Routes.REGION_BEACHES,
                arguments = listOf(navArgument("regionId") { type = NavType.IntType }),
            ) { entry ->
                val regionId = entry.arguments?.getInt("regionId") ?: return@composable
                val vm: RegionBeachesViewModel = viewModel(
                    factory = RegionBeachesViewModel.Factory(regionId, container.repository),
                )
                RegionBeachesScreen(
                    viewModel = vm,
                    onBack = { navController.popBackStack() },
                    onBeachClick = { id -> navController.navigate(Routes.beachDetail(id)) },
                    onFavoriteAdded = showFavoriteAddedSnackbar,
                    onVisitedAdded = showVisitedAddedSnackbar,
                )
            }

            composable(Routes.MAP) {
                val vm: AllBeachesMapViewModel = viewModel(
                    factory = AllBeachesMapViewModel.Factory(container.repository, container.locationProvider),
                )
                AllBeachesMapScreen(
                    viewModel = vm,
                    onBeachClick = { id -> navController.navigate(Routes.beachDetail(id)) },
                    onInfoClick = { navController.navigate(Routes.INFO) },
                    onFavoriteAdded = showFavoriteAddedSnackbar,
                    onVisitedAdded = showVisitedAddedSnackbar,
                )
            }

            composable(Routes.TRIPS) {
                val vm: TripsViewModel = viewModel(
                    factory = TripsViewModel.Factory(container.repository),
                )
                TripsScreen(
                    viewModel = vm,
                    onTripClick = { tripId -> navController.navigate(Routes.tripDetail(tripId)) },
                    onInfoClick = { navController.navigate(Routes.INFO) },
                )
            }

            composable(
                route = Routes.TRIP_DETAIL,
                arguments = listOf(navArgument("tripId") { type = NavType.LongType }),
            ) { entry ->
                val tripId = entry.arguments?.getLong("tripId") ?: return@composable
                val vm: TripDetailViewModel = viewModel(
                    factory = TripDetailViewModel.Factory(tripId, container.repository),
                )
                TripDetailScreen(
                    viewModel = vm,
                    onBack = { navController.popBackStack() },
                    onBeachClick = { id -> navController.navigate(Routes.beachDetail(id)) },
                )
            }

            composable(Routes.FAVORITES) {
                val vm: FavoritesViewModel = viewModel(
                    factory = FavoritesViewModel.Factory(container.repository),
                )
                FavoritesScreen(
                    viewModel = vm,
                    onBeachClick = { id -> navController.navigate(Routes.beachDetail(id)) },
                    onInfoClick = { navController.navigate(Routes.INFO) },
                    onFavoriteAdded = showFavoriteAddedSnackbar,
                    onVisitedAdded = showVisitedAddedSnackbar,
                    pendingTab = pendingFavoritesTab,
                    onPendingTabConsumed = { pendingFavoritesTab = null },
                )
            }

            composable(
                route = Routes.BEACH_DETAIL,
                arguments = listOf(navArgument("beachId") { type = NavType.IntType }),
            ) { entry ->
                val beachId = entry.arguments?.getInt("beachId") ?: return@composable
                val vm: BeachDetailViewModel = viewModel(
                    factory = BeachDetailViewModel.Factory(beachId, container.repository),
                )
                BeachDetailScreen(
                    viewModel = vm,
                    onBack = { navController.popBackStack() },
                    onEditBeach = { id -> navController.navigate(Routes.editBeach(id)) },
                    onFavoriteAdded = showFavoriteAddedSnackbar,
                    onVisitedAdded = showVisitedAddedSnackbar,
                )
            }

            composable(
                route = Routes.ADD_EDIT_BEACH,
                arguments = listOf(
                    navArgument("beachId") {
                        type = NavType.IntType
                        defaultValue = -1
                    },
                ),
            ) { entry ->
                val beachId = entry.arguments?.getInt("beachId")?.takeIf { it > 0 }
                val vm: AddEditBeachViewModel = viewModel(
                    factory = AddEditBeachViewModel.Factory(
                        beachId = beachId,
                        repository = container.repository,
                        locationProvider = container.locationProvider,
                    ),
                )
                AddEditBeachScreen(
                    viewModel = vm,
                    onBack = { navController.popBackStack() },
                    onSaved = { savedId ->
                        navController.popBackStack()
                        if (beachId == null) {
                            navController.navigate(Routes.beachDetail(savedId))
                        }
                    },
                )
            }

            composable(Routes.INFO) {
                InfoScreen(
                    repository = container.repository,
                    onBack = { navController.popBackStack() },
                )
            }
        }
        }
    }
}
