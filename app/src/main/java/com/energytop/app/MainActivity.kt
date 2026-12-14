package com.energytop.app

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.util.Base64
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.android.billingclient.api.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            EnergyTopPermissionsApp(activity = this)
        }
    }
}

private enum class AppScreenTab {
    HOME,
    PREMIUM,
    AUTH,
    SETTINGS
}

private data class DrinkRecord(
    val id: Long,
    val name: String,
    val source: String
)

private data class SongItem(
    val id: String,
    val title: String,
    val artist: String,
    val genre: String,
    val query: String
)

private val ForbiddenMusicGenres = setOf("phonk", "фонк", "nightcore", "bassboost", "cringe", "крінж")

private val CleanSongCatalog = listOf(
    SongItem("1", "Midnight City", "M83", "synthpop", "M83 Midnight City"),
    SongItem("2", "Resonance", "HOME", "synthwave", "HOME Resonance"),
    SongItem("3", "After Dark", "Mr.Kitty", "darkwave", "Mr Kitty After Dark"),
    SongItem("4", "Sweater Weather", "The Neighbourhood", "indie", "Sweater Weather The Neighbourhood"),
    SongItem("5", "Starboy", "The Weeknd", "rnb", "The Weeknd Starboy"),
    SongItem("6", "505", "Arctic Monkeys", "indie rock", "Arctic Monkeys 505"),
    SongItem("7", "Касета", "SadSvit", "post-punk", "SadSvit Касета"),
    SongItem("8", "Небо", "SadSvit", "post-punk", "SadSvit Небо")
).filterNot { song ->
    val g = song.genre.lowercase()
    ForbiddenMusicGenres.any { g.contains(it) }
}

private class UniqueSongQueue {
    private val playedIds = LinkedHashSet<String>()

    fun nextSong(): SongItem? {
        if (CleanSongCatalog.isEmpty()) return null
        if (playedIds.size >= CleanSongCatalog.size) {
            playedIds.clear()
        }
        val pool = CleanSongCatalog.filter { it.id !in playedIds }
        val chosen = pool.random()
        playedIds.add(chosen.id)
        return chosen
    }
}

private object DrinkVisionClient {
    private const val ENDPOINT = "https://openrouter.ai/api/v1/chat/completions"
    private const val MODEL = "qwen/qwen2.5-vl-72b-instruct:free"

    suspend fun recognizeOneWord(apiKey: String, bitmap: Bitmap): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                require(apiKey.isNotBlank()) { "Вкажи API-ключ у налаштуваннях" }

                val b64 = encodeJpegBase64(bitmap)
                val prompt = """
                    Подивись на фото.
                    1. Якщо це магазин, полиця, холодильник, цінник, чек, скріншот або екран — поверни ТІЛЬКИ одне слово: STORE_REJECT
                    2. Якщо це банка або пляшка енергетика — поверни назву бренду ОДНИМ СЛОВОМ без пояснень і розділових знаків (наприклад: Monster, RedBull, NonStop, Hell).
                    3. Якщо незрозуміло — поверни ТІЛЬКИ одне слово: UNKNOWN
                """.trimIndent()

                val payload = JSONObject().apply {
                    put("model", MODEL)
                    put("temperature", 0.0)
                    put("max_tokens", 16)
                    put("messages", JSONArray().apply {
                        put(JSONObject().apply {
                            put("role", "user")
                            put("content", JSONArray().apply {
                                put(JSONObject().apply {
                                    put("type", "text")
                                    put("text", prompt)
                                })
                                put(JSONObject().apply {
                                    put("type", "image_url")
                                    put("image_url", JSONObject().apply {
                                        put("url", "data:image/jpeg;base64,$b64")
                                    })
                                })
                            })
                        })
                    })
                }

                val conn = (URL(ENDPOINT).openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = 15_000
                    readTimeout = 25_000
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json")
                    setRequestProperty("Authorization", "Bearer $apiKey")
                }

