package com.energytop.app.data

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import kotlinx.coroutines.delay
import java.util.concurrent.TimeUnit

/**
 * Сама підтягує нові енергетики з інтернету.
 * Кожен запуск забирає кілька сторінок з Open Food Facts і запам'ятовує, де зупинилась.
 * Коли список закінчується, починає з першої сторінки (так підхоплює нові додавання).
 */
class CatalogSyncWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {

    override suspend fun doWork(): Result {
        val dao = AppDatabase.get(applicationContext).dao()
        val prefs = Prefs(applicationContext)
        var page = prefs.syncPage()

        repeat(PAGES_PER_RUN) {
            val result = try {
                OpenFoodFacts.energyPage(page)
            } catch (e: Exception) {
                return Result.retry()
            }
            if (result.rawCount == 0) {
                prefs.setSyncPage(1)
                return Result.success()
            }
            dao.insertDrinks(result.drinks)
            page++
            prefs.setSyncPage(page)
            // OFF обмежує пошукові запити (~10 на хвилину), тримаємо паузу
            delay(7_000)
        }
        return Result.success()
    }

    companion object {
        private const val PAGES_PER_RUN = 8

        private fun constraints() = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        fun schedule(ctx: Context) {
            val request = PeriodicWorkRequestBuilder<CatalogSyncWorker>(12, TimeUnit.HOURS)
                .setConstraints(constraints())
                .build()
            WorkManager.getInstance(ctx).enqueueUniquePeriodicWork(
                "catalog_periodic",
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }

        fun runNow(ctx: Context) {
            val request = OneTimeWorkRequestBuilder<CatalogSyncWorker>()
                .setConstraints(constraints())
                .build()
            WorkManager.getInstance(ctx).enqueueUniqueWork(
                "catalog_now",
                ExistingWorkPolicy.KEEP,
                request
            )
        }
    }
}
