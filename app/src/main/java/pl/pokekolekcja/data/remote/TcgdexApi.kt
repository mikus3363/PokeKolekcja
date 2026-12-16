package pl.pokekolekcja.data.remote

import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

interface TcgdexApi {	    // zapytania do api tcgdex
    @GET("cards")
    suspend fun searchCards(@Query("name") name: String): List<CardBriefDto>	// szuka kart po nazwie

    @GET("cards/{id}")
    suspend fun getCard(@Path("id") id: String): CardDto	// pobiera dane jednej karty z cenami

    @GET("sets/{id}")
    suspend fun getSet(@Path("id") id: String): SetDto	    // pobiera dane setu

    companion object {
        private const val BASE_URL = "https://api.tcgdex.net/v2/en/"	// adres api tcgdex

        fun create(): TcgdexApi {	    // tworzy klienta retrofit
            val logging = HttpLoggingInterceptor().apply {	    // wypisuje zapytania w logcat
                level = HttpLoggingInterceptor.Level.BASIC
            }
            val client = OkHttpClient.Builder()
                .addInterceptor(logging)
                .connectTimeout(20, TimeUnit.SECONDS)	    // max 20 s na połączenie
                .readTimeout(20, TimeUnit.SECONDS)
                .build()

            return Retrofit.Builder()
                .baseUrl(BASE_URL)
                .client(client)
                .addConverterFactory(GsonConverterFactory.create())	    // zamiana json na obiekty kotlina
                .build()
                .create(TcgdexApi::class.java)
        }
    }
}
