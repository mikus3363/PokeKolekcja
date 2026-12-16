package pl.pokekolekcja.ui

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import pl.pokekolekcja.PokeKolekcjaApp
import pl.pokekolekcja.ui.add.AddCardViewModel
import pl.pokekolekcja.ui.collection.CollectionViewModel
import pl.pokekolekcja.ui.details.CardDetailsViewModel
import pl.pokekolekcja.ui.stats.StatsViewModel

object AppViewModelProvider {	// tworzy viewmodele i daje im repozytoria
    val Factory = viewModelFactory {
        initializer { CollectionViewModel(app().container.repository) }	    // viewmodel ekranu kolekcji
        initializer { AddCardViewModel(app().container.repository) }	    // viewmodel ekranu dodawania
        initializer {
            CardDetailsViewModel(createSavedStateHandle(), app().container.repository)	// viewmodel szczegółów, dostaje id karty z nawigacji
        }
        initializer {
            StatsViewModel(app().container.repository, app().container.exchangeRates)	// viewmodel statystyk, dostaje też kurs euro
        }
    }
}

private fun CreationExtras.app(): PokeKolekcjaApp =	// wyciąga klasę aplikacji z kontenerem
    this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as PokeKolekcjaApp
