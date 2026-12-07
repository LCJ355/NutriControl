package com.nutricontrol.app.data

import android.util.Log
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import java.io.InputStream
import java.io.InputStreamReader

/**
 * Lee las sugerencias que acompañan al historial clínico importado.
 *
 * El archivo lo genera el proyecto Estudio Clínico para cada paciente. De él se
 * extraen dos bloques que la app ofrece al usuario para que los confirme:
 *
 *   condiciones   -> "enfermedades conocidas" detectadas en las analíticas
 *   restricciones -> alimentos, aditivos y alérgenos que el semáforo sitúa en rojo
 *
 * **Nada de esto existe hasta que el usuario importa su propio historial.** La app
 * no trae datos clínicos de nadie, y tampoco los aplica sola: cada sugerencia se
 * marca y se confirma a mano.
 */
object ClinicalProfileRepository {

    private const val TAG = "ClinicalProfile"

    /** Salida de diagnóstico, inyectable para pruebas JVM. */
    var logger: (String) -> Unit = { mensaje -> Log.w(TAG, mensaje) }

    /** Lee el objeto JSON del historial importado. */
    fun parse(stream: InputStream): ClinicalProfileSuggestions =
        InputStreamReader(stream, Charsets.UTF_8).use { reader ->
            parse(JsonParser.parseReader(reader).asJsonObject)
        }

    /** Convierte el JSON del historial en las sugerencias que muestra la app. */
    fun parse(root: JsonObject): ClinicalProfileSuggestions {
        val schemaVersion = root.intOrZero("schemaVersion")
        if (schemaVersion > FoodSemaphoreRepository.SUPPORTED_SCHEMA_VERSION) {
            logger(
                "El historial usa el esquema v$schemaVersion y esta version solo entiende " +
                    "hasta v${FoodSemaphoreRepository.SUPPORTED_SCHEMA_VERSION}."
            )
            return ClinicalProfileSuggestions.EMPTY
        }

        val condiciones = root.arrayOrEmpty("condiciones").mapNotNull { element ->
            val obj = element.asJsonObjectOrNull() ?: return@mapNotNull null
            val nivel = SemaphoreLevel.fromExport(obj.stringOrNull("nivel")) ?: SemaphoreLevel.MODERATE
            val etiqueta = obj.stringOrNull("etiqueta")?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            SuggestedCondition(
                id = obj.stringOrNull("id").orEmpty(),
                etiqueta = etiqueta,
                nivel = nivel,
                enumKey = obj.stringOrNull("enumKey").orEmpty(),
                detalle = obj.stringOrNull("detalle").orEmpty(),
                nota = obj.stringOrNull("nota").orEmpty()
            )
        }

        val restricciones = root.objectOrNull("restricciones")

        val alimentos = (restricciones?.arrayOrEmpty("alimentos") ?: emptyList()).mapNotNull { element ->
            val obj = element.asJsonObjectOrNull() ?: return@mapNotNull null
            val nombre = obj.stringOrNull("nombre")?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            SuggestedItem(
                id = "alimento-$nombre",
                titulo = nombre,
                grupo = obj.stringOrNull("grupo").orEmpty(),
                motivo = obj.stringOrNull("motivo").orEmpty(),
                claves = obj.stringOrNull("claves").orEmpty()
            )
        }

        val aditivos = (restricciones?.arrayOrEmpty("aditivos") ?: emptyList()).mapNotNull { element ->
            val obj = element.asJsonObjectOrNull() ?: return@mapNotNull null
            val codigo = obj.stringOrNull("codigo")?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            SuggestedItem(
                id = "aditivo-$codigo",
                titulo = codigo,
                grupo = obj.stringOrNull("tipo").orEmpty(),
                motivo = obj.stringOrNull("motivo").orEmpty()
            )
        }

        val alergenos = (restricciones?.stringList("alergenos") ?: emptyList()).map { id ->
            SuggestedAllergen(
                id = id,
                nombre = AllergenData.all.firstOrNull { it.id == id }?.name ?: id,
                motivo = "Aparece entre los alimentos que el semaforo situa en evitar."
            )
        }

        val periodo = root.objectOrNull("periodo")
        val profile = root.objectOrNull("profile")

        return ClinicalProfileSuggestions(
            schemaVersion = schemaVersion,
            generatedAt = root.stringOrNull("generatedAt").orEmpty(),
            source = root.stringOrNull("source").orEmpty(),
            profileSummary = profile?.stringOrNull("summary").orEmpty(),
            desde = periodo?.stringOrNull("desde").orEmpty(),
            hasta = periodo?.stringOrNull("hasta").orEmpty(),
            condiciones = condiciones,
            alimentosEnRojo = alimentos,
            aditivosEnRojo = aditivos,
            alergenos = alergenos,
            avisoImportacion = root.stringOrNull("avisoImportacion").orEmpty().ifBlank {
                "Estas sugerencias salen de tus analiticas, no de un diagnostico. " +
                    "Revisalas y anade solo las que tu medico haya confirmado."
            }
        )
    }
}
