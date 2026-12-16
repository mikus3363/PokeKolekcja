package pl.pokekolekcja.ui.common

import android.net.Uri
import pl.pokekolekcja.data.local.CardEntity

    object MarketUrls {	    // buduje linki do szukania karty na cardmarket i ebay
    private const val EBAY_SINGLE_CARDS_CATEGORY = 183454	// kategoria ebay z pojedynczymi kartami

    fun printedNumbers(localId: String, setCardCount: Int?): List<String> {	    // numer w obu zapisach
        if (setCardCount == null) return listOf(localId)
        val number = localId.toIntOrNull()
            ?: return listOf("$localId/$setCardCount")
        return listOf(
            "$number/$setCardCount",
            "%03d/%03d".format(number, setCardCount)
        ).distinct()
    }

    fun ebayQuery(card: CardEntity): String {	    // fraza dla ebay
        val numbers = printedNumbers(card.localId, card.setCardCount)
        return if (card.setCardCount == null) {
            listOfNotNull(card.name, card.setName).joinToString(" ")	    // szukamy po nazwie i secie
        } else if (numbers.size > 1) {
            "${card.name} ${numbers.joinToString(",", "(", ")")}"	// nawias z przecinkiem to "albo"
        } else {
            "${card.name} ${numbers.first()}"
        }
    }

    fun ebay(card: CardEntity): String =	                            // link do wyszukiwania na ebay
        "https://www.ebay.com/sch/i.html?_nkw=${Uri.encode(ebayQuery(card))}" +
            "&_sacat=$EBAY_SINGLE_CARDS_CATEGORY"

    fun cardmarketQuery(card: CardEntity, setCode: String?): String =	// fraza dla cardmarket
        if (setCode != null) "${card.name} $setCode" else card.name

    fun cardmarket(card: CardEntity, setCode: String?): String =	    // link do wyszukiwania na cardmarket
        "https://www.cardmarket.com/en/Pokemon/Products/Search?searchString=" +
            Uri.encode(cardmarketQuery(card, setCode))
}
