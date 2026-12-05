package com.energytop.app.data

import android.content.Context
import androidx.glance.appwidget.updateAll
import com.energytop.app.widget.EnergyWidget
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

sealed interface ScanResult {
    data class Success(val drink: Drink) : ScanResult
    data class Rejected(val reason: String) : ScanResult
}

class EnergyRepository(
    private val context: Context,
    private val dao: EnergyDao,
    private val guard: ScanGuard,
    private val leaderboard: LeaderboardService,
    private val prefs: Prefs,
    private val scope: CoroutineScope
) {
    private val barcodeRegex = Regex("\\d{8,14}")

    /** Повний шлях скану: формат -> античіт -> каталог/інтернет -> запис -> хмара -> віджет. */
    suspend fun processScan(raw: String): ScanResult {
        val code = raw.trim()
        if (!barcodeRegex.matches(code)) {
            return ScanResult.Rejected("Це не схоже на штрихкод напою")
        }

        guard.check(code)?.let { return ScanResult.Rejected(it) }

        val drink = dao.drink(code) ?: when (val lookup = OpenFoodFacts.lookup(code)) {
            is OpenFoodFacts.Lookup.Found -> lookup.drink.also { dao.insertDrink(it) }
            OpenFoodFacts.Lookup.NotEnergy -> return ScanResult.Rejected("Це не енергетик")
            OpenFoodFacts.Lookup.NotFound ->
                return ScanResult.Rejected("Такого штрихкоду немає в базі")
            is OpenFoodFacts.Lookup.Error ->
                return ScanResult.Rejected("Немає зв'язку з інтернетом. Спробуй ще раз")
        }

        dao.insertScan(ScanLog(barcode = code, ts = System.currentTimeMillis()))

        val s = prefs.current()
        scope.launch {
            try {
                leaderboard.recordScan(code, s.nickname.ifBlank { "Гравець" }, s.emoji)
            } catch (_: Exception) {
                // Хмара недоступна: локальний запис уже збережений
            }
        }
        try {
            EnergyWidget().updateAll(context)
        } catch (_: Exception) {
        }
        return ScanResult.Success(drink)
    }
}
