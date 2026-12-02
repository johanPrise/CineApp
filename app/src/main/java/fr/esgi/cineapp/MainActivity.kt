package fr.esgi.cineapp

import android.os.Bundle
import androidx.activity.ComponentActivity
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import fr.esgi.cineapp.ui.screens.home.HomeScreen
import fr.esgi.cineapp.ui.screens.search.SearchScreen
import fr.esgi.cineapp.ui.theme.CineAppTheme
import fr.esgi.cineapp.ui.theme.CineBackground
import fr.esgi.cineapp.viewmodel.HomeViewModel
import fr.esgi.cineapp.viewmodel.SearchViewModel
import fr.esgi.cineapp.viewmodel.factory.HomeViewModelFactory
import fr.esgi.cineapp.viewmodel.factory.SearchViewModelFactory

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val appContainer =
            (application as CineAppApplication).appContainer

        setContent {
            CineAppTheme {

                val homeViewModel: HomeViewModel = viewModel(
                    factory = HomeViewModelFactory(
                        appContainer.movieRepository
                    )
                )

                val searchViewModel: SearchViewModel = viewModel(
                    factory = SearchViewModelFactory(
                        appContainer.movieRepository
                    )
                )

                var selectedTab by rememberSaveable {
                    mutableIntStateOf(0)
                }

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    containerColor = CineBackground,
                    bottomBar = {
                        NavigationBar(
                            containerColor = CineBackground
                        ) {
                            NavigationBarItem(
                                selected = selectedTab == 0,
                                onClick = { selectedTab = 0 },
                                icon = {
                                    Text("⌂")
                                },
                                label = {
                                    Text("Accueil")
                                }
                            )

                            NavigationBarItem(
                                selected = selectedTab == 1,
                                onClick = { selectedTab = 1 },
                                icon = {
                                    Text("⌕")
                                },
                                label = {
                                    Text("Recherche")
                                }
                            )
                        }
                    }
                ) { innerPadding ->

                    when (selectedTab) {
                        0 -> HomeScreen(
                            viewModel = homeViewModel,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                        )

                        1 -> SearchScreen(
                            viewModel = searchViewModel,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                        )
                    }
                }
            }
        }
    }
}
