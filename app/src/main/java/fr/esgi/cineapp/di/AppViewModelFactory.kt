package fr.esgi.cineapp.di

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import fr.esgi.cineapp.data.repository.AuthRepository
import fr.esgi.cineapp.ui.auth.AuthViewModel
import fr.esgi.cineapp.ui.navigation.SessionViewModel
import fr.esgi.cineapp.ui.profile.ProfileViewModel

/** Fournit les ViewModels en injectant [AuthRepository] (Dependency Inversion). */
class AppViewModelFactory(
    private val authRepository: AuthRepository
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T = when (modelClass) {
        AuthViewModel::class.java -> AuthViewModel(authRepository)
        SessionViewModel::class.java -> SessionViewModel(authRepository)
        ProfileViewModel::class.java -> ProfileViewModel(authRepository)
        else -> throw IllegalArgumentException("ViewModel inconnu : ${modelClass.name}")
    } as T
}
