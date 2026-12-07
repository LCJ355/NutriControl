package com.nutricontrol.app.data

/**
 * Aplica los ajustes locales sobre el semáforo que exporta el Estudio Clínico.
 *
 * El asset es la valoración clínica y no se modifica nunca desde la app. Lo que
 * el usuario decide se guarda aparte, en `semaphore_overrides`, y se resuelve
 * aquí. Así se puede distinguir en todo momento qué viene del estudio y qué es
 * una decisión propia, y cualquier ajuste se puede deshacer.
 */
object SemaphoreResolver {

    /** Semáforo del estudio con los ajustes locales ya aplicados. */
    fun resolver(base: FoodSemaphore, overrides: List<SemaphoreOverrideEntity>): ResolvedSemaphore {
        if (base.isEmpty && overrides.isEmpty()) return ResolvedSemaphore.EMPTY

        val ocultos = overrides
            .filter { it.accion == SemaphoreOverrideEntity.ACCION_OCULTO }
            .map { it.ref }
            .toSet()

        val baseEntradas = base.foods.map { it.aEntrada() } + base.additives.map { it.aEntrada() }
        val propias = overrides
            .filter { it.accion == SemaphoreOverrideEntity.ACCION_ANADIDO }
            .mapNotNull { it.aEntrada() }

        // Una entrada propia no puede repetir una del estudio sin sustituirla.
        val refsPropias = propias.map { it.ref }.toSet()
        val conservadas = baseEntradas.filter { it.ref !in refsPropias }

        val visibles = conservadas.filter { it.ref !in ocultos }
        val retiradas = conservadas.filter { it.ref in ocultos }

        return ResolvedSemaphore(
            base = base,
            entradas = ordenar(visibles + propias),
            ocultos = ordenar(retiradas)
        )
    }

    /** Ordena por nivel y luego por grupo, manteniendo el alfabético dentro del grupo. */
    private fun ordenar(entradas: List<SemaphoreEntry>): List<SemaphoreEntry> =
        entradas.sortedWith(
            compareBy(
                { when (it.nivel) {
                    SemaphoreLevel.SAFE -> 0
                    SemaphoreLevel.MODERATE -> 1
                    SemaphoreLevel.AVOID -> 2
                } },
                { it.etiquetaGrupo },
                { it.titulo.lowercase() }
            )
        )

    // ── Conversión asset -> entrada ──────────────────────────────────────────

    private fun SemaphoreFood.aEntrada(): SemaphoreEntry = SemaphoreEntry(
        ref = SemaphoreOverrideEntity.refAlimento(name),
        tipo = SemaphoreOverrideEntity.TIPO_ALIMENTO,
        titulo = name,
        etiquetaGrupo = groupLabel,
        nivel = level,
        motivo = reason,
        detalle = portion,
        detalleEtiqueta = "Cantidad",
        alternativas = alternatives,
        alergenos = allergens,
        criterios = criteria
    )

    private fun SemaphoreAdditive.aEntrada(): SemaphoreEntry = SemaphoreEntry(
        ref = SemaphoreOverrideEntity.refAditivo(code),
        tipo = SemaphoreOverrideEntity.TIPO_ADITIVO,
        titulo = "$code · $name",
        etiquetaGrupo = typeLabel,
        nivel = level,
        motivo = reason,
        detalle = usage,
        detalleEtiqueta = "Donde aparece",
        alternativas = "",
        alergenos = emptyList(),
        criterios = criteria
    )

    // ── Conversión ajuste local -> entrada ───────────────────────────────────

    private fun SemaphoreOverrideEntity.aEntrada(): SemaphoreEntry? {
        if (accion != SemaphoreOverrideEntity.ACCION_ANADIDO) return null
        val nivelResuelto = SemaphoreLevel.fromExport(nivel) ?: SemaphoreLevel.MODERATE
        val esAlimento = tipo == SemaphoreOverrideEntity.TIPO_ALIMENTO
        // Se conserva el nombre tal como lo escribio el usuario; la referencia
        // (en minusculas, para poder comparar) solo sirve como clave.
        val visible = etiqueta.ifBlank { ref.substringAfter(':', ref) }
        return SemaphoreEntry(
            ref = ref,
            tipo = tipo,
            titulo = visible,
            etiquetaGrupo = etiquetaGrupo.ifBlank { grupo },
            nivel = nivelResuelto,
            motivo = motivo,
            detalle = detalle,
            detalleEtiqueta = if (esAlimento) "Cantidad" else "Donde aparece",
            alternativas = "",
            alergenos = emptyList(),
            criterios = emptyList(),
            propio = true
        )
    }
}
