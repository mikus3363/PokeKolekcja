package pl.pokekolekcja.data.remote

import com.google.gson.annotations.SerializedName

data class CardBriefDto(	// skrót karty z wyszukiwania
    val id: String,
    val localId: String?,
    val name: String?,
    val image: String?
)

data class CardDto(	        // pełne dane karty z api
    val id: String,
    val localId: String?,
    val name: String?,
    val image: String?,
    val rarity: String?,
    @SerializedName("set") val cardSet: SetBriefDto?,	// w json pole nazywa się set
    val pricing: PricingDto?	                                // ceny z cardmarket
)

data class SetBriefDto(	    // skrócone dane setu w karcie
    val id: String?,
    val name: String?,
    val cardCount: CardCountDto?
)

data class SetDto(	        // pełne dane setu
    val tcgOnline: String?	// kod setu
)

data class CardCountDto(	// ile kart jest w secie
    val official: Int?
)

data class PricingDto(	    // ceny z giełdy
    val cardmarket: CardmarketPriceDto?
)

data class CardmarketPriceDto(	// ceny z cardmarket w euro
    val avg: Double?,
    val low: Double?,
    val trend: Double?,	        // trend ceny
    val avg7: Double?,
    val avg30: Double?,
    @SerializedName("avg-holo") val avgHolo: Double?,
    @SerializedName("low-holo") val lowHolo: Double?,
    @SerializedName("trend-holo") val trendHolo: Double?,
    @SerializedName("avg7-holo") val avg7Holo: Double?,
    @SerializedName("avg30-holo") val avg30Holo: Double?
)

fun CardmarketPriceDto.bestEur(): Double? =	    // wybiera główną cenę w euro
    trend ?: avg ?: trendHolo ?: avgHolo ?: low ?: lowHolo
