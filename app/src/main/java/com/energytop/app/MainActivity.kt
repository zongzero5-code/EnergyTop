package com.energytop.app

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.util.Base64
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
            MaterialTheme(colorScheme = darkColorScheme()) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = Color(0xFF090C12)
                ) {
                    EnergyTopCleanApp()
                }
            }
        }
    }
}

data class AddedDrink(
    val id: Long,
    val name: String,
    val source: String
)

data class CleanTrack(
    val id: String,
    val title: String,
    val artist: String,
    val genre: String,
    val query: String
)

private val BlockedGenres = setOf("phonk", "фонк", "nightcore", "bassboost", "cringe", "крінж")

private val CleanTrackCatalog = listOf(
    CleanTrack("t1", "Midnight City", "M83", "synthpop", "M83 Midnight City"),
    CleanTrack("t2", "Resonance", "HOME", "synthwave", "HOME Resonance"),
    CleanTrack("t3", "After Dark", "Mr.Kitty", "darkwave", "Mr Kitty After Dark"),
    CleanTrack("t4", "Sweater Weather", "The Neighbourhood", "indie", "Sweater Weather The Neighbourhood"),
    CleanTrack("t5", "Starboy", "The Weeknd", "rnb", "The Weeknd Starboy"),
    CleanTrack("t6", "Blinding Lights", "The Weeknd", "synthpop", "The Weeknd Blinding Lights"),
    CleanTrack("t7", "505", "Arctic Monkeys", "indie rock", "Arctic Monkeys 505"),
    CleanTrack("t8", "Do I Wanna Know?", "Arctic Monkeys", "indie rock", "Arctic Monkeys Do I Wanna Know"),
    CleanTrack("t9", "Касета", "SadSvit", "post-punk", "SadSvit Касета"),
    CleanTrack("t10", "Небо", "SadSvit", "post-punk", "SadSvit Небо")
).filterNot { track ->
    val g = track.genre.lowercase()
    BlockedGenres.any { g.contains(it) }
}

private class NonRepeatingPlaylist {
    private val usedIds = LinkedHashSet<String>()

    fun nextTrack(): CleanTrack? {
        if (CleanTrackCatalog.isEmpty()) return null
        if (usedIds.size >= CleanTrackCatalog.size) {
            usedIds.clear()
        }
        val available = CleanTrackCatalog.filter { it.id !in usedIds }
        val picked = available.random()
        usedIds.add(picked.id)
        return picked
    }
}

private object DrinkVisionApi {
    // OpenAI-сумісний Vision ендпоінт (працює з OpenRouter / Groq ключем)
    private const val API_URL = "https://openrouter.ai/api/v1/chat/completions"
    private const val MODEL = "qwen/qwen2.5-vl-72b-instruct:free"

    suspend fun recognizeOneWord(apiKey: String, bitmap: Bitmap): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                require(apiKey.isNotBlank()) { "Встав API-ключ у налаштуваннях (⚙️)" }

                val base64 = bitmapToBase64(bitmap)
                val prompt = """
                    Подивись на фото уважно.
                    1. Якщо на фото магазин, полиця, холодильник з товарами, цінник, чек, монітор/екран телефону або взагалі немає банки/пляшки енергетика в руках чи на столі — поверни ТІЛЬКИ одне слово: STORE_REJECT
                    2. Якщо це реальна банка або пляшка енергетика — напиши назву бренду ОДНИМ СЛОВОМ без крапок, ком і пояснень (наприклад: NonStop, Monster, RedBull, Burn, PitBull, Hell, Black).
                    3. Якщо незрозуміло що на фото — поверни ТІЛЬКИ одне слово: UNKNOWN
                """.trimIndent()

