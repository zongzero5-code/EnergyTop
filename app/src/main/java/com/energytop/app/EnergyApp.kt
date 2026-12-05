package com.energytop.app

import android.app.Application
import com.energytop.app.data.CatalogSyncWorker
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.playintegrity.PlayIntegrityAppCheckProviderFactory
import kotlinx.coroutines.launch

class EnergyApp : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()

        // Play Integrity: Firebase приймає запити лише від справжньої апки з Google Play
        // (діє після ввімкнення enforcement у консолі Firebase, див. README).
        if (FirebaseApp.getApps(this).isNotEmpty()) {
            FirebaseAppCheck.getInstance()
                .installAppCheckProviderFactory(PlayIntegrityAppCheckProviderFactory.getInstance())
        }

        container = AppContainer(this)
        container.billing.connect()

        CatalogSyncWorker.schedule(this)
        // Порожній каталог на першому запуску: наповнюємо одразу
        container.scope.launch {
            if (container.db.dao().drinkTotal() < 50) CatalogSyncWorker.runNow(this@EnergyApp)
        }
    }
}
