package pl.pokekolekcja.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import pl.pokekolekcja.data.remote.NbpApi

data class EurRate(val plnPerEur: Double)	// kurs euro z nbp

class ExchangeRateRepository(context: Context, private val api: NbpApi) {	// pobiera i zapamiętuje kurs euro z nbp
    private val prefs = context.getSharedPreferences("exchange_rates", Context.MODE_PRIVATE)	// pamięć na zapisany kurs

    private val _eurRate = MutableStateFlow(loadSaved())	// aktualny kurs
    val eurRate: StateFlow<EurRate?> = _eurRate.asStateFlow()	    // kurs do odczytu przez viewmodele

    suspend fun refreshIfStale() {	    // pobiera nowy kurs, jeśli zapisany ma więcej niż 6 h
        val fetchedAt = prefs.getLong(KEY_FETCHED_AT, 0L)
        if (_eurRate.value != null && System.currentTimeMillis() - fetchedAt < REFRESH_EVERY_MS) return	// kurs jest świeży, więc nic nie robi
        try {
            val rate = api.getEurRate().rates?.firstOrNull() ?: return	// pyta api nbp o kurs
            val mid = rate.mid ?: return
            prefs.edit()	        // zapisuje kurs w telefonie, żeby działał bez internetu
                .putFloat(KEY_MID, mid.toFloat())
                .putLong(KEY_FETCHED_AT, System.currentTimeMillis())
                .apply()
            _eurRate.value = EurRate(mid)
        } catch (e: Exception) {	// brak internetu, zostaje ostatni zapisany kurs
        }
    }

    private fun loadSaved(): EurRate? {	    // wczytuje kurs zapisany w telefonie
        if (!prefs.contains(KEY_MID)) return null
        return EurRate(prefs.getFloat(KEY_MID, 0f).toDouble())
    }

    private companion object {
        const val KEY_MID = "eur_pln_mid"
        const val KEY_FETCHED_AT = "eur_pln_fetched_at"
        const val REFRESH_EVERY_MS = 6 * 60 * 60 * 1000L	// kurs można pobierać ponownie po (6 h)
    }
}
