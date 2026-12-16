package pl.pokekolekcja.ui.collection

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import pl.pokekolekcja.data.CardRepository
import pl.pokekolekcja.data.local.CardEntity
import pl.pokekolekcja.data.local.totalValueEur

enum class SortOrder(val label: String) {	// sortowanie kolekcji
    NEWEST("Najnowsze"),
    VALUE("Najdroższe"),
    NAME("Nazwa A-Z")
}

data class CollectionUiState(	// co pokazuje ekran kolekcji
    val cards: List<CardEntity> = emptyList(),
    val totalEur: Double = 0.0,
    val cardCount: Int = 0,
    val sortOrder: SortOrder = SortOrder.NEWEST,
    val isLoading: Boolean = true
)

class CollectionViewModel(repository: CardRepository) : ViewModel() {	// logika ekranu kolekcji
    private val sortOrder = MutableStateFlow(SortOrder.NEWEST)	// wybrane sortowanie

    val uiState: StateFlow<CollectionUiState> =
        combine(repository.collection, sortOrder) { cards, sort ->	// łączy karty z bazy z sortowaniem
            val sorted = when (sort) {
                SortOrder.NEWEST -> cards.sortedByDescending { it.addedAt }
                SortOrder.VALUE -> cards.sortedByDescending { it.priceEur ?: 0.0 }
                SortOrder.NAME -> cards.sortedBy { it.name.lowercase() }
            }
            CollectionUiState(
                cards = sorted,
                totalEur = cards.sumOf { it.totalValueEur() },
                cardCount = cards.sumOf { it.quantity },
                sortOrder = sort,
                isLoading = false
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = CollectionUiState()
        )

    fun setSortOrder(order: SortOrder) {	// zmana sortowania
        sortOrder.value = order
    }
}
