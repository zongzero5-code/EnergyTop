package com.energytop.app.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/**
 * Клієнт Open Food Facts (безкоштовна відкрита база продуктів зі штрихкодами).
 * ВАЖЛИВО: змін UA на свій контакт - вони просять вказувати, хто звертається.
 */
object OpenFoodFacts {

    private const val BASE = "https://world.openfoodfacts.org"
    private const val UA = "EnergyTop/1.0 (Android; change-this@example.com)"
    private const val FIELDS = "code,product_name,brands,image_front_small_url,categories_tags"
    private val BARCODE = Regex("\\d{8,14}")

    sealed interface Lookup {
        data class Found(val drink: Drink) : Lookup
        data object NotEnergy : Lookup
        data object NotFound : Lookup
        data class Error(val message: String) : Lookup
    }

    class Page(val drinks: List<Drink>, val rawCount: Int)

    /** Пошук одного товару за штрихкодом. */
    suspend fun lookup(barcode: String): Lookup = withContext(Dispatchers.IO) {
        try {
            val body = get("$BASE/api/v2/product/$barcode.json?fields=$FIELDS")
                ?: return@withContext Lookup.NotFound
            val json = JSONObject(body)
            if (json.optInt("status", 0) != 1) return@withContext Lookup.NotFound
            val product = json.optJSONObject("product") ?: return@withContext Lookup.NotFound
            if (!isEnergy(product)) return@withContext Lookup.NotEnergy
            val drink = toDrink(barcode, product) ?: return@withContext Lookup.NotFound
            Lookup.Found(drink)
        } catch (e: Exception) {
            Lookup.Error(e.message ?: "network")
        }
    }

    /** Сторінка зі списку всіх енергетиків (для фонового наповнення каталогу). */
    suspend fun energyPage(page: Int, pageSize: Int = 100): Page = withContext(Dispatchers.IO) {
        val url = "$BASE/api/v2/search?categories_tags=en:energy-drinks" +
            "&fields=$FIELDS&page_size=$pageSize&page=$page&sort_by=unique_scans_n"
        val body = get(url) ?: return@withContext Page(emptyList(), 0)
        val arr = JSONObject(body).optJSONArray("products") ?: return@withContext Page(emptyList(), 0)
        val result = ArrayList<Drink>(arr.length())
        for (i in 0 until arr.length()) {
            val p = arr.optJSONObject(i) ?: continue
            val code = p.optString("code")
            if (!BARCODE.matches(code)) continue
            toDrink(code, p)?.let(result::add)
        }
        Page(result, arr.length())
    }

    private fun isEnergy(p: JSONObject): Boolean {
        val tags = p.optJSONArray("categories_tags") ?: return false
        for (i in 0 until tags.length()) {
            if (tags.optString(i).contains("energy-drink")) return true
        }
        return false
    }

    private fun toDrink(code: String, p: JSONObject): Drink? {
        val name = p.optString("product_name").trim()
        if (name.isEmpty()) return null
        val brand = p.optString("brands").split(",").firstOrNull()?.trim().orEmpty()
        val image = p.optString("image_front_small_url").takeIf { it.isNotBlank() }
        return Drink(code, name, brand, image, System.currentTimeMillis())
    }

    /** null = 404 (не знайдено). Інші помилки кидають IOException. */
    private fun get(url: String): String? {
        val c = URL(url).openConnection() as HttpURLConnection
        try {
            c.connectTimeout = 10_000
            c.readTimeout = 20_000
            c.setRequestProperty("User-Agent", UA)
            val code = c.responseCode
            if (code == 404) return null
            if (code !in 200..299) throw IOException("HTTP $code")
            return c.inputStream.bufferedReader().use { it.readText() }
        } finally {
            c.disconnect()
        }
    }
}
