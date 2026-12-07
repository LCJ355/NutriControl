package com.nutricontrol.app.engine

import com.nutricontrol.app.data.PurineAliasEntity
import com.nutricontrol.app.data.PurineFoodEntity
import com.nutricontrol.app.data.SemaphoreAdditive
import com.nutricontrol.app.data.UserProfileEntity

object NutritionEngine {

    /**
     * @param additiveCatalog catálogo valorado de aditivos del Estudio Clínico.
     *   Se inyecta desde la capa de datos para que el motor de reglas siga sin
     *   depender de Android y sea comprobable en pruebas JVM.
     */
    suspend fun analyze(
        ocrText: String?,
        productInfo: ProductInfo?,
        profile: UserProfileEntity?,
        purineFoods: List<PurineFoodEntity>,
        purineAliases: List<PurineAliasEntity> = emptyList(),
        additiveCatalog: List<SemaphoreAdditive> = emptyList()
    ): FullAnalysis {
        // La tabla nutricional de la etiqueta, leida por el OCR, se usa con las
        // mismas claves que Open Food Facts: asi las reglas de limites diarios,
        // sal/sodio y grasas saturadas se disparan igual en OCR y en codigo de
        // barras, en vez de quedarse sin datos.
        val ocrNutriments = extraerNutrientesDeOcr(ocrText)
        val nutriments = productInfo?.nutrimentsPer100g?.takeIf { it.isNotEmpty() } ?: ocrNutriments

        val carbs = productInfo?.nutrimentsPer100g?.get("carbohydrates")
            ?: ocrNutriments["carbohydrates"]
        val sugars = productInfo?.nutrimentsPer100g?.get("sugars")
            ?: ocrNutriments["sugars"]
        val fiber = productInfo?.nutrimentsPer100g?.get("fiber")
            ?: ocrNutriments["fiber"]

        val glucose = GlucoseEngine.analyze(carbs, sugars, fiber, profile)

        val ingredientsList = mutableListOf<String>()
        productInfo?.ingredientsText?.let { text ->
            ingredientsList.addAll(text.split(",", ";").map { it.trim() })
        }
        if (ocrText != null && ingredientsList.isEmpty()) {
            val ocrIngredients = extractIngredientsFromOcr(ocrText)
            ingredientsList.addAll(ocrIngredients)
        }

        val uricAcid = PurineEngine.analyze(ingredientsList, purineFoods, purineAliases, profile)

        val productText = buildString {
            productInfo?.productName?.let { append("$it ") }
            productInfo?.ingredientsText?.let { append("$it ") }
            productInfo?.categories?.let { append("$it ") }
            ocrText?.let { append("$it ") }
        }

        val restrictions = RestrictionsEngine.analyze(
            productText = productText,
            nutriments = nutriments,
            nutriscore = productInfo?.nutriscoreGrade ?: extraerNutriScoreDeOcr(ocrText),
            additivesTags = productInfo?.additivesTags ?: emptyList(),
            restrictions = profile,
            additiveCatalog = additiveCatalog
        )

        val overallLabel = when {
            glucose.label == "ALTO" || uricAcid.label == "ALTO" || restrictions.hasDanger -> "REVISAR"
            glucose.label == "PRECAUCION" || uricAcid.label == "PRECAUCION" || restrictions.hasWarning -> "REVISAR"
            glucose.label == "SIN DATOS" || uricAcid.label == "SIN DATOS" -> "SIN DATOS"
            else -> "SIN ALERTAS"
        }

        val overallReason = buildString {
            append("Glucosa: ${glucose.label}. ")
            append("Acido urico: ${uricAcid.label}. ")
            append(restrictions.summary)
        }

        val recommendation = RecommendationEngine.evaluate(
            glucoseLabel = glucose.label,
            uricAcidLabel = uricAcid.label,
            hasDanger = restrictions.hasDanger,
            hasWarning = restrictions.hasWarning,
            profile = profile,
            nutriments = nutriments,
            restrictionIssues = restrictions.issues
        )

        val scannedWith = if (productInfo != null && productInfo.found) "CODIGO DE BARRAS" else "OCR"

        return FullAnalysis(
            glucose = glucose,
            uricAcid = uricAcid,
            restrictions = restrictions,
            recommendation = recommendation,
            overallLabel = overallLabel,
            overallReason = overallReason,
            scannedWith = scannedWith,
            timestamp = System.currentTimeMillis()
        )
    }

    private data class CampoOcr(val clave: String, val patron: String)

    /**
     * Etiquetas de la tabla nutricional, en el orden en que se buscan: primero
     * las especificas, para que "grasas" no capture el valor de "grasas
     * saturadas" ni "azucares" el de "de los cuales azucares".
     *
     * El patron es una expresion regular sin envolver: se le aplican los limites
     * de palabra antes y despues.
     */
    private val camposOcr = listOf(
        CampoOcr("saturated-fat", "de las cuales grasas saturadas|de las cuales saturadas|grasas saturadas"),
        CampoOcr("trans-fat", "grasas trans|acidos grasos trans"),
        CampoOcr(
            "fat",
            "grasas totales|lipidos(?: totales)?|grasas(?! (?:saturad|trans|mono|poli))"
        ),
        CampoOcr("sugars", "de los cuales azucares|azucares totales|azucares"),
        CampoOcr("carbohydrates", "hidratos de carbono|carbohidratos|hidratos"),
        CampoOcr("fiber", "fibra alimentaria|fibra"),
        CampoOcr("proteins", "proteinas totales|proteinas|proteina"),
        CampoOcr("salt", "sal"),
        CampoOcr("sodium", "sodio"),
        CampoOcr("energy-kcal", "valor energetico|valor energetica|energia alimentaria|energia")
    )

