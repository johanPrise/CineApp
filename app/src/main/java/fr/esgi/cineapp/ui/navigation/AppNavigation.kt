package fr.esgi.cineapp.ui.navigation

import fr.esgi.cineapp.ui.screens.watched.WatchedScreen
import fr.esgi.cineapp.ui.screens.watchlist.WatchlistScreen
import fr.esgi.cineapp.ui.screens.favorites.FavoritesScreen
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.RssFeed
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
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
import androidx.compose.ui.unit.dp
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
import fr.esgi.cineapp.di.AppViewModelFactory
import fr.esgi.cineapp.ui.auth.LoginScreen
import fr.esgi.cineapp.ui.auth.RegisterScreen
import fr.esgi.cineapp.ui.feed.FeedScreen
import fr.esgi.cineapp.ui.friends.FriendsScreen
import fr.esgi.cineapp.ui.friends.FriendsTab
import fr.esgi.cineapp.ui.profile.FriendProfileScreen
import fr.esgi.cineapp.ui.profile.ProfileScreen
import fr.esgi.cineapp.ui.screens.categories.CategoriesScreen
import fr.esgi.cineapp.ui.screens.categories.GenreMoviesScreen
import fr.esgi.cineapp.ui.screens.details.DetailsScreen
import fr.esgi.cineapp.ui.screens.home.HomeScreen
import fr.esgi.cineapp.ui.screens.search.SearchScreen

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
    const val FEED = "feed"
    const val PROFILE = "profile"
    const val FRIENDS = "friends"
    const val FRIEND_PROFILE = "friend_profile"
    const val FAVORITES = "favorites"
    const val WATCHLIST = "watchlist"
    const val WATCHED = "watched"
    const val GENRE = "genre"
    const val DETAILS = "details"
}

private sealed class BottomNavItem(
    val route: String,
    val titleRes: Int,
    val icon: ImageVector
) {
    object Home : BottomNavItem(Routes.HOME, R.string.menu_home, Icons.Outlined.Home)
    object Search : BottomNavItem(Routes.SEARCH, R.string.menu_search, Icons.Outlined.Search)
    object Categories : BottomNavItem(Routes.CATEGORIES, R.string.menu_categories, Icons.Outlined.Category)
    object Feed : BottomNavItem(Routes.FEED, R.string.menu_feed, Icons.Outlined.RssFeed)
    object Profile : BottomNavItem(Routes.PROFILE, R.string.menu_profile, Icons.Outlined.Person)
}

private val bottomNavItems = listOf(
    BottomNavItem.Home,
    BottomNavItem.Search,
    BottomNavItem.Categories,
    BottomNavItem.Feed,
    BottomNavItem.Profile
)

private val bottomRoutes = bottomNavItems.map { it.route }.toSet()

