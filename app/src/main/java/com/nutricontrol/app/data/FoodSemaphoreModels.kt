package com.nutricontrol.app.data

/**
 * Nivel del semáforo de alimentos y aditivos.
 *
 *   SAFE     -> verde: consumo recomendado, no agrava ningún rasgo del perfil.
 *   MODERATE -> amarillo: consumo restringido (frecuencia, cantidad o forma).
 *   AVOID    -> rojo: evitar, porque agrava un rasgo ya alterado.
 *
 * Se mantienen los nombres SAFE/MODERATE/AVOID para no romper la escala que ya
 * usa el resto de la aplicación. El catálogo de aditivos que usa este nivel es
 * [AdditiveCatalog], alimentado por el asset del Estudio Clínico.
 */
enum class SemaphoreLevel(val label: String, val shortLabel: String) {
    SAFE("Recomendado", "Verde"),
    MODERATE("Restringir", "Amarillo"),
    AVOID("Evitar", "Rojo");

    companion object {
        /** Convierte el nivel exportado por el Estudio Clínico, tolerando nulos. */
        fun fromExport(value: String?): SemaphoreLevel? = when (value?.uppercase()) {
            "SAFE", "VERDE" -> SAFE
            "MODERATE", "AMARILLO" -> MODERATE
            "AVOID", "ROJO" -> AVOID
            else -> null
        }
    }
}

/** Ficha de un alimento valorado en el semáforo. */
data class SemaphoreFood(
    val name: String,
    val group: String,
    val groupLabel: String,
    val level: SemaphoreLevel,
    val criteria: List<String>,
    val reason: String,
    val portion: String,
    val alternatives: String,
    val allergens: List<String>,
    val keywords: String
)

/** Ficha de un aditivo, colorante o edulcorante valorado en el semáforo. */
data class SemaphoreAdditive(
    val code: String,
    val name: String,
    val type: String,
    val typeLabel: String,
    val level: SemaphoreLevel,
    val criteria: List<String>,
    val reason: String,
    val usage: String
)

/** Rasgo clínico que justifica el semáforo, tal como lo exporta el Estudio Clínico. */
data class SemaphoreTrait(
    val key: String,
    val label: String,
    val level: SemaphoreLevel,
    val reason: String
)

/** Criterio que explica por qué un alimento o aditivo está en un nivel. */
data class SemaphoreCriterion(
    val key: String,
    val label: String,
    val description: String,
    val trait: String
)

/**
 * Catálogo de alimentos, aditivos, colorantes y edulcorantes.
 *
 * Se carga del asset `food_semaphore.json`, que **no contiene datos de ningún
 * paciente**. Si el usuario importa su historial clínico, [personalizado] pasa a
 * verdadero y [traits] describe sus rasgos; si no, el catálogo se muestra con sus
 * niveles tal como viene y sin atribuirlos a nadie.
 */
data class FoodSemaphore(
    val schemaVersion: Int,
    val generatedAt: String,
    val source: String,
    val disclaimer: String,
    val personalizado: Boolean,
    val profileSummary: String,
    val activeTraitKeys: List<String>,
    val traits: List<SemaphoreTrait>,
    val criteria: List<SemaphoreCriterion>,
    val foods: List<SemaphoreFood>,
    val additives: List<SemaphoreAdditive>
) {
    val isEmpty: Boolean get() = foods.isEmpty() && additives.isEmpty()

    fun foodsByLevel(level: SemaphoreLevel): List<SemaphoreFood> = foods.filter { it.level == level }

    fun additivesByLevel(level: SemaphoreLevel): List<SemaphoreAdditive> =
        additives.filter { it.level == level }

    fun countFoods(level: SemaphoreLevel): Int = foods.count { it.level == level }

    fun countAdditives(level: SemaphoreLevel): Int = additives.count { it.level == level }

    fun findAdditiveByCode(code: String): SemaphoreAdditive? =
        additives.firstOrNull { it.code.equals(code, ignoreCase = true) }

    /** Criterios que explican el nivel de una ficha, con su descripción. */
    fun describeCriteria(keys: List<String>): List<SemaphoreCriterion> =
        keys.mapNotNull { key -> criteria.firstOrNull { it.key == key } }

    /** Nivel del semáforo de un aditivo detectado por su código E. */
    fun levelForAdditiveCode(code: String): SemaphoreLevel? = findAdditiveByCode(code)?.level

    companion object {
        val EMPTY = FoodSemaphore(
            schemaVersion = 0,
            generatedAt = "",
            source = "",
            disclaimer = "",
            personalizado = false,
            profileSummary = "",
            activeTraitKeys = emptyList(),
            traits = emptyList(),
            criteria = emptyList(),
            foods = emptyList(),
            additives = emptyList()
        )
    }
}
