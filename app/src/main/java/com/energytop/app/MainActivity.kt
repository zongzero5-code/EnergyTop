package com.energytop.app

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Calendar
import kotlin.math.abs

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = Color(0xFF090B10)
                ) {
                    EnergyTopV2App()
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

enum class DrinkCategory(val label: String) {
    ALL("Усі напої"),
    ENERGY("⚡ Енергетики"),
    SODA("🥤 Газовані (Кола/Фанта)")
}

data class VibeTrack(
    val title: String,
    val artist: String,
    val query: String
)

data class EnergyCatalogItem(
    val id: String = "",
    val name: String = "",
    val brand: String = "",
    val volumeLiters: Float = 0.5f,
    val caffeineMg: Int = 160,
    val defaultPrice: Double = 48.0,
    val imageUrl: String? = null,
    val rarity: String = "COMMON",
    val category: String = "ENERGY",
    val vibeTrackTitle: String = "",
    val vibeArtist: String = "",
    val spotifySearchQuery: String = ""
) {
    fun parsedRarity(): CanRarity = try {
        CanRarity.valueOf(rarity.uppercase())
    } catch (e: Exception) {
        CanRarity.COMMON
    }

    fun isSoda(): Boolean {
        val low = "$name $brand $category".lowercase()
        return category.uppercase() == "SODA" ||
            listOf("cola", "кола", "pepsi", "пепсі", "fanta", "фанта", "sprite", "спрайт", "schweppes", "dr pepper").any { low.contains(it) }
    }

    // Унікальний трек для кожної банки залежно від її рідкості та хешу ID
    fun resolvedTrack(): VibeTrack {
        if (vibeTrackTitle.isNotBlank() && vibeTrackTitle != "Night Drive") {
            return VibeTrack(vibeTrackTitle, vibeArtist.ifBlank { "Energy Vibe" }, spotifySearchQuery.ifBlank { "$vibeTrackTitle $vibeArtist" })
        }
        val pool = when (parsedRarity()) {
            CanRarity.COMMON -> listOf(
                VibeTrack("After Dark", "Mr.Kitty", "Mr Kitty After Dark"),
                VibeTrack("Sweater Weather", "The Neighbourhood", "Sweater Weather The Neighbourhood"),
                VibeTrack("Do I Wanna Know?", "Arctic Monkeys", "Arctic Monkeys Do I Wanna Know"),
                VibeTrack("Starboy", "The Weeknd", "The Weeknd Starboy"),
                VibeTrack("Blinding Lights", "The Weeknd", "The Weeknd Blinding Lights"),
                VibeTrack("505", "Arctic Monkeys", "Arctic Monkeys 505")
            )
            CanRarity.RARE -> listOf(
                VibeTrack("METAMORPHOSIS", "INTERWORLD", "INTERWORLD METAMORPHOSIS"),
                VibeTrack("RAPTURE", "INTERWORLD", "INTERWORLD RAPTURE"),
                VibeTrack("Midnight City", "M83", "M83 Midnight City"),
                VibeTrack("Resonance", "HOME", "HOME Resonance"),
                VibeTrack("GHOST!", "phonk.me", "phonk.me GHOST!"),
                VibeTrack("Murder In My Mind", "Kordhell", "Kordhell Murder In My Mind")
            )
            CanRarity.EPIC -> listOf(
                VibeTrack("Касета", "SadSvit", "SadSvit Касета"),
                VibeTrack("Силуети", "SadSvit & Структура Щастя", "SadSvit Силуети"),
                VibeTrack("Небо", "SadSvit", "SadSvit Небо"),
                VibeTrack("Close Eyes", "DVRST", "DVRST Close Eyes"),
                VibeTrack("RAVE", "Dxrk ダーク", "Dxrk RAVE"),
                VibeTrack("Memory Reboot", "VØJ & Narvent", "VOJ Narvent Memory Reboot")
            )
            CanRarity.LEGENDARY -> listOf(
                VibeTrack("SHADOW", "ONIMXRU & SMITHMANE", "ONIMXRU SHADOW"),
                VibeTrack("Override", "KSLV Noh", "KSLV Noh Override"),
                VibeTrack("Disaster", "KSLV Noh", "KSLV Noh Disaster"),
                VibeTrack("Vendetta!", "MUPP & Sadfriendd", "MUPP Vendetta"),
                VibeTrack("NEON BLADE", "MoonDeity", "MoonDeity NEON BLADE"),
                VibeTrack("WAKE UP!", "MoonDeity", "MoonDeity WAKE UP!")
            )
            CanRarity.MYTHIC -> listOf(
                VibeTrack("Той день (Dark Phonk)", "Ukrainian Phonk", "Ukrainian Phonk"),
                VibeTrack("Світло", "Джозерс", "Джозерс Світло"),
                VibeTrack("KRUSH FUNK", "SXMPRA", "SXMPRA KRUSH FUNK"),
                VibeTrack("COWBELL WARRIOR!", "SXMPRA", "SXMPRA COWBELL WARRIOR"),
                VibeTrack("DARKNESS", "GRAVECHILL", "GRAVECHILL DARKNESS")
            )
            CanRarity.SECRET -> listOf(
                VibeTrack("Секретний трек: Зона 51", "STALKER Ambient", "STALKER Clear Sky Radio"),
                VibeTrack("Dirge for the Planet", "Firelake (S.T.A.L.K.E.R.)", "Firelake Dirge for the Planet"),
                VibeTrack("Героям (Secret Edition)", "ТНМК / Фонк", "Ukrainian Underground Phonk"),
                VibeTrack("Lost Signal 04:20", "Nightcore / Breakcore", "Sewerslvt Pretty Cvnt"),
                VibeTrack("Cyberpunk: Edgerunners", "I Really Want to Stay at Your House", "I Really Want to Stay at Your House")
            )
        }
        val idx = abs((id + name).hashCode()) % pool.size
        return pool[idx]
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

// Кураторський ТОП напоїв (Non Stop, Monster, Red Bull, Coca-Cola, Pepsi, Fanta, Sprite)
fun getFeaturedDrinks(): List<EnergyCatalogItem> = listOf(
    EnergyCatalogItem(
        id = "nonstop_stalker_secret",
        name = "Non Stop S.T.A.L.K.E.R. Limited",
        brand = "Non Stop",
        volumeLiters = 0.5f,
        caffeineMg = 160,
        defaultPrice = 49.0,
        imageUrl = "https://images.openfoodfacts.org/images/products/482/009/789/3650/front_uk.3.400.jpg",
        rarity = "SECRET",
        category = "ENERGY",
        vibeTrackTitle = "Dirge for the Planet",
        vibeArtist = "Firelake (S.T.A.L.K.E.R.)",
        spotifySearchQuery = "Firelake Dirge for the Planet"
    ),
    EnergyCatalogItem(
        id = "nonstop_original_500",
        name = "Non Stop Original 0.5л",
        brand = "Non Stop",
        volumeLiters = 0.5f,
        caffeineMg = 160,
        defaultPrice = 43.0,
        imageUrl = "https://images.openfoodfacts.org/images/products/482/009/789/0413/front_uk.4.400.jpg",
        rarity = "RARE",
        category = "ENERGY",
        vibeTrackTitle = "Касета",
        vibeArtist = "SadSvit",
        spotifySearchQuery = "SadSvit Касета"
    ),
    EnergyCatalogItem(
        id = "nonstop_jungle_500",
        name = "Non Stop Jungle 0.5л",
        brand = "Non Stop",
        volumeLiters = 0.5f,
        caffeineMg = 160,
        defaultPrice = 43.0,
        imageUrl = "https://images.openfoodfacts.org/images/products/482/009/789/1137/front_uk.3.400.jpg",
        rarity = "EPIC",
        category = "ENERGY",
        vibeTrackTitle = "Close Eyes",
        vibeArtist = "DVRST",
        spotifySearchQuery = "DVRST Close Eyes"
    ),
    EnergyCatalogItem(
        id = "monster_ultra_white_500",
        name = "Monster Energy Ultra White",
        brand = "Monster",
        volumeLiters = 0.5f,
        caffeineMg = 150,
        defaultPrice = 62.0,
        imageUrl = "https://images.openfoodfacts.org/images/products/506/033/750/0401/front_en.43.400.jpg",
        rarity = "LEGENDARY",
        category = "ENERGY",
        vibeTrackTitle = "Memory Reboot",
        vibeArtist = "VØJ & Narvent",
        spotifySearchQuery = "VOJ Narvent Memory Reboot"
    ),
    EnergyCatalogItem(
        id = "monster_mango_loco_500",
        name = "Monster Juiced Mango Loco",
        brand = "Monster",
        volumeLiters = 0.5f,
        caffeineMg = 160,
        defaultPrice = 62.0,
        imageUrl = "https://images.openfoodfacts.org/images/products/506/051/788/3621/front_en.52.400.jpg",
        rarity = "MYTHIC",
        category = "ENERGY",
        vibeTrackTitle = "NEON BLADE",
        vibeArtist = "MoonDeity",
        spotifySearchQuery = "MoonDeity NEON BLADE"
    ),
    EnergyCatalogItem(
        id = "red_bull_250",
        name = "Red Bull Energy Drink 0.25л",
        brand = "Red Bull",
        volumeLiters = 0.25f,
        caffeineMg = 80,
        defaultPrice = 54.0,
        imageUrl = "https://images.openfoodfacts.org/images/products/900/249/010/0070/front_en.189.400.jpg",
        rarity = "RARE",
        category = "ENERGY",
        vibeTrackTitle = "Midnight City",
        vibeArtist = "M83",
        spotifySearchQuery = "M83 Midnight City"
    ),
    EnergyCatalogItem(
        id = "burn_original_500",
        name = "Burn Original 0.5л",
        brand = "Burn",
        volumeLiters = 0.5f,
        caffeineMg = 160,
        defaultPrice = 52.0,
        imageUrl = "https://images.openfoodfacts.org/images/products/544/900/013/3328/front_en.45.400.jpg",
        rarity = "EPIC",
        category = "ENERGY",
        vibeTrackTitle = "Murder In My Mind",
        vibeArtist = "Kordhell",
        spotifySearchQuery = "Kordhell Murder In My Mind"
    ),
    EnergyCatalogItem(
        id = "pit_bull_500",
        name = "Pit Bull Energy 0.5л",
        brand = "Pit Bull",
        volumeLiters = 0.5f,
        caffeineMg = 160,
        defaultPrice = 36.0,
        imageUrl = "https://images.openfoodfacts.org/images/products/482/009/789/0499/front_uk.3.400.jpg",
        rarity = "COMMON",
        category = "ENERGY",
        vibeTrackTitle = "METAMORPHOSIS",
        vibeArtist = "INTERWORLD",
        spotifySearchQuery = "INTERWORLD METAMORPHOSIS"
    ),
    EnergyCatalogItem(
        id = "coca_cola_classic_330",
        name = "Coca-Cola Classic 0.33л",
        brand = "Coca-Cola",
        volumeLiters = 0.33f,
        caffeineMg = 32,
        defaultPrice = 28.0,
        imageUrl = "https://images.openfoodfacts.org/images/products/544/900/000/0996/front_en.285.400.jpg",
        rarity = "COMMON",
        category = "SODA",
        vibeTrackTitle = "Starboy",
        vibeArtist = "The Weeknd",
        spotifySearchQuery = "The Weeknd Starboy"
    ),
    EnergyCatalogItem(
        id = "coca_cola_zero_500",
        name = "Coca-Cola Zero Sugar 0.5л",
        brand = "Coca-Cola",
        volumeLiters = 0.5f,
        caffeineMg = 48,
        defaultPrice = 34.0,
        imageUrl = "https://images.openfoodfacts.org/images/products/544/900/013/1805/front_en.189.400.jpg",
        rarity = "RARE",
        category = "SODA",
        vibeTrackTitle = "After Dark",
        vibeArtist = "Mr.Kitty",
        spotifySearchQuery = "Mr Kitty After Dark"
    ),
    EnergyCatalogItem(
        id = "pepsi_cola_330",
        name = "Pepsi Cola 0.33л",
        brand = "Pepsi",
        volumeLiters = 0.33f,
        caffeineMg = 36,
        defaultPrice = 27.0,
        imageUrl = "https://images.openfoodfacts.org/images/products/406/080/010/5240/front_en.65.400.jpg",
        rarity = "COMMON",
        category = "SODA",
        vibeTrackTitle = "Blinding Lights",
        vibeArtist = "The Weeknd",
        spotifySearchQuery = "The Weeknd Blinding Lights"
    ),
    EnergyCatalogItem(
        id = "fanta_orange_330",
        name = "Fanta Orange 0.33л",
        brand = "Fanta",
        volumeLiters = 0.33f,
        caffeineMg = 0,
        defaultPrice = 28.0,
        imageUrl = "https://images.openfoodfacts.org/images/products/544/900/001/1527/front_en.143.400.jpg",
        rarity = "COMMON",
        category = "SODA",
        vibeTrackTitle = "Sweater Weather",
        vibeArtist = "The Neighbourhood",
        spotifySearchQuery = "Sweater Weather"
    ),
    EnergyCatalogItem(
        id = "sprite_330",
        name = "Sprite Lemon-Lime 0.33л",
        brand = "Sprite",
        volumeLiters = 0.33f,
        caffeineMg = 0,
        defaultPrice = 28.0,
        imageUrl = "https://images.openfoodfacts.org/images/products/544/900/001/4535/front_en.112.400.jpg",
        rarity = "COMMON",
        category = "SODA",
        vibeTrackTitle = "Resonance",
        vibeArtist = "HOME",
        spotifySearchQuery = "HOME Resonance"
    )
)

suspend fun loadDeduplicatedCans(context: Context): List<EnergyCatalogItem> = withContext(Dispatchers.IO) {
    val featured = getFeaturedDrinks()
    val rawList: List<EnergyCatalogItem> = try {
        val json = context.assets.open("cans_database.json").bufferedReader().use { it.readText() }
        val type = object : TypeToken<List<EnergyCatalogItem>>() {}.type
        Gson().fromJson<List<EnergyCatalogItem>>(json, type) ?: emptyList()
    } catch (e: Exception) {
        emptyList()
    }

    // Жорстка дедуплікація по нормалізованій назві та URL фото, щоб не було однакових повторок
    val seenNames = HashSet<String>()
    val seenImages = HashSet<String>()
    val result = mutableListOf<EnergyCatalogItem>()

    for (item in featured + rawList) {
        val cleanName = item.name.trim()
        if (cleanName.length < 3) continue
        val normKey = cleanName.lowercase().replace(Regex("[^a-zа-яіїє0-9]"), "")
        if (normKey.isBlank() || normKey in seenNames) continue

        val img = item.imageUrl?.trim().orEmpty()
        if (img.isBlank() || !img.startsWith("http")) continue
        if (img in seenImages) continue

        seenNames.add(normKey)
        seenImages.add(img)
        result.add(item)
    }
    result
}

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
fun EnergyTopV2App() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("energytop_v2_prefs", Context.MODE_PRIVATE) }

    var allCans by remember { mutableStateOf<List<EnergyCatalogItem>>(emptyList()) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(DrinkCategory.ALL) }
    var selectedRarity by remember { mutableStateOf<CanRarity?>(null) }

    var userWeight by remember { mutableFloatStateOf(prefs.getFloat("weight", 70f)) }
    var totalCans by remember { mutableIntStateOf(prefs.getInt("totalCans", 0)) }
    var totalSpent by remember { mutableFloatStateOf(prefs.getFloat("totalSpent", 0f)) }
    var todayCaffeine by remember { mutableIntStateOf(prefs.getInt("todayCaffeine", 0)) }
    var nightCans by remember { mutableIntStateOf(prefs.getInt("nightCans", 0)) }
    var unlockedIds by remember {
        mutableStateOf(prefs.getStringSet("unlockedIds", emptySet()) ?: emptySet())
    }

    var showTutorial by remember { mutableStateOf(!prefs.getBoolean("tutorialDone", false)) }
    var tutorialStep by remember { mutableIntStateOf(0) }
    var showSettings by remember { mutableStateOf(false) }
    var selectedCanForModal by remember { mutableStateOf<EnergyCatalogItem?>(null) }
    var toastMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        allCans = loadDeduplicatedCans(context)
    }

    fun drinkCan(can: EnergyCatalogItem) {
        totalCans += 1
        todayCaffeine += can.caffeineMg
        totalSpent += can.defaultPrice.toFloat()
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        if (hour in 0..5) nightCans += 1
        val updatedSet = unlockedIds + can.id
        unlockedIds = updatedSet
        prefs.edit()
            .putInt("totalCans", totalCans)
            .putInt("todayCaffeine", todayCaffeine)
            .putFloat("totalSpent", totalSpent)
            .putInt("nightCans", nightCans)
            .putStringSet("unlockedIds", updatedSet)
            .apply()
        toastMessage = "✅ +1 ${can.name} (+${can.caffeineMg} мг)"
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
            Achievement("⚡", "Перший ковток", totalCans, 1),
            Achievement("🦉", "Нічний режим", nightCans, 3),
            Achievement("🃏", "Колекціонер", unlockedIds.size, 10),
            Achievement(
                "💎",
                "Секретний улов",
                allCans.count { it.id in unlockedIds && (it.parsedRarity() == CanRarity.MYTHIC || it.parsedRarity() == CanRarity.SECRET) },
                1
            )
        )
    }

    val filteredCans = remember(allCans, searchQuery, selectedCategory, selectedRarity) {
        allCans.filter { item ->
            val catMatch = when (selectedCategory) {
                DrinkCategory.ALL -> true
                DrinkCategory.ENERGY -> !item.isSoda()
                DrinkCategory.SODA -> item.isSoda()
            }
            val qMatch = searchQuery.isBlank() ||
                item.name.contains(searchQuery, ignoreCase = true) ||
                item.brand.contains(searchQuery, ignoreCase = true)
            val rMatch = selectedRarity == null || item.parsedRarity() == selectedRarity
            catMatch && qMatch && rMatch
        }.take(200)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            // Верхня панель статистики + кнопки Туторіалу та Налаштувань
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (hasFreePro) Color(0xFFFFB703).copy(alpha = 0.16f) else Color(0xFF141720))
                    .border(1.dp, if (hasFreePro) Color(0xFFFFB703) else Color(0xFF252A38), RoundedCornerShape(16.dp))
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (hasFreePro) "👑 ТОП-$dailyRank ДНЯ • PRO АКТИВНИЙ" else "⚡ EnergyTop • Випито: $totalCans шт.",
                        color = if (hasFreePro) Color(0xFFFFD166) else Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.sp
                    )
                    val maxLimit = (userWeight * 5.7f).toInt()
                    Text(
                        text = "Кофеїн: $todayCaffeine/$maxLimit мг • Витрачено: ${totalSpent.toInt()} ₴",
                        color = Color(0xFF9BA3B8),
                        fontSize = 11.sp
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilledTonalIconButton(
                        onClick = {
                            tutorialStep = 0
                            showTutorial = true
                        },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Text("?", fontWeight = FontWeight.Bold)
                    }
                    FilledTonalIconButton(
                        onClick = { showSettings = !showSettings },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Text("⚙️")
                    }
                }
            }

            // Баннер-підказка після натискання "+ ВИПИТИ"
            AnimatedVisibility(visible = toastMessage != null) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp)
                        .clickable { toastMessage = null },
                    color = Color(0xFF00FF94).copy(alpha = 0.18f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = toastMessage.orEmpty(),
                        color = Color(0xFF00FF94),
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }

            // Меню налаштувань
            if (showSettings) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF141720))
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Твоя вага: ${userWeight.toInt()} кг • Безпечний ліміт: ${(userWeight * 5.7f).toInt()} мг/день",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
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
                            Button(
                                onClick = {
                                    totalCans = 0
                                    todayCaffeine = 0
                                    totalSpent = 0f
                                    nightCans = 0
                                    unlockedIds = emptySet()
                                    prefs.edit().clear().putBoolean("tutorialDone", true).apply()
                                    toastMessage = "Прогрес скинуто"
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD90429))
                            ) {
                                Text("Скинути прогрес", fontSize = 12.sp)
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Досягнення
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(achievements) { ach ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (ach.unlocked) Color(0xFF00FF94).copy(alpha = 0.14f) else Color(0xFF141720))
                            .border(1.dp, if (ach.unlocked) Color(0xFF00FF94) else Color(0xFF252A38), RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 5.dp)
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

            // Пошук (Non Stop, Monster, Cola, Pepsi...)
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Пошук: Non Stop, Monster, Cola, Pepsi...", fontSize = 13.sp) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            )

            Spacer(modifier = Modifier.height(6.dp))

            // Вкладки категорій (Усі / Енергетики / Газовані)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                DrinkCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat.label, fontSize = 11.sp) }
                    )
                }
            }

            // Фільтр рідкості
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                item {
                    FilterChip(
                        selected = selectedRarity == null,
                        onClick = { selectedRarity = null },
                        label = { Text("Усі рідкості (${allCans.size})", fontSize = 11.sp) }
                    )
                }
                items(CanRarity.entries) { rarity ->
                    FilterChip(
                        selected = selectedRarity == rarity,
                        onClick = { selectedRarity = if (selectedRarity == rarity) null else rarity },
                        label = { Text(rarity.title, fontSize = 11.sp) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Сітка колекційних карток із кнопкою "+ ВИПИТИ" та унікальним треком
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(filteredCans, key = { it.id }) { can ->
                    val isCollected = can.id in unlockedIds
                    CanHoloCardV2(
                        item = can,
                        isCollected = isCollected,
                        onOpenDetails = { selectedCanForModal = can },
                        onDrinkClick = { drinkCan(can) }
                    )
                }
            }
        }

        // Модалка з детальною інформацією про банку
        selectedCanForModal?.let { can ->
            val rarity = can.parsedRarity()
            val track = can.resolvedTrack()
            Dialog(onDismissRequest = { selectedCanForModal = null }) {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF141720)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(2.dp, rarity.borderColor, RoundedCornerShape(24.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "★ ${rarity.title.uppercase()} • +${rarity.xpBonus} XP",
                            color = rarity.borderColor,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 12.sp
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        AsyncImage(
                            model = can.imageUrl,
                            contentDescription = can.name,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(140.dp, 180.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = can.name,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Бренд: ${can.brand} • ${(can.volumeLiters * 1000).toInt()} мл • Кофеїн: ${can.caffeineMg} мг • ~${can.defaultPrice.toInt()} ₴",
                            color = Color.LightGray,
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Button(
                            onClick = {
                                drinkCan(can)
                                selectedCanForModal = null
                            },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00FF94))
                        ) {
                            Text("⚡ ЗАРАХУВАТИ БАНКУ (+1)", color = Color.Black, fontWeight = FontWeight.ExtraBold)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = { openSpotifyTrack(context, track.query) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("🎧 ${track.title} — ${track.artist}", color = Color(0xFF1ED760), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }

        // Інтерактивний туторіал при першому вході (або по кнопці "?")
        if (showTutorial) {
            val steps = listOf(
                Triple(
                    "👋 Вітаємо в EnergyTop!",
                    "Тут ти ведеш облік випитих енергетиків (Non Stop, Monster, Red Bull) та газованих напоїв (Coca-Cola, Pepsi, Fanta) і відкриваєш колекційні картки.",
                    "Далі →"
                ),
                Triple(
                    "⚡ Як додати випиту банку?",
                    "Знайди свій напій через пошук або фільтри та натисни зелену кнопку «+ ВИПИТИ» прямо на картці. Твій ліміт кофеїну та витрати оновляться автоматично!",
                    "Далі →"
                ),
                Triple(
                    "🎧 Унікальний вайб кожної банки",
                    "У кожної банки свій трек у Spotify: чим рідкісніша банка (Epic, Mythic, SECRET), тим атмосферніша та крутіша музика до неї прив'язана. Погнали!",
                    "Почати! 🚀"
                )
            )
            val currentStep = steps[tutorialStep.coerceIn(0, steps.lastIndex)]
            Dialog(onDismissRequest = {}) {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF161924)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.5.dp, Color(0xFF00FF94), RoundedCornerShape(24.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Крок ${tutorialStep + 1} з ${steps.size}",
                            color = Color(0xFF00FF94),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = currentStep.first,
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 18.sp,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = currentStep.second,
                            color = Color.LightGray,
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center,
                            lineHeight = 18.sp
                        )
                        Spacer(modifier = Modifier.height(18.dp))
                        Button(
                            onClick = {
                                if (tutorialStep < steps.lastIndex) {
                                    tutorialStep += 1
                                } else {
                                    prefs.edit().putBoolean("tutorialDone", true).apply()
                                    showTutorial = false
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00FF94))
                        ) {
                            Text(currentStep.third, color = Color.Black, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CanHoloCardV2(
    item: EnergyCatalogItem,
    isCollected: Boolean,
    onOpenDetails: () -> Unit,
    onDrinkClick: () -> Unit
) {
    val context = LocalContext.current
    val rarity = item.parsedRarity()
    val track = remember(item.id) { item.resolvedTrack() }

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
            rarity.borderColor.copy(alpha = 0.24f),
            Color.White.copy(alpha = 0.28f),
            rarity.borderColor.copy(alpha = 0.24f),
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
            .clickable { onOpenDetails() },
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF141720))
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
                        text = "${item.defaultPrice.toInt()} ₴",
                        color = Color(0xFFFFD166),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                Box(
                    modifier = Modifier
                        .size(94.dp, 120.dp)
                        .graphicsLayer { translationY = floatY },
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(80.dp)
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

                Spacer(modifier = Modifier.height(4.dp))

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

                // Чітка кнопка "+ ВИПИТИ"
                Button(
                    onClick = onDrinkClick,
                    contentPadding = PaddingValues(vertical = 0.dp, horizontal = 8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(30.dp),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00FF94))
                ) {
                    Text(
                        text = "+ ВИПИТИ",
                        color = Color.Black,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 11.sp
                    )
                }

                Spacer(modifier = Modifier.height(5.dp))

                // Унікальний трек для цієї банки
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { openSpotifyTrack(context, track.query) },
                    color = Color(0xFF1DB954).copy(alpha = 0.18f)
                ) {
                    Text(
                        text = "🎧 ${track.title}",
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
