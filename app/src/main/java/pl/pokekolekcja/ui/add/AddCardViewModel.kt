package pl.pokekolekcja.ui.add

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import pl.pokekolekcja.data.CardRepository
import pl.pokekolekcja.data.remote.CardBriefDto
import pl.pokekolekcja.data.remote.CardDto

data class PreviewState(	// stan okienka z podglądem karty przed dodaniem
    val brief: CardBriefDto,
    val details: CardDto? = null,
    val isLoading: Boolean = true,
    val isAdding: Boolean = false,
    val error: String? = null
)

data class AddCardUiState(	// wszystko, co pokazuje ekran dodawania
    val name: String = "",
    val number: String = "",
    val isSearching: Boolean = false,
    val results: List<CardBriefDto> = emptyList(),
    val numberMatched: Boolean? = null,
    val hasSearched: Boolean = false,
    val error: String? = null,
    val preview: PreviewState? = null,
    val addedCardId: Long? = null
)

class AddCardViewModel(private val repository: CardRepository) : ViewModel() {	// logika ekranu dodawania karty
    private val _uiState = MutableStateFlow(AddCardUiState())	// stan ekranu
    val uiState: StateFlow<AddCardUiState> = _uiState.asStateFlow()	    // stan do odczytu przez ekran

    fun onNameChange(value: String) = _uiState.update { it.copy(name = value) }

    fun onNumberChange(value: String) = _uiState.update { it.copy(number = value) }

    fun search() {	// szuka kart w api
        val name = _uiState.value.name.trim()
        val number = _uiState.value.number.trim().ifEmpty { null }
        if (name.length < 2) {	// za krótka nazwa, pokazuje błąd
            _uiState.update { it.copy(error = "Wpisz co najmniej 2 litery nazwy karty") }
            return
        }
        _uiState.update { it.copy(isSearching = true, error = null) }
        viewModelScope.launch {
            try {
                val result = repository.searchCards(name, number)	// pyta repozytorium o karty
                _uiState.update {
                    it.copy(
                        isSearching = false,
                        hasSearched = true,
                        results = result.cards,
                        numberMatched = if (number == null) null else result.numberMatched
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(isSearching = false, error = networkMessage(e))
                }
            }
        }
    }

    fun openPreview(brief: CardBriefDto) {	// otwiera podgląd i pobiera ceny karty
        _uiState.update { it.copy(preview = PreviewState(brief)) }
        viewModelScope.launch {
            try {
                val details = repository.fetchCardDetails(brief.id)	// pobiera pełne dane karty
                _uiState.update { s ->
                    s.copy(preview = s.preview?.copy(details = details, isLoading = false))
                }
            } catch (e: Exception) {
                _uiState.update { s ->
                    s.copy(preview = s.preview?.copy(isLoading = false, error = networkMessage(e)))
                }
            }
        }
    }

    fun closePreview() = _uiState.update { it.copy(preview = null) }	// zamyka podgląd

    fun addPreviewedCard() {	// dodaje kartę z podglądu do kolekcji
        val preview = _uiState.value.preview ?: return
        _uiState.update { it.copy(preview = preview.copy(isAdding = true, error = null)) }
        viewModelScope.launch {
            try {
                val id = repository.addToCollection(preview.brief.id)	// zapisuje kartę w bazie
                _uiState.update { it.copy(preview = null, addedCardId = id) }
            } catch (e: Exception) {
                _uiState.update { s ->
                    s.copy(preview = s.preview?.copy(isAdding = false, error = networkMessage(e)))
                }
            }
        }
    }

    fun onAddedHandled() = _uiState.update {	// czyści formularz po dodaniu
        AddCardUiState()
    }

    private fun networkMessage(e: Exception): String =	// gdy nie ma internetu
        "Nie udało się połączyć z TCGdex. Sprawdź internet i spróbuj ponownie. (${e.javaClass.simpleName})"
}
