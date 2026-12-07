package com.nutricontrol.app.data

import com.google.gson.JsonElement
import com.google.gson.JsonObject

/**
 * Lectura defensiva de los JSON que exporta el proyecto Estudio Clínico.
 *
 * Un asset incompleto, con un campo ausente o con un tipo inesperado no debe
 * tumbar la pantalla: cada accesor devuelve `null` o una lista vacía en lugar de
 * lanzar una excepción. Un asset que no se puede interpretar sí falla de forma
 * visible, pero eso se decide en cada repositorio con el parámetro `estricto`.
 */

internal fun JsonObject.stringOrNull(key: String): String? {
    val element = get(key) ?: return null
    return if (!element.isJsonNull) element.getAsString() else null
}

internal fun JsonObject.intOrZero(key: String): Int {
    val element = get(key) ?: return 0
    return if (element.isJsonPrimitive) element.getAsInt() else 0
}

/** `false` si la clave falta o no es un booleano, para no romper con assets antiguos. */
internal fun JsonObject.booleanOrFalse(key: String): Boolean {
    val element = get(key) ?: return false
    return if (element.isJsonPrimitive) element.asBoolean else false
}

internal fun JsonObject.objectOrNull(key: String): JsonObject? {
    val element = get(key) ?: return null
    return if (element.isJsonObject) element.getAsJsonObject() else null
}

internal fun JsonObject.arrayOrEmpty(key: String): List<JsonElement> {
    val element = get(key) ?: return emptyList()
    return if (element.isJsonArray) element.getAsJsonArray().toList() else emptyList()
}

internal fun JsonElement.asJsonObjectOrNull(): JsonObject? =
    if (isJsonObject) getAsJsonObject() else null

internal fun JsonObject.stringList(key: String): List<String> =
    arrayOrEmpty(key).mapNotNull { if (it.isJsonPrimitive) it.getAsString() else null }
