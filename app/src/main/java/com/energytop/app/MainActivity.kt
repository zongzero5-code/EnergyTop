package com.energytop.app

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Calendar

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = Color(0xFF0B0D12)
                ) {
                    EnergyTopFullScreen()
                }
            }
        }
    }
}

enum class CanRarity(
    val title: String,
    val borderColor: Color,
    val glowColor: Color,
    val xpBonus: Int
) {
    COMMON("Common", Color(0xFF8E9BAE), Color(0x338E9BAE), 10),
    RARE("Rare", Color(0xFF00B4D8), Color(0x5500B4D8), 25),
    EPIC("Epic", Color(0xFF9D4EDD), Color(0x669D4EDD), 50),
    LEGENDARY("Legendary", Color(0xFFFFB703), Color(0x77FFB703), 100),
    MYTHIC("Mythic", Color(0xFFFF0055), Color(0x88FF0055), 250),
    SECRET("SECRET", Color(0xFF00FF94), Color(0xAA00FF94), 500)
}

data class EnergyCatalogItem(
    val id: String = "",
    val name: String = "",
    val brand: String = "",
    val volumeLiters: Float = 0.5f,
    val caffeineMg: Int = 160,
    val defaultPrice: Double = 50.0,
    val imageUrl: String? = null,
    val rarity: String = "COMMON",
    val vibeTrackTitle: String = "Night Drive",
    val vibeArtist: String = "Energy Mix",
    val spotifySearchQuery: String = "Phonk Night Drive"
) {
    fun parsedRarity(): CanRarity = try {
        CanRarity.valueOf(rarity.uppercase())
    } catch (e: Exception) {
        CanRarity.COMMON
    }
}

data class Achievement(
    val icon: String,
    val title: String,
    val current: Int,
    val target: Int
) {
    val unlocked: Boolean get() = current >= target
}

object AppStrings {
    fun get(lang: String, key: String): String {
        val uk = mapOf(
            "search" to "Пошук серед банок...",
            "all" to "Усі",
            "weight" to "Вага",
            "limit" to "Ліміт кофеїну",
            "today" to "Сьогодні випито",
            "delete" to "Скинути прогрес",
            "privacy" to "Privacy Policy"
        )
        val en = mapOf(
            "search" to "Search cans...",
            "all" to "All",
            "weight" to "Weight",
            "limit" to "Caffeine Limit",
            "today" to "Today",
            "delete" to "Reset Data",
            "privacy" to "Privacy Policy"
        )
        val pl = mapOf(
            "search" to "Szukaj puszek...",
            "all" to "Wszystkie",
            "weight" to "Waga",
            "limit" to "Limit kofeiny",
            "today" to "Dzisiaj",
            "delete" to "Resetuj dane",
            "privacy" to "Polityka prywatności"
        )
        val de = mapOf(
            "search" to "Dosen suchen...",
            "all" to "Alle",
            "weight" to "Gewicht",
            "limit" to "Koffeinlimit",
            "today" to "Heute",
            "delete" to "Daten zurücksetzen",
            "privacy" to "Datenschutz"
        )
        val ru = mapOf(
            "search" to "Поиск среди банок...",
            "all" to "Все",
            "weight" to "Вес",
            "limit" to "Лимит кофеина",
            "today" to "Сегодня выпито",
            "delete" to "Сбросить прогресс",
            "privacy" to "Политика конфиденциальности"
        )
        val map = when (lang) {
            "EN" -> en
            "PL" -> pl
            "DE" -> de
            "RU" -> ru
            else -> uk
        }
        return map[key] ?: key
    }
}

suspend fun loadCansFromAssets(context: Context): List<EnergyCatalogItem> = withContext(Dispatchers.IO) {
    try {
        val json = context.assets.open("cans_database.json").bufferedReader().use { it.readText() }
        val type = object : TypeToken<List<EnergyCatalogItem>>() {}.type
        Gson().fromJson<List<EnergyCatalogItem>>(json, type)?.takeIf { it.isNotEmpty() } ?: defaultFallbackCans()
    } catch (e: Exception) {
        defaultFallbackCans()
    }
}

fun defaultFallbackCans() = listOf(
    EnergyCatalogItem(
        id = "monster_ultra_white",
        name = "Monster Energy Ultra White",
        brand = "Monster",
        volumeLiters = 0.5f,
        caffeineMg = 150,
        defaultPrice = 62.0,
        imageUrl = "https://images.openfoodfacts.org/images/products/506/033/750/0401/front_en.43.400.jpg",
        rarity = "EPIC",
        vibeTrackTitle = "Type in London",
        vibeArtist = "SadSvit / Post-Punk",
        spotifySearchQuery = "Type in London"
    ),
    EnergyCatalogItem(
        id = "red_bull_classic",
        name = "Red Bull Energy Drink",
        brand = "Red Bull",
        volumeLiters = 0.25f,
        caffeineMg = 80,
        defaultPrice = 54.0,
        imageUrl = "https://images.openfoodfacts.org/images/products/900/249/010/0070/front_en.189.400.jpg",
        rarity = "RARE",
        vibeTrackTitle = "Dynasty",
        vibeArtist = "MIIA",
        spotifySearchQuery = "MIIA Dynasty"
    )
)