                conn.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }

                val code = conn.responseCode
                val body = if (code in 200..299) {
                    conn.inputStream.bufferedReader().use { it.readText() }
                } else {
                    conn.errorStream?.bufferedReader()?.use { it.readText() }.orEmpty()
                }
                conn.disconnect()

                require(code in 200..299) { "Помилка API ($code)" }

                val word = JSONObject(body)
                    .optJSONArray("choices")
                    ?.optJSONObject(0)
                    ?.optJSONObject("message")
                    ?.optString("content")
                    .orEmpty()
                    .trim()
                    .split(Regex("\\s+"))
                    .firstOrNull()
                    .orEmpty()
                    .replace(Regex("[^\\p{L}\\p{N}_-]"), "")

                require(word.isNotBlank()) { "Порожня відповідь" }

                when (word.uppercase()) {
                    "STORE_REJECT" -> error("Схоже на магазин або екран — зніми банку окремо")
                    "UNKNOWN" -> error("Не вдалося розпізнати енергетик")
                    else -> word
                }
            }
        }

    private fun encodeJpegBase64(bitmap: Bitmap): String {
        val maxSide = 960
        val scale = minOf(
            maxSide.toFloat() / bitmap.width.coerceAtLeast(1),
            maxSide.toFloat() / bitmap.height.coerceAtLeast(1),
            1f
        )
        val scaled = if (scale < 1f) {
            Bitmap.createScaledBitmap(
                bitmap,
                (bitmap.width * scale).toInt().coerceAtLeast(1),
                (bitmap.height * scale).toInt().coerceAtLeast(1),
                true
            )
        } else {
            bitmap
        }
        val out = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, 78, out)
        return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
    }
}

private fun loadSavedDrinkRecords(prefs: android.content.SharedPreferences): List<DrinkRecord> {
    val raw = prefs.getString("saved_drink_records", null) ?: return emptyList()
    return runCatching {
        val arr = JSONArray(raw)
        List(arr.length()) { idx ->
            val obj = arr.getJSONObject(idx)
            DrinkRecord(
                id = obj.getLong("id"),
                name = obj.getString("name"),
                source = obj.optString("source", "Фото")
            )
        }
    }.getOrDefault(emptyList())
}

private fun saveDrinkRecords(prefs: android.content.SharedPreferences, items: List<DrinkRecord>) {
    val arr = JSONArray()
    items.forEach { d ->
        arr.put(JSONObject().apply {
            put("id", d.id)
            put("name", d.name)
            put("source", d.source)
        })
    }
    prefs.edit().putString("saved_drink_records", arr.toString()).apply()
}

private fun launchMusicSearch(context: Context, query: String) {
    val encoded = Uri.encode(query)
    try {
        context.startActivity(
            Intent(Intent.ACTION_VIEW, Uri.parse("spotify:search:$encoded")).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
        )
    } catch (_: Exception) {
        context.startActivity(
            Intent(Intent.ACTION_VIEW, Uri.parse("https://open.spotify.com/search/$encoded")).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
        )
    }
}

private fun openAppPermissionsSettings(context: Context) {
    val intent = Intent(
        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        Uri.fromParts("package", context.packageName, null)
    ).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    context.startActivity(intent)
}

