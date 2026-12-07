package com.nutricontrol.app.data

/**
 * Catálogo único de aditivos, colorantes y edulcorantes de la aplicación.
 *
 * Antes había dos listas que se contradecían: una fija en Kotlin y otra en el
 * asset del Estudio Clínico. Ahora la única fuente es `food_semaphore.json`, que
 * llega valorado a partir de las analíticas reales. Esta fachada existe para que
 * el motor de reglas y las pantallas no tengan que conocer el repositorio.
 */
object AdditiveCatalog {

    /** Lista completa, tal como la exporta el estudio. */
    fun all(context: android.content.Context): List<SemaphoreAdditive> =
        FoodSemaphoreRepository.load(context).additives

    /** Aditivo por su código E, tolerando mayúsculas y espacios. */
    fun findByCode(context: android.content.Context, code: String): SemaphoreAdditive? {
        val buscado = code.trim().uppercase()
        return all(context).firstOrNull { it.code.uppercase() == buscado }
    }

    /**
     * Aditivos cuyo código E aparece en el texto (lista de ingredientes o etiqueta).
     *
     * Se busca cada aditivo del catálogo en lugar de extraer códigos del texto:
     * así no importa cómo esté escrito el producto y solo se detectan aditivos
     * que el estudio tiene valorados.
     */
    fun findENumbersInText(context: android.content.Context, text: String?): List<SemaphoreAdditive> =
        com.nutricontrol.app.data.ENumberMatcher.encontrar(text, all(context))
}