@Composable
fun AppNavigation(
    viewModelFactory: ViewModelProvider.Factory,
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController(),
    sessionViewModel: SessionViewModel = viewModel(factory = viewModelFactory)
) {
    val sessionState by sessionViewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(sessionState) {
        val inMain = navController.currentDestination?.hierarchy?.any { it.route == Graph.MAIN } == true
        if (sessionState is SessionState.LoggedOut && inMain) {
            navController.navigate(Graph.AUTH) {
                popUpTo(navController.graph.id) { inclusive = true }
            }
        }
    }

    when (sessionState) {
        is SessionState.Loading -> {
            Box(
                modifier = modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
        }
        is SessionState.Error -> {
            Box(
                modifier = modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                androidx.compose.foundation.layout.Column(
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = stringResource(R.string.error_session_verification),
                        color = MaterialTheme.colorScheme.error
                    )
                    Button(
                        onClick = sessionViewModel::retry,
                        modifier = Modifier.padding(top = 16.dp)
                    ) {
                        Text(stringResource(R.string.action_retry))
                    }
                    Button(onClick = sessionViewModel::logout) {
                        Text(stringResource(R.string.profile_logout_button))
                    }
                }
            }
        }
        else -> {
            val startGraph = remember { if (sessionState is SessionState.LoggedIn) Graph.MAIN else Graph.AUTH }

            val navBackStackEntry by navController.currentBackStackEntryAsState()
            val currentRoute = navBackStackEntry?.destination?.route
            Scaffold(
                modifier = modifier,
                bottomBar = {
                    if (currentRoute in bottomRoutes) {
                        CineBottomBar(navController = navController)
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
                                        popUpTo(Graph.AUTH) { inclusive = true }
                                    }
                                },
                                viewModel = viewModel(factory = viewModelFactory)
                            )
                        }

                        composable(Routes.REGISTER) {
                            RegisterScreen(
                                onNavigateToLogin = {
                                    navController.popBackStack()
                                },
                                onRegisterSuccess = {
                                    navController.navigate(Graph.MAIN) {
                                        popUpTo(Graph.AUTH) { inclusive = true }
                                    }
                                },
                                viewModel = viewModel(factory = viewModelFactory)
                            )
                        }
                    }

                    navigation(
                        startDestination = Routes.HOME,
                        route = Graph.MAIN
                    ) {
                        composable(Routes.HOME) {
                            HomeScreen(
                                viewModel = viewModel(factory = viewModelFactory),
                                onMovieClick = { movieId ->
                                    navController.navigate("${Routes.DETAILS}/$movieId")
                                }
                            )
                        }

                        composable(Routes.SEARCH) {
                            SearchScreen(
                                viewModel = viewModel(factory = viewModelFactory),
                                onMovieClick = { movieId ->
                                    navController.navigate("${Routes.DETAILS}/$movieId")
                                }
                            )
                        }

                        composable(Routes.CATEGORIES) {
                            CategoriesScreen(
                                viewModel = viewModel(factory = viewModelFactory),
                                onGenreClick = { genreId, genreName ->
                                    navController.navigate("${Routes.GENRE}/$genreId/$genreName")
                                }
                            )
                        }

                        composable(Routes.FEED) {
                            FeedScreen(
                                viewModel = viewModel(factory = viewModelFactory),
                                onUserClick = { userId ->
                                    navController.navigate("${Routes.FRIEND_PROFILE}/$userId")
                                },
                                onMovieClick = { movieId ->
                                    navController.navigate("${Routes.DETAILS}/$movieId")
                                },
                                onFindFriendsClick = {
                                    navController.navigate(Routes.FRIENDS)
                                }
                            )
                        }

                        composable(
                            route = "${Routes.FRIENDS}?tab={tab}",
                            arguments = listOf(
                                navArgument("tab") {
                                    type = NavType.StringType
                                    defaultValue = "FOLLOWING"
                                }
                            )
                        ) { backStackEntry ->
                            val tabStr = backStackEntry.arguments?.getString("tab")
                            val initialTab = if (tabStr == "FOLLOWERS") FriendsTab.FOLLOWERS else FriendsTab.FOLLOWING
                            FriendsScreen(
                                viewModel = viewModel(factory = viewModelFactory),
                                onUserClick = { userId ->
                                    navController.navigate("${Routes.FRIEND_PROFILE}/$userId")
                                },
                                initialTab = initialTab
                            )
                        }

                        composable(
                            route = "${Routes.FRIEND_PROFILE}/{userId}",
                            arguments = listOf(
                                navArgument("userId") { type = NavType.StringType }
                            )
                        ) { backStackEntry ->
                            val userId = backStackEntry.arguments?.getString("userId").orEmpty()
                            val factory = (viewModelFactory as AppViewModelFactory)
                            val friendProfileViewModel = remember(userId) {
                                factory.createFriendProfileViewModel(userId)
                            }
                            FriendProfileScreen(
                                viewModel = friendProfileViewModel,
                                onMovieClick = { movieId ->
                                    navController.navigate("${Routes.DETAILS}/$movieId")
                                }
                            )
                        }

                        composable(
                            route = "${Routes.GENRE}/{genreId}/{genreName}",
                            arguments = listOf(
                                navArgument("genreId") { type = NavType.IntType },
                                navArgument("genreName") { type = NavType.StringType }
                            )
                        ) { backStackEntry ->
                            val genreId = backStackEntry.arguments?.getInt("genreId") ?: -1
                            val genreName = backStackEntry.arguments?.getString("genreName").orEmpty()
                            GenreMoviesScreen(
                                genreId = genreId,
                                genreName = genreName,
                                viewModel = viewModel(factory = viewModelFactory),
                                onMovieClick = { movieId ->
                                    navController.navigate("${Routes.DETAILS}/$movieId")
                                }
                            )
                        }

                        composable(
                            route = "${Routes.DETAILS}/{movieId}",
                            arguments = listOf(
                                navArgument("movieId") { type = NavType.IntType }
                            )
                        ) { backStackEntry ->
                            val movieId = backStackEntry.arguments?.getInt("movieId") ?: -1
                            DetailsScreen(
                                movieId = movieId,
                                viewModel = viewModel(factory = viewModelFactory)
                            )
                        }

                        composable(Routes.PROFILE) {
                            ProfileScreen(
                                viewModel = viewModel(factory = viewModelFactory),
                                onNavigateToFriends = { tab ->
                                    navController.navigate("${Routes.FRIENDS}?tab=${tab.name}")
                                },
                                onNavigateToFavorites = {
                                    navController.navigate(Routes.FAVORITES)
                                },
                                onNavigateToWatchlist = {
                                    navController.navigate(Routes.WATCHLIST)
                                },
                                onNavigateToWatched = {
                                    navController.navigate(Routes.WATCHED)
                                }
                            )
                        }

                        composable(Routes.FAVORITES) {
                            FavoritesScreen(
                                viewModel = viewModel(factory = viewModelFactory),
                                onMovieClick = { movieId ->
                                    navController.navigate("${Routes.DETAILS}/$movieId")
                                }
                            )
                        }

                        composable(Routes.WATCHLIST) {
                            WatchlistScreen(
                                viewModel = viewModel(factory = viewModelFactory),
                                onMovieClick = { movieId ->
                                    navController.navigate("${Routes.DETAILS}/$movieId")
                                }
                            )
                        }

                        composable(Routes.WATCHED) {
                            WatchedScreen(
                                viewModel = viewModel(factory = viewModelFactory),
                                onMovieClick = { movieId ->
                                    navController.navigate("${Routes.DETAILS}/$movieId")
                                }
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
            val selected = currentDestination?.hierarchy?.any { it.route == item.route } == true
            NavigationBarItem(
                icon = { Icon(imageVector = item.icon, contentDescription = null) },
                label = { Text(stringResource(item.titleRes)) },
                selected = selected,
                onClick = {
                    navController.navigate(item.route) {
                        popUpTo(Routes.HOME) { saveState = true }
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
