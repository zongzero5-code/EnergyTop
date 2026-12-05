package com.energytop.app.ui

import android.app.Activity
import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.energytop.app.EnergyApp
import com.energytop.app.data.CatalogSyncWorker
import com.energytop.app.data.Drink
import com.energytop.app.data.LbEntry
import com.energytop.app.data.ScanResult
import com.energytop.app.data.Settings
import com.energytop.app.ui.theme.ThemeMode
import com.energytop.app.util.Period
import com.energytop.app.util.TimeUtil
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface ScanUi {
    data object Idle : ScanUi
    data object Busy : ScanUi
    data class Done(val drink: Drink) : ScanUi
    data class Fail(val reason: String) : ScanUi
}

data class LbUi(
    val loading: Boolean = false,
    val entries: List<LbEntry> = emptyList(),
    val error: String? = null,
    val myUid: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
class MainViewModel(app: Application) : AndroidViewModel(app) {

    private val c = (app as EnergyApp).container
    private val dao = c.db.dao()
    private val whileSubscribed = SharingStarted.WhileSubscribed(5_000)

    // Годинник, щоб "сьогодні" і "місяць" перемикались самі після півночі
    private val clock = flow {
        while (true) {
            emit(System.currentTimeMillis())
            delay(60_000)
        }
    }
    private val dayStart = clock.map { TimeUtil.startOfDay(it) }.distinctUntilChanged()
    private val monthStart = clock.map { TimeUtil.startOfMonth(it) }.distinctUntilChanged()

    // ---- Налаштування ----
    val settings: StateFlow<Settings> =
        c.prefs.settings.stateIn(viewModelScope, SharingStarted.Eagerly, Settings())
    val price: StateFlow<String?> = c.billing.price

    // ---- Головна ----
    val period = MutableStateFlow(Period.DAY)
    val today: StateFlow<Int> = dayStart.flatMapLatest { dao.scansSince(it) }
        .stateIn(viewModelScope, whileSubscribed, 0)
    val month: StateFlow<Int> = monthStart.flatMapLatest { dao.scansSince(it) }
        .stateIn(viewModelScope, whileSubscribed, 0)
    val total: StateFlow<Int> = dao.scansSince(0L).stateIn(viewModelScope, whileSubscribed, 0)

    val topDrinks = combine(period, dayStart, monthStart) { p, d, m ->
        when (p) {
            Period.DAY -> d
            Period.MONTH -> m
            Period.ALL -> 0L
        }
    }.distinctUntilChanged()
        .flatMapLatest { dao.topDrinks(it, 30) }
        .stateIn(viewModelScope, whileSubscribed, emptyList())

    // ---- Каталог ----
    val query = MutableStateFlow("")
    val catalog = query.debounce(200)
        .flatMapLatest { dao.search(it.trim()) }
        .stateIn(viewModelScope, whileSubscribed, emptyList())
    val drinkCount: StateFlow<Int> = dao.drinkCount().stateIn(viewModelScope, whileSubscribed, 0)

    // ---- Скан ----
    val scanUi = MutableStateFlow<ScanUi>(ScanUi.Idle)
    private var lastDismissAt = 0L

    // ---- Топи гравців ----
    val cloudAvailable: Boolean = c.leaderboard.available
    val lbPeriod = MutableStateFlow(Period.DAY)
    val lb = MutableStateFlow(LbUi())

    init {
        viewModelScope.launch { c.prefs.ensureNickname() }
    }

    fun setPeriod(p: Period) {
        period.value = p
    }

    fun setQuery(q: String) {
        query.value = q
    }

    fun refreshCatalog() = CatalogSyncWorker.runNow(getApplication())

    // ---- Скан ----
    fun onBarcode(code: String) {
        if (scanUi.value != ScanUi.Idle) return
        if (System.currentTimeMillis() - lastDismissAt < 2_000) return
        scanUi.value = ScanUi.Busy
        viewModelScope.launch {
            scanUi.value = when (val result = c.repo.processScan(code)) {
                is ScanResult.Success -> ScanUi.Done(result.drink)
                is ScanResult.Rejected -> ScanUi.Fail(result.reason)
            }
        }
    }

    fun dismissScan() {
        lastDismissAt = System.currentTimeMillis()
        scanUi.value = ScanUi.Idle
    }

    // ---- Топи гравців ----
    fun setLbPeriod(p: Period) {
        lbPeriod.value = p
        loadLeaderboard()
    }

    fun loadLeaderboard() {
        if (!cloudAvailable) return
        viewModelScope.launch {
            lb.value = LbUi(loading = true)
            lb.value = try {
                val entries = c.leaderboard.top(lbPeriod.value)
                LbUi(entries = entries, myUid = c.leaderboard.currentUid())
            } catch (e: Exception) {
                LbUi(error = "Не вдалося завантажити топ. Перевір інтернет")
            }
        }
    }

    // ---- Налаштування ----
    fun setTheme(mode: ThemeMode) = viewModelScope.launch { c.prefs.setThemeMode(mode) }
    fun setAccent(argb: Int) = viewModelScope.launch { c.prefs.setAccent(argb) }
    fun setNickname(name: String) = viewModelScope.launch {
        val clean = name.trim()
        if (clean.isNotEmpty()) c.prefs.setNickname(clean.take(20))
    }

    fun setEmoji(emoji: String) = viewModelScope.launch { c.prefs.setEmoji(emoji) }
    fun buy(activity: Activity) = c.billing.buy(activity)
}
