package com.nutricontrol.app.data

/**
 * Sugerencias que llegan del proyecto Estudio Clínico para rellenar el perfil.
 *
 * No son diagnósticos: describen lo que muestran las analíticas para que el
 * usuario las revise y decida si las añade. La importación nunca es automática.
 */
data class ClinicalProfileSuggestions(
    val schemaVersion: Int,
    val generatedAt: String,
    val source: String,
    val profileSummary: String,
    val desde: String,
    val hasta: String,
    val condiciones: List<SuggestedCondition>,
    val alimentosEnRojo: List<SuggestedItem>,
    val aditivosEnRojo: List<SuggestedItem>,
    val alergenos: List<SuggestedAllergen>,
    val avisoImportacion: String
) {
    val isEmpty: Boolean
        get() = condiciones.isEmpty() && alimentosEnRojo.isEmpty() &&
            aditivosEnRojo.isEmpty() && alergenos.isEmpty()

    companion object {
        val EMPTY = ClinicalProfileSuggestions(
            schemaVersion = 0,
            generatedAt = "",
            source = "",
            profileSummary = "",
            desde = "",
            hasta = "",
            condiciones = emptyList(),
            alimentosEnRojo = emptyList(),
            aditivosEnRojo = emptyList(),
            alergenos = emptyList(),
            avisoImportacion = ""
        )
    }
}

/**
 * Condición sugerida a partir de un rasgo clínico.
 *
 * @param enumKey clave de [MedicalCondition] cuando existe equivalente; vacía si
 *   la condición debe entrar como texto personalizado.
 */
data class SuggestedCondition(
    val id: String,
    val etiqueta: String,
    val nivel: SemaphoreLevel,
    val enumKey: String,
    val detalle: String,
    val nota: String
) {
    /** Condición del enum que representa, si el export la mapeó. */
    val condicion: MedicalCondition?
        get() = MedicalCondition.entries.firstOrNull { it.name == enumKey }
}

/** Alimento o aditivo que el semáforo sitúa en "evitar". */
data class SuggestedItem(
    val id: String,
    val titulo: String,
    val grupo: String,
    val motivo: String,
    val claves: String = ""
)

/** Alérgeno detectado entre los alimentos en rojo. */
data class SuggestedAllergen(
    val id: String,
    val nombre: String,
    val motivo: String
)

/**
 * Una entrada del semáforo tal como la ve el usuario: la del asset, o una propia.
 *
 * @param ref clave estable para operar sobre ella ([SemaphoreOverrideEntity])
 * @param oculto verdadero si el usuario la retiró de su lista
 * @param propio verdadero si la añadió el usuario (no viene del asset)
 */
data class SemaphoreEntry(
    val ref: String,
    val tipo: String,
    val titulo: String,
    val etiquetaGrupo: String,
    val nivel: SemaphoreLevel,
    val motivo: String,
    val detalle: String,
    val detalleEtiqueta: String,
    val alternativas: String,
    val alergenos: List<String>,
    val criterios: List<String>,
    val oculto: Boolean = false,
    val propio: Boolean = false
) {
    val esAlimento: Boolean get() = tipo == SemaphoreOverrideEntity.TIPO_ALIMENTO
}

/**
 * Semáforo resuelto: el asset del Estudio Clínico con los ajustes locales ya
 * aplicados. Es lo que consume la interfaz.
 */
data class ResolvedSemaphore(
    val base: FoodSemaphore,
    val entradas: List<SemaphoreEntry>,
    val ocultos: List<SemaphoreEntry>
) {
    val visibles: List<SemaphoreEntry> get() = entradas

    fun porNivel(level: SemaphoreLevel): List<SemaphoreEntry> =
        entradas.filter { it.nivel == level }

    fun alimentos(level: SemaphoreLevel): List<SemaphoreEntry> =
        porNivel(level).filter { it.esAlimento }

    fun aditivos(level: SemaphoreLevel): List<SemaphoreEntry> =
        porNivel(level).filter { !it.esAlimento }

    fun cuenta(level: SemaphoreLevel): Int = porNivel(level).size

    val ajustesLocales: Int get() = ocultos.size + entradas.count { it.propio }

    companion object {
        val EMPTY = ResolvedSemaphore(FoodSemaphore.EMPTY, emptyList(), emptyList())
    }
}