    /**
     * Tabla nutricional leida en la etiqueta por el OCR.
     *
     * Devuelve las mismas claves que Open Food Facts para que el resto del motor
     * no tenga que distinguir el origen de los datos. Unidades: gramos, salvo
     * sodio, que se guarda en miligramos (es como esta expresado el limite
     * diario), y energia, en kcal.
     *
     * Solo se acepta un valor si entre la etiqueta y el numero no hay letras:
     * evita que la "sal" de la lista de ingredientes arrastre un numero que no
     * le corresponde.
     */
    fun extraerNutrientesDeOcr(texto: String?): Map<String, Double> {
        if (texto.isNullOrBlank()) return emptyMap()
        val normalizado = normalizar(texto)
        val resultado = mutableMapOf<String, Double>()

        for (campo in camposOcr) {
            if (campo.clave in resultado) continue
            val patron = Regex("(?<![a-z])(?:${campo.patron})(?![a-z])")
            for (etiqueta in patron.findAll(normalizado)) {
                val desde = etiqueta.range.last + 1
                if (desde >= normalizado.length) continue
                val cola = normalizado.substring(desde, minOf(normalizado.length, desde + 30))
                val numero = Regex("""(\d+(?:\.\d+)?)""").find(cola) ?: continue
                if (cola.substring(0, numero.range.first).any { it in 'a'..'z' }) continue
                val valor = numero.groupValues[1].toDoubleOrNull() ?: continue
                val despues = cola.substring(numero.range.last + 1)
                val unidad = Regex("""^\s*(mg|kj|kcal|g)(?![a-z])""")
                    .find(despues)?.groupValues?.get(1) ?: ""
                val convertido = convertirUnidad(campo.clave, valor, unidad) ?: continue
                resultado[campo.clave] = convertido
                break
            }
        }
        return resultado
    }

    /**
     * Sodio y energia exigen unidad explicita: sin ella se descarta el dato
     * antes que arriesgar una recomendacion sobre un numero mal leido. El resto
     * de claves se expresan en gramos, que es como vienen etiquetadas.
     */
    private fun convertirUnidad(clave: String, valor: Double, unidad: String): Double? =
        when (clave) {
            "sodium" -> when (unidad) {
                "g" -> valor * 1000.0
                "mg" -> valor
                else -> null
            }
            "energy-kcal" -> when (unidad) {
                "kj" -> valor / 4.184
                "kcal" -> valor
                else -> null
            }
            else -> if (unidad == "mg") valor / 1000.0 else valor
        }

    private fun normalizar(texto: String): String = texto
        .lowercase()
        .replace(",", ".")
        .replace("á", "a").replace("é", "e").replace("í", "i")
        .replace("ó", "o").replace("ú", "u").replace("ü", "u")

    /**
     * Letra del Nutri-Score si la etiqueta la muestra junto al logo.
     *
     * Es conservadora a proposito: solo acepta una letra A-E aislada muy cerca
     * del texto "Nutri-Score". Una lectura vaga vale menos que un aviso de
     * Nutri-Score D/E disparado por error.
     */
    fun extraerNutriScoreDeOcr(texto: String?): String? {
        if (texto.isNullOrBlank()) return null
        val token = Regex("""nutri[\s-]?score""", RegexOption.IGNORE_CASE)
        val letraAislada = Regex("""(?<![A-Za-z0-9])([A-E])(?![A-Za-z0-9])""")
        for (marca in token.findAll(texto)) {
            val desde = (marca.range.first - 5).coerceAtLeast(0)
            val hasta = (marca.range.last + 5).coerceAtMost(texto.length - 1)
            val ventana = texto.substring(desde, hasta + 1)
            letraAislada.find(ventana)?.let { return it.groupValues[1] }
        }
        return null
    }

    private fun extractIngredientsFromOcr(text: String): List<String> {
        val lower = text.lowercase()
        val markers = listOf("ingredientes:", "ingredientes :", "成分:", "配料:")
        var startIdx = -1

        for (marker in markers) {
            val idx = lower.indexOf(marker)
            if (idx >= 0) {
                startIdx = idx + marker.length
                break
            }
        }

        if (startIdx < 0) return emptyList()

        val section = text.substring(startIdx, minOf(startIdx + 1000, text.length))
        val parts = section.split(",", ";", ".").map { it.trim() }.filter { it.length in 2..50 }
        return parts
    }
}

data class ProductInfo(
    val barcode: String,
    val found: Boolean,
    val productName: String?,
    val brands: String?,
    val nutriscoreGrade: String?,
    val ingredientsText: String?,
    val nutrimentsPer100g: Map<String, Double>,
    val imageUrl: String?,
    val categories: String? = null,
    val additivesTags: List<String> = emptyList(),
    /** Ultima edicion del producto en Open Food Facts, en milisegundos. */
    val lastModified: Long? = null,
    /** Motivo por el que no se pudo obtener el producto (sin conexión, error HTTP...). */
    val error: String? = null
)