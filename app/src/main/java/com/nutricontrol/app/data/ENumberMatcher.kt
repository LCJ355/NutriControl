package com.nutricontrol.app.data

/**
 * Coincidencia de códigos E en el texto de una etiqueta.
 *
 * Es lógica pura, sin Android, para poder comprobarse en pruebas JVM: la usa
 * [AdditiveCatalog] y también el motor de restricciones, de modo que ambos
 * detectan exactamente lo mismo.
 *
 * Estrategia: primero se extraen del texto los tokens que parecen un código E
 * (`E102`, `E 102`, `E-102`, `E150d`, `E472e`) y después se comparan con el
 * catálogo. Extraer en lugar de buscar cada código evita el error de pegar un
 * código a la palabra anterior al quitar separadores: "COLORANTE E 102" debe dar
 * el token `E102`, no `EE102`.
 */
object ENumberMatcher {

    /**
     * Token de código E: la letra E seguida, opcionalmente, de un espacio o guion
     * y de dígitos, más un sufijo de letra opcional (la variante del aditivo).
     */
    private val TOKEN_E = Regex("""\bE[\s\-]?\d{3,4}[a-zA-Z]?""", RegexOption.IGNORE_CASE)

    /** Extrae los códigos E presentes en un texto, normalizados a mayúsculas y sin separadores. */
    fun extraerCodigos(texto: String?): List<String> {
        if (texto.isNullOrBlank()) return emptyList()
        return TOKEN_E.findAll(texto)
            .map { normalizarCodigo(it.value) }
            .toList()
    }

    /** Normaliza un código: sin espacios ni guiones y en mayúsculas. */
    fun normalizarCodigo(codigo: String): String =
        codigo.uppercase().replace(" ", "").replace("-", "").replace('\u00A0', ' ').trim()

    /**
     * Verdadero si [codigo] aparece como token en [textoOriginal].
     *
     * - `E102` NO casa dentro de `E1020` (el token extraído sería `E1020`).
     * - `E150` SÍ casa en `E150d`: el sufijo de letra concreta la variante, así que
     *   la entrada genérica del catálogo también queda cubierta. A la inversa,
     *   `E150d` no casa en un texto que solo diga `E150`.
     */
    fun contiene(textoOriginal: String, codigo: String): Boolean =
        coincide(normalizarCodigo(codigo), extraerCodigos(textoOriginal))

    /** Códigos del catálogo que aparecen en el texto, en el orden del catálogo. */
    fun encontrar(texto: String?, catalogo: List<SemaphoreAdditive>): List<SemaphoreAdditive> {
        if (texto.isNullOrBlank()) return emptyList()
        val tokens = extraerCodigos(texto)
        if (tokens.isEmpty()) return emptyList()
        return catalogo.filter { coincide(normalizarCodigo(it.code), tokens) }
    }

    /**
     * Un token cubre el código si es idéntico, o si añade una única letra final
     * (la variante: `E150d` cubre `E150`).
     */
    private fun coincide(codigo: String, tokens: List<String>): Boolean =
        tokens.any { token ->
            token == codigo ||
                (token.length == codigo.length + 1 &&
                    token.startsWith(codigo) &&
                    token.last().isLetter())
        }
}
