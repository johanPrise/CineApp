package fr.esgi.cineapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import fr.esgi.cineapp.ui.screens.home.HomeScreen
import fr.esgi.cineapp.ui.theme.CineAppTheme
import fr.esgi.cineapp.viewmodel.HomeViewModel
import fr.esgi.cineapp.viewmodel.factory.HomeViewModelFactory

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

                HomeScreen(
                    viewModel = homeViewModel,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}
