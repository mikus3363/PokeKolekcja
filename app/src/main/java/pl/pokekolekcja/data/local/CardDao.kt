package pl.pokekolekcja.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
abstract class CardDao {	                        // zapytania sql do bazy
    @Query("SELECT * FROM cards ORDER BY addedAt DESC")
    abstract fun observeAll(): Flow<List<CardEntity>>	    // pobiera wszystkie karty, lista sama się odświeża po zmianie

    @Query("SELECT * FROM cards WHERE id = :id")
    abstract fun observeById(id: Long): Flow<CardEntity?>	// pobiera jedną kartę i obserwuje jej zmiany

    @Query("SELECT * FROM cards WHERE id = :id")
    abstract suspend fun getById(id: Long): CardEntity?	    // pobiera jedną kartę jednorazowo

    @Query("SELECT * FROM cards WHERE apiId = :apiId LIMIT 1")
    abstract suspend fun findByApiId(apiId: String): CardEntity?	// szuka karty po id z tcgdex, żeby nie dodać jej drugi raz

    @Insert
    abstract suspend fun insert(card: CardEntity): Long	            // dodaje nową kartę i zwraca jej id

    @Update
    abstract suspend fun update(card: CardEntity)	                // zapisuje zmiany w karcie

    @Delete
    abstract suspend fun delete(card: CardEntity)	                // usuwa kartę

    @Insert
    abstract suspend fun insertPrice(entry: PriceHistoryEntity)	    // dodaje jeden odczyt ceny do historii

    @Query("SELECT * FROM price_history WHERE cardId = :cardId ORDER BY recordedAt ASC")
    abstract fun observePriceHistory(cardId: Long): Flow<List<PriceHistoryEntity>>	// pobiera historię cen jednej karty od najstarszej

    @Query("SELECT * FROM price_history ORDER BY recordedAt ASC")
    abstract fun observeAllPriceHistory(): Flow<List<PriceHistoryEntity>>	        // pobiera historię cen wszystkich kart do wykresu kolekcji

    @Transaction
    open suspend fun insertWithFirstPrice(card: CardEntity): Long {	                // dodaje kartę i od razu pierwszy punkt historii w jednej transakcji
        val id = insert(card)
        insertPrice(
            PriceHistoryEntity(
                cardId = id,
                priceEur = card.priceEur,
                recordedAt = card.addedAt
            )
        )
        return id
    }

    @Transaction
    open suspend fun updateWithPrice(card: CardEntity, recordedAt: Long) {	        // zapisuje nową cenę karty i dopisuje ją do historii
        update(card)
        insertPrice(
            PriceHistoryEntity(
                cardId = card.id,
                priceEur = card.priceEur,
                recordedAt = recordedAt
            )
        )
    }
}
