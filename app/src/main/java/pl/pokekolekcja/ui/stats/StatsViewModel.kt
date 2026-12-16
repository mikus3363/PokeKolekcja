package pl.pokekolekcja.ui.stats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import pl.pokekolekcja.data.EurRate
import pl.pokekolekcja.data.ExchangeRateRepository
import pl.pokekolekcja.data.CardRepository
import pl.pokekolekcja.data.local.CardEntity
import pl.pokekolekcja.data.local.PriceHistoryEntity
import pl.pokekolekcja.data.local.totalValueEur
import pl.pokekolekcja.ui.common.ChartPoint

data class GroupStat(val label: String, val count: Int, val valueEur: Double)	// jedna grupa w zestawieniu

data class StatsUiState(	// wszystko, co pokazuje ekran statystyk
    val totalCards: Int = 0,
    val uniqueCards: Int = 0,
    val totalEur: Double = 0.0,
    val totalPln: Double? = null,	// wartość w złotówkach, null jak nie ma kursu
    val eurRate: EurRate? = null,	// kurs użyty do przeliczenia
    val mostValuable: List<CardEntity> = emptyList(),	// 5 najdroższych kart
    val bySet: List<GroupStat> = emptyList(),
    val byRarity: List<GroupStat> = emptyList(),
    val valueHistory: List<ChartPoint> = emptyList(),	// punkty do wykresu wartości kolekcji
    val isLoading: Boolean = true
)

class StatsViewModel(	// logika ekranu statystyk
    repository: CardRepository,
    private val exchangeRates: ExchangeRateRepository
) : ViewModel() {
    val uiState: StateFlow<StatsUiState> =	// liczy statystyki od nowa po każdej zmianie w bazie albo kursie
        combine(
            repository.collection,
            repository.allPriceHistory,
            exchangeRates.eurRate
        ) { cards, history, rate ->
            computeStats(cards, history, rate)
        }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), StatsUiState())

    init {
        viewModelScope.launch { exchangeRates.refreshIfStale() }	// pobiera kurs euro przy wejściu na ekran
    }

    private fun computeStats(	// liczy wszystkie statystyki z listy kart
        cards: List<CardEntity>,
        history: List<PriceHistoryEntity>,
        rate: EurRate?
    ): StatsUiState {
        val totalCards = cards.sumOf { it.quantity }
        val totalEur = cards.sumOf { it.totalValueEur() }
        return StatsUiState(
            totalCards = totalCards,
            uniqueCards = cards.size,
            totalEur = totalEur,
            totalPln = rate?.let { totalEur * it.plnPerEur },	// przelicza euro na złotówki po kursie nbp
            eurRate = rate,
            mostValuable = cards
                .filter { it.priceEur != null }
                .sortedByDescending { it.priceEur }
                .take(5),
            bySet = group(cards) { it.setName ?: "Nieznany set" },	// karty pogrupowane po setach
            byRarity = group(cards) { it.rarity ?: "Brak danych" },	// karty pogrupowane po rzadkości
            valueHistory = valueHistory(cards, history),
            isLoading = false
        )
    }

    private fun valueHistory(cards: List<CardEntity>, history: List<PriceHistoryEntity>): List<ChartPoint> {	// odtwarza wartość kolekcji w czasie z historii cen
        val quantity = cards.associate { it.id to it.quantity }
        val lastPrice = mutableMapOf<Long, Double>()	// ostatnia znana cena każdej karty
        val points = mutableListOf<ChartPoint>()
        for (entry in history.sortedBy { it.recordedAt }) {	// idzie po odczytach od najstarszego
            if (entry.cardId !in quantity) continue
            entry.priceEur?.let { lastPrice[entry.cardId] = it }
            val total = lastPrice.entries.sumOf { (id, price) -> price * (quantity[id] ?: 0) }	// suma: cena razy liczba sztuk
            val point = ChartPoint(entry.recordedAt, total)
            if (points.isNotEmpty() && entry.recordedAt - points.last().time < 60_000) {	// odczyty z tej samej minuty łączy w jeden punkt
                points[points.lastIndex] = point
            } else {
                points += point
            }
        }
        return points
    }

    private fun group(cards: List<CardEntity>, key: (CardEntity) -> String): List<GroupStat> =	// grupuje karty i bierze 6 największych grup
        cards.groupBy(key)
            .map { (label, list) ->
                GroupStat(label, list.sumOf { it.quantity }, list.sumOf { it.totalValueEur() })
            }
            .sortedByDescending { it.count }
            .take(6)
}
