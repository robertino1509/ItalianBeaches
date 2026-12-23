package net.robertoaiello.spiagge_italia_v2.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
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
import net.robertoaiello.spiagge_italia_v2.ui.detail.BeachDetailScreen
import net.robertoaiello.spiagge_italia_v2.ui.detail.BeachDetailViewModel
import net.robertoaiello.spiagge_italia_v2.ui.explore.ExploreScreen
import net.robertoaiello.spiagge_italia_v2.ui.explore.ExploreViewModel
import net.robertoaiello.spiagge_italia_v2.ui.favorites.FavoritesScreen
import net.robertoaiello.spiagge_italia_v2.ui.favorites.FavoritesViewModel
import net.robertoaiello.spiagge_italia_v2.ui.info.InfoScreen
import net.robertoaiello.spiagge_italia_v2.ui.map.AllBeachesMapScreen
import net.robertoaiello.spiagge_italia_v2.ui.map.AllBeachesMapViewModel
import net.robertoaiello.spiagge_italia_v2.ui.regions.RegionBeachesScreen
import net.robertoaiello.spiagge_italia_v2.ui.regions.RegionBeachesViewModel
import net.robertoaiello.spiagge_italia_v2.ui.regions.RegionsScreen
import net.robertoaiello.spiagge_italia_v2.ui.regions.RegionsViewModel

private object Routes {
    const val EXPLORE = "explore"
    const val REGIONS = "regions"
    const val MAP = "map"
    const val FAVORITES = "favorites"
    const val REGION_BEACHES = "region/{regionId}"
    const val BEACH_DETAIL = "beach/{beachId}"
    const val INFO = "info"

    fun regionBeaches(regionId: Int): String = "region/$regionId"
    fun beachDetail(beachId: Int): String = "beach/$beachId"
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

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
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
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Routes.EXPLORE,
            modifier = Modifier.padding(bottom = innerPadding.calculateBottomPadding()),
        ) {
            composable(Routes.EXPLORE) {
                val vm: ExploreViewModel = viewModel(
                    factory = ExploreViewModel.Factory(container.repository, container.locationProvider),
                )
                ExploreScreen(
                    viewModel = vm,
                    onBeachClick = { id -> navController.navigate(Routes.beachDetail(id)) },
                    onInfoClick = { navController.navigate(Routes.INFO) },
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
                )
            }

            composable(Routes.INFO) {
                InfoScreen(onBack = { navController.popBackStack() })
            }
        }
    }
}
