package pl.pokekolekcja

import android.content.Context
import pl.pokekolekcja.data.CardRepository
import pl.pokekolekcja.data.ExchangeRateRepository
import pl.pokekolekcja.data.local.AppDatabase
import pl.pokekolekcja.data.remote.NbpApi
import pl.pokekolekcja.data.remote.TcgdexApi

class AppContainer(context: Context) {	        // obiekty potrzebne aplikacji
    private val database = AppDatabase.getInstance(context)	// otwiera lokalną bazę danych
    private val api = TcgdexApi.create()	                // tworzy klienta do api tcgdex
    val repository = CardRepository(database.cardDao(), api)	            // repozytorium kart
    val exchangeRates = ExchangeRateRepository(context, NbpApi.create())	// repozytorium kursu euro z api nbp
}