                val body = JSONObject().apply {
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
                                        put("url", "data:image/jpeg;base64,$base64")
                                    })
                                })
                            })
                        })
                    })
                }

                val conn = (URL(API_URL).openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = 15_000
                    readTimeout = 25_000
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json")
                    setRequestProperty("Authorization", "Bearer $apiKey")
                }

                conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }

                val status = conn.responseCode
                val responseText = if (status in 200..299) {
                    conn.inputStream.bufferedReader().use { it.readText() }
                } else {
                    conn.errorStream?.bufferedReader()?.use { it.readText() }.orEmpty()
                }
                conn.disconnect()

                require(status in 200..299) { "Помилка API ($status): перевір ключ або ліміт" }

                val rawWord = JSONObject(responseText)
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

                require(rawWord.isNotBlank()) { "ШІ повернув порожню відповідь" }

                when (rawWord.uppercase()) {
                    "STORE_REJECT" -> error("Відхилено: схоже на фото з магазину або екрана. Сфоткай свою банку окремо")
                    "UNKNOWN" -> error("Не вдалося розпізнати енергетик на фото")
                    else -> rawWord
                }
            }
        }

    private fun bitmapToBase64(bitmap: Bitmap): String {
        val maxSide = 1024
        val scale = minOf(
            maxSide.toFloat() / bitmap.width.coerceAtLeast(1),
            maxSide.toFloat() / bitmap.height.coerceAtLeast(1),
            1f
        )
        val resized = if (scale < 1f) {
            Bitmap.createScaledBitmap(
                bitmap,
                (bitmap.width * scale).toInt().coerceAtLeast(1),
                (bitmap.height * scale).toInt().coerceAtLeast(1),
                true
            )
        } else {
            bitmap
        }
        val stream = ByteArrayOutputStream()
        resized.compress(Bitmap.CompressFormat.JPEG, 82, stream)
        return Base64.encodeToString(stream.toByteArray(), Base64.NO_WRAP)
    }
}

