package com.energytop.app.data

import com.energytop.app.util.TimeUtil

/**
 * Античіт на боці телефону. Штрихкод однаковий на всіх банках одного смаку,
 * тому саме сканування нічого не доводить: захист у обмеженнях.
 * Серверна частина (Firestore rules + App Check) описана в README.
 */
class ScanGuard(private val dao: EnergyDao) {

    companion object {
        const val COOLDOWN_MS = 5 * 60_000L   // пауза між сканами
        const val DAILY_LIMIT = 10            // всього банок на добу
        const val SAME_BARCODE_DAILY = 3      // одного смаку на добу
    }

    /** null = можна зараховувати; інакше текст причини відмови. */
    suspend fun check(barcode: String, now: Long = System.currentTimeMillis()): String? {
        val last = dao.lastScanTs()
        if (last != null) {
            if (now < last) {
                return "Час на телефоні виглядає зміненим. Виправ годинник і спробуй ще раз"
            }
            val waitMs = COOLDOWN_MS - (now - last)
            if (waitMs > 0) {
                val minutes = (waitMs / 1000 + 59) / 60
                return "Зачекай ще $minutes хв перед наступним сканом"
            }
        }
        val dayStart = TimeUtil.startOfDay(now)
        if (dao.scansSinceOnce(dayStart) >= DAILY_LIMIT) {
            return "Ліміт на сьогодні: $DAILY_LIMIT банок"
        }
        if (dao.scansOfBarcodeSince(barcode, dayStart) >= SAME_BARCODE_DAILY) {
            return "Цей смак уже зарахований $SAME_BARCODE_DAILY рази сьогодні"
        }
        return null
    }
}
