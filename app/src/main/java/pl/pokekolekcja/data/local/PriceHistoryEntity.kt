package pl.pokekolekcja.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "price_history",	    // tabela z historią cen
    foreignKeys = [
        ForeignKey(
            entity = CardEntity::class,
            parentColumns = ["id"],
            childColumns = ["cardId"],
            onDelete = ForeignKey.CASCADE	// usunięcie karty usuwa historię
        )
    ],
    indices = [Index("cardId")]	// przyspiesza szukanie historii po karcie
)
data class PriceHistoryEntity(	    // jeden wiersz to jeden odczyt ceny karty
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val cardId: Long,	    // do której karty należy odczyt
    val priceEur: Double?,	// cena w euro w tym momencie
    val recordedAt: Long	// kiedy zapisano odczyt
)
