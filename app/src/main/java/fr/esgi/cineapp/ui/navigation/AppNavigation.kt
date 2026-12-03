package fr.esgi.cineapp.ui.navigation

import android.net.Uri
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.navigation
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import fr.esgi.cineapp.R
import fr.esgi.cineapp.di.AppContainer
import fr.esgi.cineapp.ui.auth.LoginScreen
import fr.esgi.cineapp.ui.auth.RegisterScreen
import fr.esgi.cineapp.ui.profile.ProfileScreen
import fr.esgi.cineapp.ui.screens.home.HomeScreen
import fr.esgi.cineapp.ui.screens.search.SearchScreen
import fr.esgi.cineapp.ui.screens.categories.CategoriesScreen
import fr.esgi.cineapp.ui.screens.categories.GenreMoviesScreen
import fr.esgi.cineapp.ui.screens.details.DetailsScreen
import fr.esgi.cineapp.viewmodel.factory.HomeViewModelFactory
import fr.esgi.cineapp.viewmodel.factory.SearchViewModelFactory
import fr.esgi.cineapp.viewmodel.factory.CategoriesViewModelFactory
import fr.esgi.cineapp.viewmodel.factory.DetailsViewModelFactory

object Graph {
    const val AUTH = "auth_graph"
    const val MAIN = "main_graph"
}

object Routes {
    const val LOGIN = "login"
    const val REGISTER = "register"
    const val HOME = "home"
    const val SEARCH = "search"
    const val CATEGORIES = "categories"
    const val PROFILE = "profile"
    const val FAVORITES = "favorites"
    const val WATCHLIST = "watchlist"
    const val WATCHED = "watched"

    const val DETAILS = "details/{movieId}"
    const val GENRE_MOVIES = "genre/{genreId}/{genreName}"

    fun details(movieId: Int) = "details/$movieId"

    fun genreMovies(genreId: Int, genreName: String) =
        "genre/$genreId/${Uri.encode(genreName)}"
}

private sealed class BottomNavItem(
    val route: String,
    val titleRes: Int,
    val icon: ImageVector
) {
    object Home : BottomNavItem(Routes.HOME, R.string.menu_home, Icons.Outlined.Home)
    object Search : BottomNavItem(Routes.SEARCH, R.string.menu_search, Icons.Outlined.Search)
    object Categories : BottomNavItem(Routes.CATEGORIES, R.string.menu_categories, Icons.Outlined.Category)
    object Profile : BottomNavItem(Routes.PROFILE, R.string.menu_profile, Icons.Outlined.Person)
}

private val bottomNavItems = listOf(
    BottomNavItem.Home,
    BottomNavItem.Search,
    BottomNavItem.Categories,
    BottomNavItem.Profile
)

private val bottomRoutes = bottomNavItems.map { it.route }.toSet()

