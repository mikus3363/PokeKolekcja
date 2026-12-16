package pl.pokekolekcja.ui.details

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import pl.pokekolekcja.data.CardRepository
import pl.pokekolekcja.data.local.CardEntity
import pl.pokekolekcja.data.local.PriceHistoryEntity
import pl.pokekolekcja.data.remote.CardDto

private data class RemoteState(	// to, czego nie ma w bazie
    val details: CardDto? = null,
    val isRefreshing: Boolean = false,
    val error: String? = null,
    val deleted: Boolean = false,
    val setCode: String? = null
)

data class CardDetailsUiState(	// wszystko, co pokazuje ekran szczegółów
    val card: CardEntity? = null,
    val history: List<PriceHistoryEntity> = emptyList(),	// historia cen do wykresu
    val details: CardDto? = null,
    val isRefreshing: Boolean = false,
    val error: String? = null,
    val deleted: Boolean = false,
    val setCode: String? = null
)

class CardDetailsViewModel(	// logika ekranu szczegółów karty
    savedStateHandle: SavedStateHandle,
    private val repository: CardRepository
) : ViewModel() {
    private val cardId: Long = checkNotNull(savedStateHandle[CARD_ID_KEY])	// id karty przekazane w nawigacji
    private val remote = MutableStateFlow(RemoteState())	// stan z api

    val uiState: StateFlow<CardDetailsUiState> = combine(	// łączy kartę z bazy, jej historię i dane z api
        repository.observeCard(cardId),
        repository.observePriceHistory(cardId),
        remote
    ) { card, history, r ->
        CardDetailsUiState(
            card = card,
            history = history,
            details = r.details,
            isRefreshing = r.isRefreshing,
            error = r.error,
            deleted = r.deleted,
            setCode = r.setCode
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CardDetailsUiState())

    init {	// uruchamia się przy otwarciu ekranu
        viewModelScope.launch {
            val card = repository.getCard(cardId) ?: return@launch
            val stale = (card.priceUpdatedAt ?: 0L) < System.currentTimeMillis() - STALE_AFTER_MS	// czy cena ma więcej niż 12 h
            load(card, recordInHistory = stale)	// pobiera ceny, a do historii zapisuje tylko starą cenę
        }
        viewModelScope.launch {
            val card = repository.getCard(cardId) ?: return@launch
            val code = repository.fetchSetCode(card.setId)	// pobiera kod setu do linku cardmarket
            remote.update { it.copy(setCode = code) }
        }
    }

    fun refresh() {	// odświeża cenę przyciskiem, zawsze zapisuje do historii
        val card = uiState.value.card ?: return
        viewModelScope.launch { load(card, recordInHistory = true) }
    }

    private suspend fun load(card: CardEntity, recordInHistory: Boolean) {	// pobiera ceny z api i ewentualnie zapisuje do historii
        remote.update { it.copy(isRefreshing = true, error = null) }
        try {
            val dto = if (recordInHistory) {
                repository.refreshPrice(card)	// pobiera i zapisuje cenę
            } else {
                repository.fetchCardDetails(card.apiId)	// tylko pobiera, bez zapisu
            }
            remote.update { it.copy(details = dto, isRefreshing = false) }
        } catch (e: Exception) {
            remote.update {
                it.copy(
                    isRefreshing = false,
                    error = "Brak połączenia - pokazuję ostatnio zapisaną cenę."	// brak internetu, zostaje cena z bazy
                )
            }
        }
    }

    fun changeQuantity(delta: Int) {	// zmienia liczbę sztuk o +1 albo -1
        val card = uiState.value.card ?: return
        viewModelScope.launch { repository.setQuantity(card, card.quantity + delta) }
    }

    fun delete() {	// usuwa kartę i daje znać ekranowi, żeby wrócił
        val card = uiState.value.card ?: return
        viewModelScope.launch {
            repository.deleteCard(card)
            remote.update { it.copy(deleted = true) }
        }
    }

    companion object {
        const val CARD_ID_KEY = "cardId"	// nazwa argumentu w trasie details/{cardId}
        private const val STALE_AFTER_MS = 12 * 60 * 60 * 1000L	// po ilu godzinach cena jest stara (12 h)
    }
}