fun openSpotifyTrack(context: Context, query: String) {
    val encoded = Uri.encode(query)
    try {
        context.startActivity(
            Intent(Intent.ACTION_VIEW, Uri.parse("spotify:search:$encoded")).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
        )
    } catch (e: Exception) {
        context.startActivity(
            Intent(Intent.ACTION_VIEW, Uri.parse("https://open.spotify.com/search/$encoded")).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
        )
    }
}

@Composable
fun EnergyTopFullScreen() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("energytop_pro_prefs", Context.MODE_PRIVATE) }

    var allCans by remember { mutableStateOf<List<EnergyCatalogItem>>(emptyList()) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedRarity by remember { mutableStateOf<CanRarity?>(null) }
    var selectedLang by remember { mutableStateOf(prefs.getString("lang", "UK") ?: "UK") }
    var userWeight by remember { mutableFloatStateOf(prefs.getFloat("weight", 70f)) }
    var totalCans by remember { mutableIntStateOf(prefs.getInt("totalCans", 0)) }
    var todayCaffeine by remember { mutableIntStateOf(prefs.getInt("todayCaffeine", 0)) }
    var nightCans by remember { mutableIntStateOf(prefs.getInt("nightCans", 0)) }
    var unlockedIds by remember {
        mutableStateOf(prefs.getStringSet("unlockedIds", emptySet()) ?: emptySet())
    }
    var showSettings by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        allCans = loadCansFromAssets(context)
    }

    val dailyRank = when {
        totalCans >= 15 -> 1
        totalCans >= 7 -> 2
        totalCans >= 3 -> 3
        else -> 12
    }
    val hasFreePro = dailyRank in 1..3

    val achievements = remember(totalCans, nightCans, unlockedIds.size, allCans) {
        listOf(
            Achievement("⚡", "Перший заряд", totalCans, 1),
            Achievement("🦉", "Нічний кодер", nightCans, 3),
            Achievement("🃏", "Колекціонер", unlockedIds.size, 10),
            Achievement(
                "💎",
                "Міфічний улов",
                allCans.count { it.id in unlockedIds && (it.parsedRarity() == CanRarity.MYTHIC || it.parsedRarity() == CanRarity.SECRET) },
                1
            )
        )
    }

    val filteredCans = remember(allCans, searchQuery, selectedRarity) {
        allCans.filter { item ->
            val qMatch = searchQuery.isBlank() ||
                item.name.contains(searchQuery, ignoreCase = true) ||
                item.brand.contains(searchQuery, ignoreCase = true)
            val rMatch = selectedRarity == null || item.parsedRarity() == selectedRarity
            qMatch && rMatch
        }.take(150)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(if (hasFreePro) Color(0xFFFFB703).copy(alpha = 0.16f) else Color(0xFF161922))
                .border(1.dp, if (hasFreePro) Color(0xFFFFB703) else Color(0xFF262A36), RoundedCornerShape(16.dp))
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (hasFreePro) "👑 ТОП-$dailyRank ДНЯ • FREE PRO ACTIVE" else "🏆 Місце #$dailyRank (Випий 3 банки для ТОП-3 PRO)",
                    color = if (hasFreePro) Color(0xFFFFD166) else Color.White,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 13.sp
                )
                val maxLimit = (userWeight * 5.7f).toInt()
                Text(
                    text = "${AppStrings.get(selectedLang, "today")}: $todayCaffeine / $maxLimit мг • Банок: $totalCans",
                    color = Color.LightGray,
                    fontSize = 11.sp
                )
            }
            FilledTonalButton(onClick = { showSettings = !showSettings }) {
                Text("⚙️ $selectedLang")
            }
        }

        if (showSettings) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF161922))
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("UK", "EN", "PL", "DE", "RU").forEach { lang ->
                            FilterChip(
                                selected = selectedLang == lang,
                                onClick = {
                                    selectedLang = lang
                                    prefs.edit().putString("lang", lang).apply()
                                },
                                label = { Text(lang) }
                            )
                        }
                    }
                    Text(
                        text = "${AppStrings.get(selectedLang, "weight")}: ${userWeight.toInt()} кг • ${AppStrings.get(selectedLang, "limit")}: ${(userWeight * 5.7f).toInt()} мг",
                        color = Color.White,
                        fontSize = 12.sp
                    )
                    Slider(
                        value = userWeight,
                        onValueChange = {
                            userWeight = it
                            prefs.edit().putFloat("weight", it).apply()
                        },
                        valueRange = 40f..140f
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = {
                            context.startActivity(
                                Intent(Intent.ACTION_VIEW, Uri.parse("https://energytop.app/privacy")).apply {
                                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                                }
                            )
                        }) {
                            Text(AppStrings.get(selectedLang, "privacy"), fontSize = 11.sp)
                        }
                        Button(
                            onClick = {
                                totalCans = 0
                                todayCaffeine = 0
                                nightCans = 0
                                unlockedIds = emptySet()
                                prefs.edit().clear().apply()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD90429))
                        ) {
                            Text(AppStrings.get(selectedLang, "delete"), fontSize = 11.sp)
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(achievements) { ach ->
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (ach.unlocked) Color(0xFF00FF94).copy(alpha = 0.14f) else Color(0xFF161922))
                        .border(1.dp, if (ach.unlocked) Color(0xFF00FF94) else Color(0xFF262A36), RoundedCornerShape(12.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "${ach.icon} ${ach.title} (${ach.current}/${ach.target})",
                        color = if (ach.unlocked) Color(0xFF00FF94) else Color.Gray,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text(AppStrings.get(selectedLang, "search"), fontSize = 13.sp) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp)
        )

        Spacer(modifier = Modifier.height(6.dp))

        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            item {
                FilterChip(
                    selected = selectedRarity == null,
                    onClick = { selectedRarity = null },
                    label = { Text("${AppStrings.get(selectedLang, "all")} (${allCans.size})") }
                )
            }
            items(CanRarity.entries) { rarity ->
                FilterChip(
                    selected = selectedRarity == rarity,
                    onClick = { selectedRarity = if (selectedRarity == rarity) null else rarity },
                    label = { Text(rarity.title) }
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(filteredCans, key = { it.id }) { can ->
                val isCollected = can.id in unlockedIds
                CanHoloCard(
                    item = can,
                    isCollected = isCollected,
                    onDrink = {
                        totalCans += 1
                        todayCaffeine += can.caffeineMg
                        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
                        if (hour in 0..5) nightCans += 1
                        val updatedSet = unlockedIds + can.id
                        unlockedIds = updatedSet
                        prefs.edit()
                            .putInt("totalCans", totalCans)
                            .putInt("todayCaffeine", todayCaffeine)
                            .putInt("nightCans", nightCans)
                            .putStringSet("unlockedIds", updatedSet)
                            .apply()
                    }
                )
            }
        }
    }
}

