package fr.esgi.cineapp

import android.app.Application
import fr.esgi.cineapp.di.AppContainer

class CineAppApplication : Application() {

    lateinit var appContainer: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        appContainer = AppContainer(this)
    }
}