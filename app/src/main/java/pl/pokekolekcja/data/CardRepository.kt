package pl.pokekolekcja.data

import kotlinx.coroutines.flow.Flow
import pl.pokekolekcja.data.local.CardDao
import pl.pokekolekcja.data.local.CardEntity
import pl.pokekolekcja.data.local.PriceHistoryEntity
import pl.pokekolekcja.data.remote.CardBriefDto
import pl.pokekolekcja.data.remote.CardDto
import pl.pokekolekcja.data.remote.TcgdexApi
import pl.pokekolekcja.data.remote.bestEur

data class SearchResult(	// lista kart
    val cards: List<CardBriefDto>,
    val numberMatched: Boolean
)

class CardRepository(	    // łączy bazę room z api tcgdex
    private val dao: CardDao,
    private val api: TcgdexApi
) {
    val collection: Flow<List<CardEntity>> = dao.observeAll()	            // wszystkie karty z bazy, odświeżają się same przez observeAll

    fun observeCard(id: Long): Flow<CardEntity?> = dao.observeById(id)	    // jedna karta z bazy

    fun observePriceHistory(cardId: Long): Flow<List<PriceHistoryEntity>> =	// historia cen jednej karty
        dao.observePriceHistory(cardId)

    val allPriceHistory: Flow<List<PriceHistoryEntity>> = dao.observeAllPriceHistory()	// historia cen wszystkich kart

    suspend fun getCard(id: Long): CardEntity? = dao.getById(id)	        // pobiera kartę z bazy jednorazowo

    suspend fun deleteCard(card: CardEntity) = dao.delete(card)	            // usuwa kartę z bazy

    suspend fun setQuantity(card: CardEntity, quantity: Int) {	            // zmienia liczbę sztuk
        if (quantity >= 1) dao.update(card.copy(quantity = quantity))
    }

    suspend fun searchCards(name: String, number: String?): SearchResult {	// szuka kart w api po nazwie i opcjonalnie numerze
        val results = api.searchCards(name.trim())	                    // pyta api o karty z tą nazwą
        val wanted = number?.let(::normalizeNumber)	            // ujednolica wpisany numer
        if (wanted.isNullOrEmpty()) return SearchResult(results, numberMatched = false)	// brak numeru, zwraca wszystkie wyniki

        val filtered = results.filter { it.localId?.let(::normalizeNumber) == wanted }	// zostawia tylko karty z danym numerem
        return if (filtered.isNotEmpty()) {
            SearchResult(filtered, numberMatched = true)	    // numer pasuje, zwraca te karty
        } else {	    // numer nie pasował, zwraca wszystko dla nazwy
            SearchResult(results, numberMatched = false)
        }
    }

    suspend fun fetchCardDetails(apiId: String): CardDto = api.getCard(apiId)	// pobiera pełne dane karty z api

    private val setCodes = mutableMapOf<String, String?>()	// zapamiętane kody setów, żeby nie pytać api kilka razy

    suspend fun fetchSetCode(setId: String?): String? {	// zwraca kod setu, np. CEL, do szukania na cardmarket
        if (setId == null) return null
        if (setCodes.containsKey(setId)) return setCodes[setId]	// jak już mamy kod, to nie pytamy api
        val code = try {
            api.getSet(setId).tcgOnline?.takeIf { it.isNotBlank() }
        } catch (e: Exception) {	// brak internetu, zwraca null
            return null
        }
        setCodes[setId] = code
        return code
    }

    suspend fun addToCollection(apiId: String): Long {	    // dodaje kartę do kolekcji lub zwiększa liczbę sztuk
        val dto = api.getCard(apiId)	                // pobiera kartę z cenami z api
        val now = System.currentTimeMillis()
        val eur = dto.pricing?.cardmarket?.bestEur()	// cena w euro z cardmarket

        val existing = dao.findByApiId(apiId)	// sprawdza, czy karta jest w kolekcji
        return if (existing != null) {
            dao.updateWithPrice(
                existing.copy(
                    quantity = existing.quantity + 1,	// jest, więc dodaje jedną sztukę
                    priceEur = eur ?: existing.priceEur,
                    priceUpdatedAt = now
                ),
                recordedAt = now
            )
            existing.id
        } else {
            dao.insertWithFirstPrice(dto.toEntity(eur, now))	// nie ma, więc zapisuje nową kartę
        }
    }

    suspend fun refreshPrice(card: CardEntity): CardDto {	// pobiera aktualną cenę, zapisuje i dopisuje do historii
        val dto = api.getCard(card.apiId)
        val now = System.currentTimeMillis()
        dao.updateWithPrice(
            card.copy(
                priceEur = dto.pricing?.cardmarket?.bestEur() ?: card.priceEur,
                priceUpdatedAt = now
            ),
            recordedAt = now
        )
        return dto
    }

    private fun CardDto.toEntity(eur: Double?, now: Long) = CardEntity(	    // zamienia dane z api na wiersz do bazy
        apiId = id,
        name = name ?: id,
        localId = localId ?: "?",
        setId = cardSet?.id,
        setName = cardSet?.name,
        setCardCount = cardSet?.cardCount?.official,
        rarity = rarity,
        imageUrl = image,
        priceEur = eur,
        addedAt = now,
        priceUpdatedAt = now
    )

    companion object {
        fun normalizeNumber(raw: String): String {	     // ujednolica numer karty, np. 136/189 -> 136, 007 -> 7, tg01 -> TG1
            val beforeSlash = raw.substringBefore('/').trim().uppercase()
            val prefix = beforeSlash.takeWhile { it.isLetter() }
            val digits = beforeSlash.drop(prefix.length).trimStart('0')
            return prefix + digits.ifEmpty { if (beforeSlash.length > prefix.length) "0" else "" }
        }
    }
}
