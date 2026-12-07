package com.nutricontrol.app.data

import android.content.Context
import android.util.Log
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import java.io.InputStream
import java.io.InputStreamReader

/**
 * Carga el catálogo de semáforo y acepta la importación del historial clínico.
 *
 * El asset `food_semaphore.json` que viaja con la app es un **catálogo neutro**:
 * no contiene analíticas ni rasgos de ninguna persona. Cualquiera puede instalar
 * la aplicación sin recibir datos de otro.
 *
 * El historial clínico se importa a parte, con el archivo que genera el proyecto
 * Estudio Clínico para cada paciente. Sin él, el catálogo funciona igual pero no
 * está personalizado, y la app lo dice explícitamente en lugar de aparentar que
 * los niveles son de quien mira la pantalla.
 */
object FoodSemaphoreRepository {

    private const val TAG = "FoodSemaphore"
    private const val ASSET_NAME = "food_semaphore.json"

    /** Versión de esquema que esta versión de la app sabe interpretar. */
    const val SUPPORTED_SCHEMA_VERSION = 1

    /** Salida de diagnóstico, inyectable para pruebas JVM. */
    var logger: (String) -> Unit = { mensaje -> Log.w(TAG, mensaje) }

    @Volatile
    private var cache: FoodSemaphore? = null

    /** Catálogo neutro que viaja con la app. */
    fun load(context: Context): FoodSemaphore {
        cache?.let { return it }
        synchronized(this) {
            cache?.let { return it }
            val loaded = readAsset(context.applicationContext)
            cache = loaded
            return loaded
        }
    }

    fun invalidate() {
        cache = null
    }

    private fun readAsset(context: Context): FoodSemaphore {
        return try {
            context.assets.open(ASSET_NAME).use { stream ->
                parse(stream, estricto = true)
            }
        } catch (e: Exception) {
            logger("No se pudo cargar $ASSET_NAME: ${e.message}")
            FoodSemaphore.EMPTY
        }
    }

    /**
     * Lee un JSON desde cualquier origen: el asset o el archivo que el usuario
     * elige con el selector de documentos.
     */
    fun parse(stream: InputStream, estricto: Boolean = false): FoodSemaphore =
        InputStreamReader(stream, Charsets.UTF_8).use { reader ->
            parse(JsonParser.parseReader(reader).asJsonObject, estricto)
        }

    /**
     * Convierte el JSON en el modelo de la app, validando el esquema.
     *
     * @param estricto cuando es verdadero, un archivo que no se puede interpretar
     *   lanza excepción en lugar de degradarse.
     */
    fun parse(root: JsonObject, estricto: Boolean = false): FoodSemaphore {
        val schemaVersion = root.intOrZero("schemaVersion")
        if (schemaVersion > SUPPORTED_SCHEMA_VERSION) {
            val mensaje = "El archivo usa el esquema v$schemaVersion y esta version solo entiende " +
                "hasta v$SUPPORTED_SCHEMA_VERSION. Se ignora para no mostrar datos mal interpretados."
            if (estricto) throw IllegalStateException(mensaje)
            logger(mensaje)
            return FoodSemaphore.EMPTY
        }

        val profile = root.objectOrNull("profile")
        val traits = (profile?.arrayOrEmpty("traits") ?: emptyList()).mapNotNull { element ->
            val obj = element.asJsonObjectOrNull() ?: return@mapNotNull null
            val level = SemaphoreLevel.fromExport(obj.stringOrNull("level")) ?: return@mapNotNull null
            SemaphoreTrait(
                key = obj.stringOrNull("key").orEmpty(),
                label = obj.stringOrNull("label").orEmpty(),
                level = level,
                reason = obj.stringOrNull("reason").orEmpty()
            )
        }

        val criteria = root.arrayOrEmpty("criteria").mapNotNull { element ->
            val obj = element.asJsonObjectOrNull() ?: return@mapNotNull null
            SemaphoreCriterion(
                key = obj.stringOrNull("key").orEmpty(),
                label = obj.stringOrNull("label").orEmpty(),
                description = obj.stringOrNull("description").orEmpty(),
                trait = obj.stringOrNull("trait").orEmpty()
            )
        }

        val foods = root.arrayOrEmpty("foods").mapNotNull { element ->
            val obj = element.asJsonObjectOrNull() ?: return@mapNotNull null
            val level = SemaphoreLevel.fromExport(obj.stringOrNull("level")) ?: return@mapNotNull null
            SemaphoreFood(
                name = obj.stringOrNull("name").orEmpty(),
                group = obj.stringOrNull("group").orEmpty(),
                groupLabel = obj.stringOrNull("groupLabel").orEmpty(),
                level = level,
                criteria = obj.stringList("criteria"),
                reason = obj.stringOrNull("reason").orEmpty(),
                portion = obj.stringOrNull("portion").orEmpty(),
                alternatives = obj.stringOrNull("alternatives").orEmpty(),
                allergens = obj.stringList("allergens"),
                keywords = obj.stringOrNull("keywords").orEmpty()
            )
        }

        val additives = root.arrayOrEmpty("additives").mapNotNull { element ->
            val obj = element.asJsonObjectOrNull() ?: return@mapNotNull null
            val level = SemaphoreLevel.fromExport(obj.stringOrNull("level")) ?: return@mapNotNull null
            SemaphoreAdditive(
                code = obj.stringOrNull("code").orEmpty(),
                name = obj.stringOrNull("name").orEmpty(),
                type = obj.stringOrNull("type").orEmpty(),
                typeLabel = obj.stringOrNull("typeLabel").orEmpty(),
                level = level,
                criteria = obj.stringList("criteria"),
                reason = obj.stringOrNull("reason").orEmpty(),
                usage = obj.stringOrNull("usage").orEmpty()
            )
        }

        return FoodSemaphore(
            schemaVersion = schemaVersion,
            generatedAt = root.stringOrNull("generatedAt").orEmpty(),
            source = root.stringOrNull("source").orEmpty(),
            disclaimer = root.stringOrNull("disclaimer").orEmpty(),
            personalizado = root.booleanOrFalse("personalizado"),
            profileSummary = profile?.stringOrNull("summary").orEmpty(),
            activeTraitKeys = profile?.stringList("activeKeys").orEmpty(),
            traits = traits,
            criteria = criteria,
            foods = foods,
            additives = additives
        )
    }

    /**
     * Valida un archivo que el usuario quiere importar como historial clínico.
     *
     * Debe ser un perfil personal: si alguien elige por error el catálogo neutro,
     * el resultado sería exactamente el mismo que ya tiene, así que se avisa en
     * lugar de aceptarlo silenciosamente.
     */
    fun parseHistorial(stream: InputStream): Result<FoodSemaphore> = runCatching {
        val datos = parse(stream, estricto = true)
        require(!datos.isEmpty) { "El archivo no contiene alimentos ni aditivos." }
        require(datos.personalizado) {
            "Ese archivo es el catalogo base, no un historial clinico personalizado. " +
                "Importa el archivo perfil_personal.json generado para tu propio estudio."
        }
        datos
    }
}
