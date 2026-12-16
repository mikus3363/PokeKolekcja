package pl.pokekolekcja.ui.common

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val PL: Locale = Locale.forLanguageTag("pl-PL")	// polski format liczb, np. przecinek zamiast kropki

fun formatEur(value: Double?): String =	        // cena w euro
    value?.let { String.format(PL, "%.2f €", it) } ?: "-"

fun formatPln(value: Double?): String =	        // kwota w złotówkach
    value?.let { String.format(PL, "%.2f zł", it) } ?: "-"

fun formatChange(percent: Double): String {	    // zmiana w procentach ze strzałką, np. ▲ +5,2%
    val arrow = when {
        percent > 0.05 -> "▲"
        percent < -0.05 -> "▼"
        else -> "■"
    }
    return "$arrow ${String.format(PL, "%+.1f%%", percent)}"
}

fun formatDate(millis: Long?): String =	        // data i godzina
    millis?.let { SimpleDateFormat("dd.MM.yyyy HH:mm", PL).format(Date(it)) } ?: "-"

fun cardImageUrl(base: String?, quality: String = "low"): String? =	    // dokleja do adresu obrazka
    base?.let { "$it/$quality.png" }

fun cardNumber(localId: String, setCardCount: Int?): String =	        // numer karty jak na karcie
    if (setCardCount != null) "$localId/$setCardCount" else localId
