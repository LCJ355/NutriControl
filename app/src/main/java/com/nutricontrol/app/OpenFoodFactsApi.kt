package com.nutricontrol.app

import com.nutricontrol.app.data.CachedProductDao
import com.nutricontrol.app.data.CachedProductEntity
import com.nutricontrol.app.engine.ProductInfo
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

object OpenFoodFactsApi {

    private const val TAG = "OpenFoodFacts"

    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    private const val BASE_URL = "https://world.openfoodfacts.org/api/v3"
    // Open Food Facts pide identificar la aplicacion en cada peticion, asi que la
    // version sale de BuildConfig para no quedar desfasada al publicar una nueva.
    private const val USER_AGENT = "NutriControl/" + BuildConfig.VERSION_NAME + " (Android; Nutricion-app)"
    private const val CACHE_EXPIRY_MS = 30L * 24 * 60 * 60 * 1000 // 30 dias

    suspend fun lookupBarcode(barcode: String, cacheDao: CachedProductDao? = null): ProductInfo =
        withContext(Dispatchers.IO) {
            val cached = cacheDao?.getByBarcode(barcode)
            if (cached != null && (System.currentTimeMillis() - cached.timestamp) < CACHE_EXPIRY_MS) {
                return@withContext cachedToProductInfo(cached)
            }

            try {
                val url = "$BASE_URL/product/$barcode" +
                    "?fields=product_name,brands,nutriscore_grade,nutriments," +
                    "ingredients_text,allergens_tags,image_url,categories,additives_tags," +
                    "last_modified_t,last_modified_date"

                val request = Request.Builder()
                    .url(url)
                    .header("User-Agent", USER_AGENT)
                    .header("Accept", "application/json")
                    .build()

                // `use` cierra la respuesta aunque falle el parseo: antes quedaba
                // abierta y se acumulaban conexiones.
                val (codigoHttp, body) = client.newCall(request).execute().use { response ->
                    response.code to response.body?.string()
                }

                if (codigoHttp !in 200..299 || body == null) {
                    return@withContext cached?.let { cachedToProductInfo(it) }
                        ?: emptyProduct(
                            barcode,
                            "Open Food Facts respondió con error HTTP $codigoHttp."
                        )
                }

                val json = JSONObject(body)
                val estado = json.optString("status", "").lowercase()
                val encontrado = estado == "success" ||
                    estado == "product_found" ||
                    json.optInt("status", 0) == 1

                if (!encontrado || !json.has("product") || json.isNull("product")) {
                    return@withContext cached?.let { cachedToProductInfo(it) }
                        ?: emptyProduct(barcode, "Producto no encontrado en Open Food Facts.")
                }

                val product = json.getJSONObject("product")
                val nutriments = product.optJSONObject("nutriments")

                val additives = mutableListOf<String>()
                product.optJSONArray("additives_tags")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        val tag = arr.optString(i)
                        if (tag.isNotBlank()) {
                            val code = tag.substringAfter("en:", tag).uppercase()
                            if (code.startsWith("E") && code !in additives) additives.add(code)
                        }
                    }
                }

                val nutrimentsMap = mutableMapOf<String, Double>()
                if (nutriments != null) {
                    val keys = listOf(
                        "carbohydrates_100g", "sugars_100g", "fiber_100g",
                        "proteins_100g", "fat_100g", "saturated-fat_100g",
                        "trans-fat_100g", "salt_100g", "sodium_100g",
                        "energy-kcal_100g"
                    )
                    for (key in keys) {
                        if (nutriments.has(key) && !nutriments.isNull(key)) {
                            nutrimentsMap[key.removeSuffix("_100g")] = nutriments.getDouble(key)
                        }
                    }
                    // Open Food Facts da el sodio en gramos y el limite diario
                    // esta en miligramos: se guarda ya convertido, igual que en
                    // la lectura de la etiqueta por OCR.
                    nutrimentsMap["sodium"]?.let { gramos ->
                        nutrimentsMap["sodium"] = gramos * 1000.0
                    }
                }

                val productInfo = ProductInfo(
                    barcode = barcode,
                    found = true,
                    productName = product.optString("product_name", "").takeIf { it.isNotEmpty() },
                    brands = product.optString("brands", "").takeIf { it.isNotEmpty() },
                    nutriscoreGrade = product.optString("nutriscore_grade", "")
                        .takeIf { it.isNotEmpty() },
                    ingredientsText = product.optString("ingredients_text", "")
                        .takeIf { it.isNotEmpty() },
                    nutrimentsPer100g = nutrimentsMap,
                    imageUrl = product.optString("image_url", "")
                        .takeIf { it.isNotEmpty() },
                    categories = product.optString("categories", "")
                        .takeIf { it.isNotEmpty() },
                    additivesTags = additives,
                    lastModified = ultimaEdicion(product)
                )

                cacheDao?.insert(productInfo.toCacheEntity())
                productInfo
            } catch (e: Exception) {
                Log.w(TAG, "No se pudo consultar Open Food Facts para $barcode", e)
                cached?.let { cachedToProductInfo(it) }
                    ?: emptyProduct(
                        barcode,
                        "Sin conexión con Open Food Facts. Comprueba tu conexión a internet."
                    )
            }
        }

    /**
     * Fecha en que el producto fue editado por ultima vez en Open Food Facts:
     * es la fecha en que se basan los datos, y con ellos el Nutri-Score.
     *
     * `last_modified_t` viene en segundos UTC; `last_modified_date` es el
     * respaldo en ISO-8601 por si el primero no viniera.
     */
    private fun ultimaEdicion(product: JSONObject): Long? {
        val epochSeconds = product.optLong("last_modified_t", 0L)
        if (epochSeconds > 0) return epochSeconds * 1000L

        val iso = product.optString("last_modified_date", "")
        if (iso.isBlank()) return null
        return runCatching {
            SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }.parse(iso.removeSuffix("Z"))?.time
        }.getOrNull()
    }

    private fun ProductInfo.toCacheEntity(): CachedProductEntity = CachedProductEntity(
        barcode = barcode,
        productName = productName,
        brands = brands,
        nutriscoreGrade = nutriscoreGrade,
        ingredientsText = ingredientsText,
        nutrimentsCsv = nutrimentsPer100g.entries.joinToString("|") { "${it.key}=${it.value}" },
        imageUrl = imageUrl,
        categories = categories,
        additivesCsv = additivesTags.joinToString("|"),
        lastModified = lastModified
    )

    private fun cachedToProductInfo(cached: CachedProductEntity): ProductInfo {
        val nutriments = cached.nutrimentsCsv
            .split("|")
            .mapNotNull { entry ->
                val parts = entry.split("=")
                if (parts.size == 2) parts[0] to (parts[1].toDoubleOrNull() ?: return@mapNotNull null)
                else null
            }
            .toMap()

        val additives = cached.additivesCsv.split("|").filter { it.isNotBlank() }

        return ProductInfo(
            barcode = cached.barcode,
            found = true,
            productName = cached.productName,
            brands = cached.brands,
            nutriscoreGrade = cached.nutriscoreGrade,
            ingredientsText = cached.ingredientsText,
            nutrimentsPer100g = nutriments,
            imageUrl = cached.imageUrl,
            categories = cached.categories,
            additivesTags = additives,
            lastModified = cached.lastModified
        )
    }

    private fun emptyProduct(barcode: String, error: String? = null) = ProductInfo(
        barcode = barcode,
        found = false,
        productName = null,
        brands = null,
        nutriscoreGrade = null,
        ingredientsText = null,
        nutrimentsPer100g = emptyMap(),
        imageUrl = null,
        error = error
    )
}