@Composable
fun CanHoloCard(
    item: EnergyCatalogItem,
    isCollected: Boolean,
    onDrink: () -> Unit
) {
    val context = LocalContext.current
    val rarity = item.parsedRarity()
    val infiniteTransition = rememberInfiniteTransition(label = "cardAnim")
    val shineX by infiniteTransition.animateFloat(
        initialValue = -250f,
        targetValue = 550f,
        animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Restart),
        label = "shine"
    )
    val floatY by infiniteTransition.animateFloat(
        initialValue = -3f,
        targetValue = 3f,
        animationSpec = infiniteRepeatable(tween(1600, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "float"
    )

    val holoBrush = Brush.linearGradient(
        colors = listOf(
            Color.Transparent,
            rarity.borderColor.copy(alpha = 0.25f),
            Color.White.copy(alpha = 0.30f),
            rarity.borderColor.copy(alpha = 0.25f),
            Color.Transparent
        ),
        start = Offset(shineX, 0f),
        end = Offset(shineX + 200f, 340f)
    )

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = if (rarity.ordinal >= CanRarity.EPIC.ordinal) 12.dp else 4.dp,
                shape = RoundedCornerShape(20.dp),
                ambientColor = rarity.glowColor,
                spotColor = rarity.glowColor
            )
            .border(
                width = if (isCollected) 2.dp else 1.2.dp,
                color = if (isCollected) Color(0xFF00FF94) else rarity.borderColor,
                shape = RoundedCornerShape(20.dp)
            )
            .clickable { onDrink() },
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF14161E))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    if (rarity.ordinal >= CanRarity.RARE.ordinal) holoBrush
                    else Brush.verticalGradient(listOf(Color(0xFF181B24), Color(0xFF12141B)))
                )
                .padding(10.dp)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (isCollected) "✓ ${rarity.title.uppercase()}" else rarity.title.uppercase(),
                        color = if (isCollected) Color(0xFF00FF94) else rarity.borderColor,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "+${rarity.xpBonus} XP",
                        color = Color.Gray,
                        fontSize = 10.sp
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Box(
                    modifier = Modifier
                        .size(100.dp, 130.dp)
                        .graphicsLayer { translationY = floatY },
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(84.dp)
                            .clip(CircleShape)
                            .background(Brush.radialGradient(listOf(rarity.glowColor, Color.Transparent)))
                    )
                    AsyncImage(
                        model = item.imageUrl,
                        contentDescription = item.name,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = item.name,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = "${(item.volumeLiters * 1000).toInt()} мл • ${item.caffeineMg} мг",
                    color = Color.LightGray,
                    fontSize = 10.sp
                )

                Spacer(modifier = Modifier.height(6.dp))

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { openSpotifyTrack(context, item.spotifySearchQuery) },
                    color = Color(0xFF1DB954).copy(alpha = 0.18f)
                ) {
                    Text(
                        text = "🎧 ${item.vibeTrackTitle}",
                        color = Color(0xFF1ED760),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                    )
                }
            }
        }
    }
}