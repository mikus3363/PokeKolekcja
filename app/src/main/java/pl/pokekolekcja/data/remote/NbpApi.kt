package pl.pokekolekcja.data.remote

import com.google.gson.annotations.SerializedName
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import java.util.concurrent.TimeUnit
import okhttp3.OkHttpClient

interface NbpApi {	    // zapytania z kursami walut
    @GET("exchangerates/rates/a/eur/?format=json")
    suspend fun getEurRate(): NbpRateResponse	// aktualny średni kurs euro

    companion object {
        private const val BASE_URL = "https://api.nbp.pl/api/"	// api nbp

        fun create(): NbpApi {	                    // tworzy klienta retrofit
            val client = OkHttpClient.Builder()
                .connectTimeout(15, TimeUnit.SECONDS)	    // max 15 s na połączenie
                .readTimeout(15, TimeUnit.SECONDS)
                .build()
            return Retrofit.Builder()
                .baseUrl(BASE_URL)
                .client(client)
                .addConverterFactory(GsonConverterFactory.create())	// zamiana json na obiekty kotlina
                .build()
                .create(NbpApi::class.java)
        }
    }
}

data class NbpRateResponse(	    // odpowiedź nbp z listą kursów
    @SerializedName(value = "rates", alternate = ["Rates"]) val rates: List<NbpRate>?
)

data class NbpRate(	            // jeden kurs
    @SerializedName(value = "mid", alternate = ["Mid"]) val mid: Double?	// średni kurs
)
