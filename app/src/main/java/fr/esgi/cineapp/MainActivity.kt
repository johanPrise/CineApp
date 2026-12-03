package fr.esgi.cineapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import fr.esgi.cineapp.di.AppContainer
import fr.esgi.cineapp.ui.navigation.AppNavigation
import fr.esgi.cineapp.ui.theme.CineAppTheme

class MainActivity : ComponentActivity() {

    private val appContainer by lazy { AppContainer() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CineAppTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    AppNavigation(viewModelFactory = appContainer.viewModelFactory)
                }
            }
        }
    }
}
