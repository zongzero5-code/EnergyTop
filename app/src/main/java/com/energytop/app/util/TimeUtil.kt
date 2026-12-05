package com.energytop.app.util

import java.util.Calendar
import java.util.Locale

enum class Period(val label: String) {
    DAY("День"),
    MONTH("Місяць"),
    ALL("Весь час")
}

object TimeUtil {

    fun startOfDay(now: Long = System.currentTimeMillis()): Long {
        val c = Calendar.getInstance().apply {
            timeInMillis = now
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return c.timeInMillis
    }

    fun startOfMonth(now: Long = System.currentTimeMillis()): Long {
        val c = Calendar.getInstance().apply {
            timeInMillis = now
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return c.timeInMillis
    }

    fun start(period: Period, now: Long = System.currentTimeMillis()): Long = when (period) {
        Period.DAY -> startOfDay(now)
        Period.MONTH -> startOfMonth(now)
        Period.ALL -> 0L
    }

    /** Ідентифікатор таблиці лідерів у Firestore: day_20261205, month_202612, all */
    fun boardId(period: Period, now: Long = System.currentTimeMillis()): String {
        val c = Calendar.getInstance().apply { timeInMillis = now }
        val y = c.get(Calendar.YEAR)
        val m = c.get(Calendar.MONTH) + 1
        val d = c.get(Calendar.DAY_OF_MONTH)
        return when (period) {
            Period.DAY -> String.format(Locale.US, "day_%04d%02d%02d", y, m, d)
            Period.MONTH -> String.format(Locale.US, "month_%04d%02d", y, m)
            Period.ALL -> "all"
        }
    }
}
