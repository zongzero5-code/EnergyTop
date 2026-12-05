package com.energytop.app

import android.app.Application
import com.energytop.app.data.AppDatabase
import com.energytop.app.data.BillingManager
import com.energytop.app.data.EnergyRepository
import com.energytop.app.data.FirebaseLeaderboard
import com.energytop.app.data.LeaderboardService
import com.energytop.app.data.LocalLeaderboard
import com.energytop.app.data.Prefs
import com.energytop.app.data.ScanGuard
import com.google.firebase.FirebaseApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/** Простий ручний DI: усе, що живе поки живе процес. */
class AppContainer(app: Application) {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val db = AppDatabase.get(app)
    val prefs = Prefs(app)

    val leaderboard: LeaderboardService =
        if (FirebaseApp.getApps(app).isNotEmpty()) FirebaseLeaderboard() else LocalLeaderboard()

    val repo = EnergyRepository(app, db.dao(), ScanGuard(db.dao()), leaderboard, prefs, scope)
    val billing = BillingManager(app, prefs, scope)
}
