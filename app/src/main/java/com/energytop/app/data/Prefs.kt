package com.energytop.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.energytop.app.ui.theme.DefaultAccent
import com.energytop.app.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlin.random.Random

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "energy_prefs")

data class Settings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val accent: Int = DefaultAccent,
    val premium: Boolean = false,
    val nickname: String = "",
    val emoji: String = ""
)

class Prefs(private val ctx: Context) {

    private object K {
        val THEME = stringPreferencesKey("theme")
        val ACCENT = intPreferencesKey("accent")
        val PREMIUM = booleanPreferencesKey("premium")
        val NICK = stringPreferencesKey("nick")
        val EMOJI = stringPreferencesKey("emoji")
        val SYNC_PAGE = intPreferencesKey("sync_page")
    }

    val settings: Flow<Settings> = ctx.dataStore.data.map { p ->
        Settings(
            themeMode = runCatching { ThemeMode.valueOf(p[K.THEME] ?: "") }
                .getOrDefault(ThemeMode.SYSTEM),
            accent = p[K.ACCENT] ?: DefaultAccent,
            premium = p[K.PREMIUM] ?: false,
            nickname = p[K.NICK] ?: "",
            emoji = p[K.EMOJI] ?: ""
        )
    }

    suspend fun current(): Settings = settings.first()

    suspend fun setThemeMode(mode: ThemeMode) = ctx.dataStore.edit { it[K.THEME] = mode.name }
    suspend fun setAccent(argb: Int) = ctx.dataStore.edit { it[K.ACCENT] = argb }
    suspend fun setPremium(value: Boolean) = ctx.dataStore.edit { it[K.PREMIUM] = value }
    suspend fun setNickname(value: String) = ctx.dataStore.edit { it[K.NICK] = value }
    suspend fun setEmoji(value: String) = ctx.dataStore.edit { it[K.EMOJI] = value }

    suspend fun syncPage(): Int = ctx.dataStore.data.first()[K.SYNC_PAGE] ?: 1
    suspend fun setSyncPage(page: Int) = ctx.dataStore.edit { it[K.SYNC_PAGE] = page }

    suspend fun ensureNickname() {
        if (ctx.dataStore.data.first()[K.NICK].isNullOrBlank()) {
            setNickname("Гравець" + Random.nextInt(1000, 9999))
        }
    }
}
