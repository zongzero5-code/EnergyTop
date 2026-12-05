package com.energytop.app.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Dao
interface EnergyDao {

    // ---- Каталог ----
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertDrinks(drinks: List<Drink>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDrink(drink: Drink)

    @Query("SELECT * FROM drinks WHERE barcode = :barcode")
    suspend fun drink(barcode: String): Drink?

    @Query("SELECT COUNT(*) FROM drinks")
    fun drinkCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM drinks")
    suspend fun drinkTotal(): Int

    @Query(
        "SELECT * FROM drinks WHERE name LIKE '%' || :q || '%' OR brand LIKE '%' || :q || '%' " +
            "ORDER BY name LIMIT 200"
    )
    fun search(q: String): Flow<List<Drink>>

    // ---- Скани ----
    @Insert
    suspend fun insertScan(scan: ScanLog)

    @Query("SELECT COUNT(*) FROM scans WHERE ts >= :from")
    fun scansSince(from: Long): Flow<Int>

    @Query("SELECT COUNT(*) FROM scans WHERE ts >= :from")
    suspend fun scansSinceOnce(from: Long): Int

    @Query("SELECT COUNT(*) FROM scans WHERE barcode = :barcode AND ts >= :from")
    suspend fun scansOfBarcodeSince(barcode: String, from: Long): Int

    @Query("SELECT MAX(ts) FROM scans")
    suspend fun lastScanTs(): Long?

    @Query(
        """
        SELECT s.barcode AS barcode, d.name AS name, d.brand AS brand,
               d.imageUrl AS imageUrl, COUNT(*) AS cnt
        FROM scans s JOIN drinks d ON d.barcode = s.barcode
        WHERE s.ts >= :from
        GROUP BY s.barcode
        ORDER BY cnt DESC, MAX(s.ts) DESC
        LIMIT :limit
        """
    )
    fun topDrinks(from: Long, limit: Int): Flow<List<DrinkCount>>
}

@Database(entities = [Drink::class, ScanLog::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun dao(): EnergyDao

    companion object {
        @Volatile
        private var instance: AppDatabase? = null

        fun get(context: Context): AppDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(
                context.applicationContext,
                AppDatabase::class.java,
                "energy.db"
            ).build().also { instance = it }
        }
    }
}
