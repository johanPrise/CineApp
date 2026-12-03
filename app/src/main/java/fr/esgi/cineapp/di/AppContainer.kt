package fr.esgi.cineapp.di

import androidx.lifecycle.ViewModelProvider
import fr.esgi.cineapp.data.repository.AuthRepository
import fr.esgi.cineapp.data.repository.FirebaseAuthRepositoryImpl

/**
 * Conteneur applicatif. `ui` ne dépend que de l'abstraction [AuthRepository],
 * l'implémentation concrète est fournie ici. Pas de Hilt : une simple factory suffit.
 */
class AppContainer {
    private val authRepository: AuthRepository = FirebaseAuthRepositoryImpl()

    val viewModelFactory: ViewModelProvider.Factory = AppViewModelFactory(authRepository)
}
