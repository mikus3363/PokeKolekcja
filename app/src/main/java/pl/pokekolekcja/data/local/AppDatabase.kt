package pl.pokekolekcja.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(	    // baza room z dwiema tabelami
    entities = [CardEntity::class, PriceHistoryEntity::class],
    version = 2,	// wersja bazy, przy zmianie tabel trzeba ją podbić
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {	// główna klasa bazy
    abstract fun cardDao(): CardDao	            // daje dostęp do zapytań na kartach

    companion object {
        @Volatile
        private var instance: AppDatabase? = null	// instancja bazy

        fun getInstance(context: Context): AppDatabase =	// zwraca bazę, a jak jej nie ma to ją tworzy
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "pokekolekcja.db"	            // nazwa pliku bazy
                )
                    .fallbackToDestructiveMigration()	    // przy zmianie tabel kasuje bazę i tworzy ją od nowa
                    .build()
                    .also { instance = it }
            }
    }
}