private fun openSpotifyQuery(context: Context, query: String) {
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

private fun loadDrinks(prefs: android.content.SharedPreferences): List<AddedDrink> {
    val raw = prefs.getString("saved_drinks_json", null) ?: return emptyList()
    return runCatching {
        val arr = JSONArray(raw)
        List(arr.length()) { i ->
            val obj = arr.getJSONObject(i)
            AddedDrink(
                id = obj.getLong("id"),
                name = obj.getString("name"),
                source = obj.optString("source", "Фото")
            )
        }
    }.getOrDefault(emptyList())
}

private fun saveDrinks(prefs: android.content.SharedPreferences, list: List<AddedDrink>) {
    val arr = JSONArray()
    list.forEach { item ->
        arr.put(JSONObject().apply {
            put("id", item.id)
            put("name", item.name)
            put("source", item.source)
        })
    }
    prefs.edit().putString("saved_drinks_json", arr.toString()).apply()
}

@Composable
fun EnergyTopCleanApp() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("energytop_clean_prefs", Context.MODE_PRIVATE) }
    val scope = rememberCoroutineScope()

    var apiKey by remember { mutableStateOf(prefs.getString("vision_api_key", "") ?: "") }
    var drinks by remember { mutableStateOf(loadDrinks(prefs)) }
    var showAddDialog by remember { mutableStateOf(false) }
    var showKeyDialog by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    var statusText by remember { mutableStateOf<String?>(null) }
    var statusIsError by remember { mutableStateOf(false) }

    val playlist = remember { NonRepeatingPlaylist() }
    val playedHistory = remember { mutableStateListOf<CleanTrack>() }
    var currentTrack by remember { mutableStateOf<CleanTrack?>(null) }

    fun handlePhoto(bitmap: Bitmap, sourceLabel: String) {
        isLoading = true
        statusText = null
        statusIsError = false
        scope.launch {
            val res = DrinkVisionApi.recognizeOneWord(apiKey.trim(), bitmap)
            isLoading = false
            res.onSuccess { oneWord ->
                val updated = listOf(
                    AddedDrink(
                        id = System.currentTimeMillis(),
                        name = oneWord,
                        source = sourceLabel
                    )
                ) + drinks
                drinks = updated
                saveDrinks(prefs, updated)
                statusText = "Додано: $oneWord"
                statusIsError = false
            }.onFailure { err ->
                statusText = err.message ?: "Помилка розпізнавання"
                statusIsError = true
            }
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap ->
        if (bitmap != null) {
            handlePhoto(bitmap, "Камера")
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
                handlePhoto(bmp, "Галерея")
            } else {
                statusText = "Не вдалося відкрити фото"
                statusIsError = true
            }
        }
    }

    if (showAddDialog) {
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            containerColor = Color(0xFF141824),
            title = { Text("Додати енергетик", color = Color.White, fontWeight = FontWeight.Bold) },
            text = { Text("Зроби фото банки або завантаж з галереї:", color = Color(0xFF9BA5B8)) },
            confirmButton = {
                Button(
                    onClick = {
                        showAddDialog = false
                        cameraLauncher.launch(null)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00E5C3))
                ) {
                    Text("Зробити фото", color = Color.Black, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showAddDialog = false
                        galleryLauncher.launch("image/*")
                    }
                ) {
                    Text("Завантажити фото", color = Color(0xFF00E5C3))
                }
            }
        )
    }

    if (showKeyDialog) {
        var tempKey by remember { mutableStateOf(apiKey) }
        AlertDialog(
            onDismissRequest = { showKeyDialog = false },
            containerColor = Color(0xFF141824),
            title = { Text("API-ключ для розпізнавання", color = Color.White, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Встав безкоштовний ключ з openrouter.ai:",
                        color = Color(0xFF9BA5B8),
                        fontSize = 12.sp
                    )
                    OutlinedTextField(
                        value = tempKey,
                        onValueChange = { tempKey = it },
                        singleLine = true,
                        placeholder = { Text("sk-or-v1-...") }
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        apiKey = tempKey.trim()
                        prefs.edit().putString("vision_api_key", apiKey).apply()
                        showKeyDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00E5C3))
                ) {
                    Text("Зберегти", color = Color.Black, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showKeyDialog = false }) {
                    Text("Скасувати", color = Color.Gray)
                }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(16.dp)
    ) {
        // Мінімалістична шапка без зайвих лічильників
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "EnergyTop",
                color = Color.White,
                fontSize = 22.sp,
                fontWeight = FontWeight.ExtraBold
            )
            OutlinedButton(
                onClick = { showKeyDialog = true },
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = if (apiKey.isBlank()) "Ключ API" else "API ✓",
                    color = if (apiKey.isBlank()) Color(0xFFFFB703) else Color(0xFF00E5C3),
                    fontSize = 12.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Головна кнопка додавання
        Button(
            onClick = {
                if (apiKey.isBlank()) {
                    showKeyDialog = true
                } else {
                    showAddDialog = true
                }
            },
            enabled = !isLoading,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00E5C3))
        ) {
            Text(
                text = "+ Додати енергетик",
                color = Color.Black,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 15.sp
            )
        }

        if (isLoading) {
            Spacer(modifier = Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    color = Color(0xFF00E5C3),
                    strokeWidth = 2.dp
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text("Перевірка фото...", color = Color(0xFF9BA5B8), fontSize = 13.sp)
            }
        }

        statusText?.let { msg ->
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = msg,
                color = if (statusIsError) Color(0xFFFF4D6D) else Color(0xFF00E5C3),
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Порожній стан або список доданих енергетиків (1 слово)
        if (drinks.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Поки пусто. Натисни «+ Додати енергетик»",
                    color = Color(0xFF8E9BB5),
                    fontSize = 14.sp
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(drinks, key = { it.id }) { item ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFF141824),
                        border = BorderStroke(1.dp, Color(0x22FFFFFF))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = item.name,
                                color = Color.White,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = item.source,
                                color = Color(0xFF8E9BB5),
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Блок музики без повторів і без фонку
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = Color(0xFF141824),
            border = BorderStroke(1.dp, Color(0x22FFFFFF))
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
                        .clickable(enabled = currentTrack != null) {
                            currentTrack?.let { openSpotifyQuery(context, it.query) }
                        }
                ) {
                    Text(
                        text = currentTrack?.let { "${it.title} — ${it.artist}" } ?: "Трек не обрано",
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = currentTrack?.let { "Жанр: ${it.genre} • Натисни для Spotify" }
                            ?: "Черга без повторів і фонку",
                        color = Color(0xFF8E9BB5),
                        fontSize = 11.sp
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = {
                        val next = playlist.nextTrack()
                        if (next != null) {
                            currentTrack = next
                            playedHistory.add(0, next)
                        }
                    },
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1F2638))
                ) {
                    Text("Наступний", color = Color(0xFF00E5C3), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