@Composable
private fun GlassSurfaceCard(
    liquidGlass: Boolean,
    cornerRadius: Int = 14,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius.dp)
    val bgBrush = if (liquidGlass) {
        Brush.horizontalGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.14f),
                Color(0xFF00E5C3).copy(alpha = 0.08f),
                Color.White.copy(alpha = 0.05f)
            )
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xFF141926),
                Color(0xFF10141E)
            )
        )
    }
    val borderColor = if (liquidGlass) {
        Color.White.copy(alpha = 0.28f)
    } else {
        Color.White.copy(alpha = 0.10f)
    }

    Box(
        modifier = modifier
            .clip(shape)
            .background(bgBrush)
            .border(BorderStroke(1.dp, borderColor), shape),
        content = content
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EnergyTopPermissionsApp(activity: Activity) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("energytop_ui_prefs", Context.MODE_PRIVATE) }
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)

    val premiumSku = "energytop_premium_pass"

    var tab by remember { mutableStateOf(AppScreenTab.HOME) }
    var darkTheme by remember { mutableStateOf(prefs.getBoolean("dark_theme", true)) }
    var liquidGlass by remember { mutableStateOf(prefs.getBoolean("liquid_glass", true)) }
    var miniIslandEnabled by remember { mutableStateOf(prefs.getBoolean("mini_island", true)) }
    var tracksEnabled by remember { mutableStateOf(prefs.getBoolean("tracks_enabled", true)) }
    var lang by remember { mutableStateOf(prefs.getString("lang", "UK") ?: "UK") }
    var profile by remember { mutableStateOf(prefs.getString("profile", "Гість") ?: "Гість") }
    var apiKey by remember { mutableStateOf(prefs.getString("api_key", "") ?: "") }
    var isPremium by remember { mutableStateOf(prefs.getBoolean("is_premium", false)) }

    var cameraGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    var drinks by remember { mutableStateOf(loadSavedDrinkRecords(prefs)) }
    var showPhotoDialog by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var statusMsg by remember { mutableStateOf<String?>(null) }
    var statusErr by remember { mutableStateOf(false) }

    val queue = remember { UniqueSongQueue() }
    var currentSong by remember { mutableStateOf<SongItem?>(null) }
    val songHistory = remember { mutableStateListOf<SongItem>() }

    var productDetails by remember { mutableStateOf<ProductDetails?>(null) }
    var billingNote by remember { mutableStateOf<String?>(null) }

    val billingClient = remember {
        BillingClient.newBuilder(context)
            .setListener { billingResult, purchases ->
                if (billingResult.responseCode == BillingClient.BillingResponseCode.OK && purchases != null) {
                    val active = purchases.any { p ->
                        p.products.contains(premiumSku) &&
                            p.purchaseState == Purchase.PurchaseState.PURCHASED
                    }
                    if (active) {
                        isPremium = true
                        prefs.edit().putBoolean("is_premium", true).apply()
                        billingNote = "Преміум активовано через Google Play"
                    }
                }
            }
            .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
            .build()
    }

    DisposableEffect(Unit) {
        billingClient.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(result: BillingResult) {
                if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                    val params = QueryProductDetailsParams.newBuilder()
                        .setProductList(
                            listOf(
                                QueryProductDetailsParams.Product.newBuilder()
                                    .setProductId(premiumSku)
                                    .setProductType(BillingClient.ProductType.INAPP)
                                    .build()
                            )
                        )
                        .build()
                    billingClient.queryProductDetailsAsync(params) { _, list ->
                        productDetails = list.firstOrNull()
                    }
                }
            }

            override fun onBillingServiceDisconnected() = Unit
        })
        onDispose { billingClient.endConnection() }
    }

    fun buyPremiumWithGooglePay() {
        val details = productDetails
        if (details != null) {
            val flowParams = BillingFlowParams.newBuilder()
                .setProductDetailsParamsList(
                    listOf(
                        BillingFlowParams.ProductDetailsParams.newBuilder()
                            .setProductDetails(details)
                            .build()
                    )
                )
                .build()
            billingClient.launchBillingFlow(activity, flowParams)
        } else {
            billingNote = "Товар ще не додано в Google Play Console ($premiumSku). Можна увімкнути тест у Налаштуваннях."
        }
    }

    val colorScheme = if (darkTheme) {
        darkColorScheme(
            primary = Color(0xFF00E5C3),
            onPrimary = Color(0xFF041317),
            background = Color(0xFF090C12),
            surface = Color(0xFF121722),
            onBackground = Color(0xFFF3F6FC),
            onSurface = Color(0xFFF3F6FC)
        )
    } else {
        lightColorScheme(
            primary = Color(0xFF00897B),
            onPrimary = Color.White,
            background = Color(0xFFF4F7FB),
            surface = Color.White,
            onBackground = Color(0xFF111622),
            onSurface = Color(0xFF111622)
        )
    }

    fun processBitmap(bitmap: Bitmap, src: String) {
        busy = true
        statusMsg = null
        statusErr = false
        scope.launch {
            val res = DrinkVisionClient.recognizeOneWord(apiKey.trim(), bitmap)
            busy = false
            res.onSuccess { oneWord ->
                val nextList = listOf(
                    DrinkRecord(id = System.currentTimeMillis(), name = oneWord, source = src)
                ) + drinks
                drinks = nextList
                saveDrinkRecords(prefs, nextList)
                statusMsg = if (lang == "EN") "Added: $oneWord" else "Додано: $oneWord"
                statusErr = false
            }.onFailure { err ->
                statusMsg = err.message ?: "Error"
                statusErr = true
            }
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bmp ->
        if (bmp != null) processBitmap(bmp, if (lang == "EN") "Camera" else "Камера")
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        cameraGranted = granted
        if (granted) {
            cameraLauncher.launch(null)
        } else {
            statusMsg = if (lang == "EN") "Camera permission denied" else "Дозвіл на камеру не надано"
            statusErr = true
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val bmp = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
                }.getOrNull()
            }
            if (bmp != null) {
                processBitmap(bmp, if (lang == "EN") "Gallery" else "Галерея")
            } else {
                statusMsg = if (lang == "EN") "Failed to read photo" else "Не вдалося прочитати фото"
                statusErr = true
            }
        }
    }

    if (showPhotoDialog) {
        AlertDialog(
            onDismissRequest = { showPhotoDialog = false },
            title = { Text(if (lang == "EN") "Add Energy Drink" else "Додати енергетик", fontWeight = FontWeight.Bold) },
            text = { Text(if (lang == "EN") "Take a photo or choose from gallery:" else "Зроби фото або обери з галереї:") },
            confirmButton = {
                Button(onClick = {
                    showPhotoDialog = false
                    if (cameraGranted) {
                        cameraLauncher.launch(null)
                    } else {
                        cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                    }
                }) {
                    Text(if (lang == "EN") "Take Photo" else "Зробити фото")
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    showPhotoDialog = false
                    galleryLauncher.launch("image/*")
                }) {
                    Text(if (lang == "EN") "Gallery" else "Галерея")
                }
            }
        )
    }

    MaterialTheme(colorScheme = colorScheme) {
        ModalNavigationDrawer(
            drawerState = drawerState,
            drawerContent = {
                ModalDrawerSheet {
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = if (isPremium) "EnergyTop PRO" else "EnergyTop",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 20.dp)
                    )
                    Text(
                        text = "$profile • ${if (isPremium) "PREMIUM" else "FREE"}",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
                    NavigationDrawerItem(
                        label = { Text(if (lang == "EN") "Drinks & Queue" else "Напої та черга") },
                        selected = tab == AppScreenTab.HOME,
                        onClick = {
                            tab = AppScreenTab.HOME
                            scope.launch { drawerState.close() }
                        },
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )
                    NavigationDrawerItem(
                        label = { Text(if (lang == "EN") "Premium (Google Pay)" else "Преміум (Google Pay)") },
                        selected = tab == AppScreenTab.PREMIUM,
                        onClick = {
                            tab = AppScreenTab.PREMIUM
                            scope.launch { drawerState.close() }
                        },
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )
                    NavigationDrawerItem(
                        label = { Text(if (lang == "EN") "Google / Telegram Login" else "Вхід Google / Telegram") },
                        selected = tab == AppScreenTab.AUTH,
                        onClick = {
                            tab = AppScreenTab.AUTH
                            scope.launch { drawerState.close() }
                        },
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )
                    NavigationDrawerItem(
                        label = { Text(if (lang == "EN") "Settings & Permissions" else "Налаштування та дозволи") },
                        selected = tab == AppScreenTab.SETTINGS,
                        onClick = {
                            tab = AppScreenTab.SETTINGS
                            scope.launch { drawerState.close() }
                        },
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )
                }
            }
        ) {
            Scaffold(
                topBar = {
                    TopAppBar(
                        title = {
                            Text(
                                text = when (tab) {
                                    AppScreenTab.HOME -> if (isPremium) "EnergyTop PRO" else "EnergyTop"
                                    AppScreenTab.PREMIUM -> if (lang == "EN") "Premium" else "Преміум"
                                    AppScreenTab.AUTH -> if (lang == "EN") "Sign In" else "Вхід"
                                    AppScreenTab.SETTINGS -> if (lang == "EN") "Settings" else "Налаштування"
                                },
                                fontWeight = FontWeight.Bold
                            )
                        },
                        navigationIcon = {
                            TextButton(onClick = { scope.launch { drawerState.open() } }) {
                                Text("☰", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    )
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(16.dp)
                ) {
                    when (tab) {
                        AppScreenTab.HOME -> {
                            Column(modifier = Modifier.fillMaxSize()) {
                                if (miniIslandEnabled) {
                                    GlassSurfaceCard(
                                        liquidGlass = liquidGlass,
                                        cornerRadius = 999,
                                        modifier = Modifier
                                            .align(Alignment.CenterHorizontally)
                                            .clickable(enabled = tracksEnabled && currentSong != null) {
                                                currentSong?.let { launchMusicSearch(context, it.query) }
                                            }
                                    ) {
                                        Text(
                                            text = when {
                                                !tracksEnabled -> if (lang == "EN") "Island • Tracks OFF • ${drinks.size} cans" else "Острівок • Треки вимкнено • ${drinks.size} шт."
                                                currentSong != null -> "● ${currentSong!!.title} • ${drinks.size} шт."
                                                else -> if (lang == "EN") "Island • Ready • ${drinks.size} cans" else "Острівок • Готово • ${drinks.size} шт."
                                            },
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))
                                }

                                Button(
                                    onClick = { showPhotoDialog = true },
                                    enabled = !busy,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text(
                                        text = if (lang == "EN") "+ Add Energy Drink" else "+ Додати енергетик",
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                if (busy) {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(if (lang == "EN") "Checking photo..." else "Перевірка фото...", fontSize = 13.sp)
                                    }
                                }

                                statusMsg?.let { msg ->
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = msg,
                                        color = if (statusErr) Color(0xFFFF4D6D) else MaterialTheme.colorScheme.primary,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }

                                Spacer(modifier = Modifier.height(12.dp))

                                if (drinks.isEmpty()) {
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxWidth(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = if (lang == "EN") "Empty. Tap + Add Energy Drink" else "Поки пусто. Натисни «+ Додати енергетик»",
                                            fontSize = 14.sp
                                        )
                                    }
                                } else {
                                    LazyColumn(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        items(drinks, key = { it.id }) { drink ->
                                            GlassSurfaceCard(
                                                liquidGlass = liquidGlass,
                                                cornerRadius = 12,
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(drink.name, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                                    Text(drink.source, fontSize = 12.sp)
                                                }
                                            }
                                        }
                                    }
                                }

                                if (tracksEnabled) {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    GlassSurfaceCard(
                                        liquidGlass = liquidGlass,
                                        cornerRadius = 14,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(12.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clickable(enabled = currentSong != null) {
                                                        currentSong?.let { launchMusicSearch(context, it.query) }
                                                    }
                                            ) {
                                                Text(
                                                    text = currentSong?.let { "${it.title} — ${it.artist}" }
                                                        ?: if (lang == "EN") "No track selected" else "Трек не обрано",
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 13.sp,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = currentSong?.let { "${it.genre} • Tap to open" }
                                                        ?: if (lang == "EN") "No repeats, no phonk" else "Без повторів і без фонку",
                                                    fontSize = 11.sp
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(8.dp))
                                            OutlinedButton(onClick = {
                                                val nxt = queue.nextSong()
                                                if (nxt != null) {
                                                    currentSong = nxt
                                                    songHistory.add(0, nxt)
                                                }
                                            }) {
                                                Text(if (lang == "EN") "Next" else "Наступний", fontSize = 12.sp)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        AppScreenTab.PREMIUM -> {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text(
                                    text = if (isPremium) "Статус: PREMIUM активний" else "Статус: FREE",
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 16.sp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text("• Повна кастомізація інтерфейсу (рідке скло, міні-острівок, контроль треків)")
                                Text("• Підібраних треків без повторів: ${songHistory.size}")
                                if (!isPremium) {
                                    Button(
                                        onClick = { buyPremiumWithGooglePay() },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Text("Оплатити через Google Pay / Play", fontWeight = FontWeight.Bold)
                                    }
                                }
                                billingNote?.let {
                                    Text(it, fontSize = 12.sp, color = Color(0xFFFFB703))
                                }
                            }
                        }

                        AppScreenTab.AUTH -> {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text(
                                    text = if (lang == "EN") "Profile: $profile" else "Профіль: $profile",
                                    fontWeight = FontWeight.Bold
                                )
                                Button(
                                    onClick = {
                                        profile = "Google Account"
                                        prefs.edit().putString("profile", profile).apply()
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(if (lang == "EN") "Continue with Google" else "Увійти через Google")
                                }
                                OutlinedButton(
                                    onClick = {
                                        profile = "Telegram User"
                                        prefs.edit().putString("profile", profile).apply()
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(if (lang == "EN") "Continue with Telegram" else "Увійти через Telegram")
                                }
                            }
                        }

                        AppScreenTab.SETTINGS -> {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                item {
                                    Text(
                                        text = if (lang == "EN") "Basic Permissions" else "Базові дозволи",
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                item {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(if (lang == "EN") "Camera (for drink photos)" else "Камера (для фото банок)", fontSize = 14.sp)
                                            Text(
                                                text = if (cameraGranted) {
                                                    if (lang == "EN") "Granted" else "Надано"
                                                } else {
                                                    if (lang == "EN") "Not granted" else "Не надано"
                                                },
                                                fontSize = 12.sp
                                            )
                                        }
                                        OutlinedButton(onClick = {
                                            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                        }) {
                                            Text(if (lang == "EN") "Request" else "Запитати", fontSize = 12.sp)
                                        }
                                    }
                                }
                                item {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                                    "Gallery / Media (Android 13+ picker)"
                                                } else {
                                                    "Gallery / Storage"
                                                },
                                                fontSize = 14.sp
                                            )
                                            Text(
                                                text = if (lang == "EN") "System picker & app settings" else "Системний вибір фото та налаштування",
                                                fontSize = 12.sp
                                            )
                                        }
                                        OutlinedButton(onClick = { openAppPermissionsSettings(context) }) {
                                            Text(if (lang == "EN") "App Settings" else "Дозволи ОС", fontSize = 12.sp)
                                        }
                                    }
                                    HorizontalDivider(modifier = Modifier.padding(top = 6.dp))
                                }
                                item {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(if (lang == "EN") "Liquid Glass UI" else "Рідке скло")
                                        Switch(
                                            checked = liquidGlass,
                                            onCheckedChange = {
                                                liquidGlass = it
                                                prefs.edit().putBoolean("liquid_glass", it).apply()
                                            }
                                        )
                                    }
                                }
                                item {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(if (lang == "EN") "Mini Island" else "Міні-острівок")
                                        Switch(
                                            checked = miniIslandEnabled,
                                            onCheckedChange = {
                                                miniIslandEnabled = it
                                                prefs.edit().putBoolean("mini_island", it).apply()
                                            }
                                        )
                                    }
                                }
                                item {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(if (lang == "EN") "Enable Tracks" else "Увімкнути треки")
                                        Switch(
                                            checked = tracksEnabled,
                                            onCheckedChange = {
                                                tracksEnabled = it
                                                prefs.edit().putBoolean("tracks_enabled", it).apply()
                                                if (!it) currentSong = null
                                            }
                                        )
                                    }
                                }
                                item {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(if (lang == "EN") "Dark Theme" else "Темна тема")
                                        Switch(
                                            checked = darkTheme,
                                            onCheckedChange = {
                                                darkTheme = it
                                                prefs.edit().putBoolean("dark_theme", it).apply()
                                            }
                                        )
                                    }
                                }
                                item {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("Тест Premium")
                                        Switch(
                                            checked = isPremium,
                                            onCheckedChange = {
                                                isPremium = it
                                                prefs.edit().putBoolean("is_premium", it).apply()
                                            }
                                        )
                                    }
                                }
                                item {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        FilterChip(
                                            selected = lang == "UK",
                                            onClick = {
                                                lang = "UK"
                                                prefs.edit().putString("lang", "UK").apply()
                                            },
                                            label = { Text("Українська") }
                                        )
                                        FilterChip(
                                            selected = lang == "EN",
                                            onClick = {
                                                lang = "EN"
                                                prefs.edit().putString("lang", "EN").apply()
                                            },
                                            label = { Text("English") }
                                        )
                                    }
                                }
                                item {
                                    OutlinedTextField(
                                        value = apiKey,
                                        onValueChange = {
                                            apiKey = it
                                            prefs.edit().putString("api_key", it.trim()).apply()
                                        },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth(),
                                        label = { Text(if (lang == "EN") "Vision API Key" else "API-ключ розпізнавання") }
                                    )
                                }
                                item {
                                    HorizontalDivider()
                                    Text("Автор: EnergyTop Dev", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
