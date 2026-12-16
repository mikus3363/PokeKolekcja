package pl.pokekolekcja.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "cards",	                                // tabela z kartami w kolekcji
    indices = [Index(value = ["apiId"], unique = true)]	    // ta sama karta z api może być tylko raz
)
data class CardEntity(	// jeden wiersz tabeli to jedna karta w kolekcji
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,	        // numer karty w bazie
    val apiId: String,	        // id karty w tcgdex
    val name: String,	        // nazwa karty
    val localId: String,	    // numer karty w secie
    val setId: String?,	        // id setu w tcgdex
    val setName: String?,	    // nazwa setu
    val setCardCount: Int?,	    // ile kart jest w secie
    val rarity: String?,	    // rzadkość karty
    val imageUrl: String?,	    // adres obrazka karty z tcgdex
    val photoPath: String? = null,	// ścieżka do zdjęcia z aparatu
    val priceEur: Double?,	    // cena z cardmarket w euro
    val quantity: Int = 1,	    // ile sztuk tej karty mamy
    val addedAt: Long,	        // kiedy dodano kartę
    val priceUpdatedAt: Long?	// kiedy ostatnio pobrano cenę
)

fun CardEntity.totalValueEur(): Double = (priceEur ?: 0.0) * quantity	// wartość wszystkich sztuk w euro
