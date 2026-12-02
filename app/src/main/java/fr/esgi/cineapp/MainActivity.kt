
package fr.esgi.cineapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import fr.esgi.cineapp.ui.screens.categories.CategoriesScreen
import fr.esgi.cineapp.ui.screens.categories.GenreMoviesScreen
import fr.esgi.cineapp.ui.screens.details.DetailsScreen
import fr.esgi.cineapp.ui.screens.home.HomeScreen
import fr.esgi.cineapp.ui.screens.search.SearchScreen
import fr.esgi.cineapp.ui.theme.CineAppTheme
import fr.esgi.cineapp.ui.theme.CineBackground
import fr.esgi.cineapp.viewmodel.CategoriesViewModel
import fr.esgi.cineapp.viewmodel.DetailsViewModel
import fr.esgi.cineapp.viewmodel.HomeViewModel
import fr.esgi.cineapp.viewmodel.SearchViewModel
import fr.esgi.cineapp.viewmodel.factory.CategoriesViewModelFactory
import fr.esgi.cineapp.viewmodel.factory.DetailsViewModelFactory
import fr.esgi.cineapp.viewmodel.factory.HomeViewModelFactory
import fr.esgi.cineapp.viewmodel.factory.SearchViewModelFactory

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val appContainer = (application as CineAppApplication).appContainer

        setContent {
            CineAppTheme {

                val homeViewModel: HomeViewModel = viewModel(
                    factory = HomeViewModelFactory(appContainer.movieRepository)
                )

                val searchViewModel: SearchViewModel = viewModel(
                    factory = SearchViewModelFactory(appContainer.movieRepository)
                )

                val categoriesViewModel: CategoriesViewModel = viewModel(
                    factory = CategoriesViewModelFactory(appContainer.movieRepository)
                )

                val detailsViewModel: DetailsViewModel = viewModel(
                    factory = DetailsViewModelFactory(appContainer.movieRepository)
                )

                var selectedTab by rememberSaveable {
                    mutableIntStateOf(0)
                }

                var selectedGenreId by rememberSaveable {
                    mutableIntStateOf(-1)
                }

                var selectedGenreName by rememberSaveable {
                    mutableStateOf("")
                }

                var selectedMovieId by rememberSaveable {
                    mutableIntStateOf(-1)
                }

                BackHandler(
                    enabled = selectedMovieId != -1 || selectedGenreId != -1
                ) {
                    if (selectedMovieId != -1) {
                        selectedMovieId = -1
                    } else {
                        selectedGenreId = -1
                        selectedGenreName = ""
                    }
                }

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    containerColor = CineBackground,
                    bottomBar = {
                        if (selectedMovieId == -1) {
                            NavigationBar(
                                containerColor = CineBackground
                            ) {
                                NavigationBarItem(
                                    selected = selectedTab == 0,
                                    onClick = {
                                        selectedTab = 0
                                        selectedGenreId = -1
                                    },
                                    icon = { Text("⌂") },
                                    label = { Text("Accueil") }
                                )

                                NavigationBarItem(
                                    selected = selectedTab == 1,
                                    onClick = {
                                        selectedTab = 1
                                        selectedGenreId = -1
                                    },
                                    icon = { Text("⌕") },
                                    label = { Text("Recherche") }
                                )

                                NavigationBarItem(
                                    selected = selectedTab == 2,
                                    onClick = {
                                        selectedTab = 2
                                        selectedGenreId = -1
                                    },
                                    icon = { Text("▦") },
                                    label = { Text("Catégories") }
                                )
                            }
                        }
                    }
                ) { innerPadding ->

                    if (selectedMovieId != -1) {

                        DetailsScreen(
                            movieId = selectedMovieId,
                            viewModel = detailsViewModel,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                        )

                    } else {

                        when (selectedTab) {

                            0 -> HomeScreen(
                                viewModel = homeViewModel,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(innerPadding),
                                onMovieClick = { movieId ->
                                    selectedMovieId = movieId
                                }
                            )

                            1 -> SearchScreen(
                                viewModel = searchViewModel,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(innerPadding),
                                onMovieClick = { movieId ->
                                    selectedMovieId = movieId
                                }
                            )

                            2 -> {
                                if (selectedGenreId == -1) {
                                    CategoriesScreen(
                                        viewModel = categoriesViewModel,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(innerPadding),
                                        onGenreClick = { id, name ->
                                            selectedGenreId = id
                                            selectedGenreName = name
                                        }
                                    )
                                } else {
                                    GenreMoviesScreen(
                                        genreId = selectedGenreId,
                                        genreName = selectedGenreName,
                                        viewModel = categoriesViewModel,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(innerPadding),
                                        onMovieClick = { movieId ->
                                            selectedMovieId = movieId
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
