package pl.pokekolekcja

import android.app.Application

class PokeKolekcjaApp : Application() {	    // klasa startowa, przed pierwszym ekranem
    lateinit var container: AppContainer	// kontener z bazą, api i repozytoriami
        private set

    override fun onCreate() {	            // create kontener przy starcie aplikacji
        super.onCreate()
        container = AppContainer(this)
    }
}
