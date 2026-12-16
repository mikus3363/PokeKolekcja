package pl.pokekolekcja

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import pl.pokekolekcja.ui.navigation.PokeKolekcjaNavApp
import pl.pokekolekcja.ui.theme.PokeKolekcjaTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {	                // wygląd okna w compose
            PokeKolekcjaTheme {	        // nakłada motyw z kolorami aplikacji
                PokeKolekcjaNavApp()	// uruchamia nawigację i pierwszy ekran
            }
        }
    }
}