@Composable
fun AppNavigation(
    appContainer: AppContainer,
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController(),
    sessionViewModel: SessionViewModel = viewModel(
        factory = appContainer.viewModelFactory
    )
) {
    val sessionState by sessionViewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(sessionState) {
        val inMain = navController.currentDestination
            ?.hierarchy
            ?.any { it.route == Graph.MAIN } == true

        if (sessionState is SessionState.LoggedOut && inMain) {
            navController.navigate(Graph.AUTH) {
                popUpTo(navController.graph.id) {
                    inclusive = true
                }
            }
        }
    }

    when (sessionState) {
        is SessionState.Loading -> {
            Box(
                modifier = modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        else -> {
            val startGraph = remember {
                if (sessionState is SessionState.LoggedIn) Graph.MAIN
                else Graph.AUTH
            }

            val navBackStackEntry by navController.currentBackStackEntryAsState()
            val currentRoute = navBackStackEntry?.destination?.route

            Scaffold(
                modifier = modifier,
                bottomBar = {
                    if (currentRoute in bottomRoutes) {
                        CineBottomBar(navController)
                    }
                }
            ) { innerPadding ->
                NavHost(
                    navController = navController,
                    startDestination = startGraph,
                    modifier = Modifier
                        .padding(innerPadding)
                        .consumeWindowInsets(innerPadding)
                ) {
                    navigation(
                        startDestination = Routes.LOGIN,
                        route = Graph.AUTH
                    ) {
                        composable(Routes.LOGIN) {
                            LoginScreen(
                                onNavigateToRegister = {
                                    navController.navigate(Routes.REGISTER)
                                },
                                onLoginSuccess = {
                                    navController.navigate(Graph.MAIN) {
                                        popUpTo(Graph.AUTH) {
                                            inclusive = true
                                        }
                                    }
                                },
                                viewModel = viewModel(
                                    factory = appContainer.viewModelFactory
                                )
                            )
                        }

                        composable(Routes.REGISTER) {
                            RegisterScreen(
                                onNavigateToLogin = {
                                    navController.popBackStack()
                                },
                                onRegisterSuccess = {
                                    navController.navigate(Graph.MAIN) {
                                        popUpTo(Graph.AUTH) {
                                            inclusive = true
                                        }
                                    }
                                },
                                viewModel = viewModel(
                                    factory = appContainer.viewModelFactory
                                )
                            )
                        }
                    }

                    navigation(
                        startDestination = Routes.HOME,
                        route = Graph.MAIN
                    ) {
                        composable(Routes.HOME) {
                            val homeViewModel: fr.esgi.cineapp.viewmodel.HomeViewModel =
                                viewModel(
                                    factory = HomeViewModelFactory(
                                        appContainer.movieRepository
                                    )
                                )

                            HomeScreen(
                                viewModel = homeViewModel,
                                onMovieClick = { movieId ->
                                    navController.navigate(Routes.details(movieId))
                                }
                            )
                        }

                        composable(Routes.SEARCH) {
                            val searchViewModel: fr.esgi.cineapp.viewmodel.SearchViewModel =
                                viewModel(
                                    factory = SearchViewModelFactory(
                                        appContainer.movieRepository
                                    )
                                )

                            SearchScreen(
                                viewModel = searchViewModel,
                                onMovieClick = { movieId ->
                                    navController.navigate(Routes.details(movieId))
                                }
                            )
                        }

                        composable(Routes.CATEGORIES) {
                            val categoriesViewModel: fr.esgi.cineapp.viewmodel.CategoriesViewModel =
                                viewModel(
                                    factory = CategoriesViewModelFactory(
                                        appContainer.movieRepository
                                    )
                                )

                            CategoriesScreen(
                                viewModel = categoriesViewModel,
                                onGenreClick = { genreId, genreName ->
                                    navController.navigate(
                                        Routes.genreMovies(genreId, genreName)
                                    )
                                }
                            )
                        }

                        composable(
                            route = Routes.GENRE_MOVIES,
                            arguments = listOf(
                                navArgument("genreId") {
                                    type = NavType.IntType
                                },
                                navArgument("genreName") {
                                    type = NavType.StringType
                                }
                            )
                        ) { backStackEntry ->
                            val genreId = backStackEntry.arguments?.getInt("genreId") ?: 0
                            val genreName = backStackEntry.arguments?.getString("genreName").orEmpty()

                            val categoriesViewModel: fr.esgi.cineapp.viewmodel.CategoriesViewModel =
                                viewModel(
                                    factory = CategoriesViewModelFactory(
                                        appContainer.movieRepository
                                    )
                                )

                            GenreMoviesScreen(
                                genreId = genreId,
                                genreName = genreName,
                                viewModel = categoriesViewModel,
                                onMovieClick = { movieId ->
                                    navController.navigate(Routes.details(movieId))
                                }
                            )
                        }

                        composable(
                            route = Routes.DETAILS,
                            arguments = listOf(
                                navArgument("movieId") {
                                    type = NavType.IntType
                                }
                            )
                        ) { backStackEntry ->
                            val movieId = backStackEntry.arguments?.getInt("movieId") ?: 0

                            val detailsViewModel: fr.esgi.cineapp.viewmodel.DetailsViewModel =
                                viewModel(
                                    factory = DetailsViewModelFactory(
                                        appContainer.movieRepository
                                    )
                                )

                            DetailsScreen(
                                movieId = movieId,
                                viewModel = detailsViewModel
                            )
                        }

                        composable(Routes.PROFILE) {
                            ProfileScreen(
                                onNavigateToFavorites = {
                                    navController.navigate(Routes.FAVORITES)
                                },
                                onNavigateToWatchlist = {
                                    navController.navigate(Routes.WATCHLIST)
                                },
                                viewModel = viewModel(
                                    factory = appContainer.viewModelFactory
                                )
                            )
                        }

                        composable(Routes.FAVORITES) {
                            PlaceholderScreen(
                                text = stringResource(R.string.profile_menu_favorites)
                            )
                        }

                        composable(Routes.WATCHLIST) {
                            PlaceholderScreen(
                                text = stringResource(R.string.profile_menu_watchlist)
                            )
                        }

                        composable(Routes.WATCHED) {
                            PlaceholderScreen(
                                text = "Films vus"
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CineBottomBar(navController: NavHostController) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    NavigationBar(
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        bottomNavItems.forEach { item ->
            val selected = currentDestination
                ?.hierarchy
                ?.any { it.route == item.route } == true

            NavigationBarItem(
                icon = {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = null
                    )
                },
                label = {
                    Text(stringResource(item.titleRes))
                },
                selected = selected,
                onClick = {
                    navController.navigate(item.route) {
                        popUpTo(Routes.HOME) {
                            saveState = true
                        }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.primary,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    indicatorColor = MaterialTheme.colorScheme.surfaceVariant,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            )
        }
    }
}

@Composable
private fun PlaceholderScreen(text: String) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleLarge
        )
    }
}
