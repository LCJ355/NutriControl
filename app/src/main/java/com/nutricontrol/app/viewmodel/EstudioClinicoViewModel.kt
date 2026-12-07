package com.nutricontrol.app.viewmodel

import android.app.Application
import android.util.Log
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.nutricontrol.app.data.ClinicalHistoryEntity
import com.nutricontrol.app.data.ClinicalProfileRepository
import com.nutricontrol.app.data.ClinicalProfileSuggestions
import com.nutricontrol.app.data.FoodSemaphore
import com.nutricontrol.app.data.FoodSemaphoreRepository
import com.nutricontrol.app.data.MedicalCondition
import com.nutricontrol.app.data.NutriControlDatabase
import com.nutricontrol.app.data.ResolvedSemaphore
import com.nutricontrol.app.data.SemaphoreLevel
import com.nutricontrol.app.data.SemaphoreOverrideEntity
import com.nutricontrol.app.data.SemaphoreResolver
import com.nutricontrol.app.data.SuggestedCondition
import com.nutricontrol.app.data.SuggestedItem
import com.nutricontrol.app.data.UserProfileEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Datos del Estudio Clínico disponibles en la app.
 *
 * @param catalogo catálogo neutro que viaja con la aplicación, sin datos de nadie
 * @param historialImportado verdadero si el usuario ha importado su historial
 * @param activo catálogo en uso: el neutro, o el importado si lo hay
 * @param resuelto catálogo activo con los ajustes locales ya aplicados
 * @param sugerencias condiciones y restricciones que se pueden importar al perfil
 */
data class EstudioClinicoUiState(
    val cargando: Boolean = true,
    val catalogo: FoodSemaphore = FoodSemaphore.EMPTY,
    val historialImportado: Boolean = false,
    val nombreArchivo: String = "",
    val importadoEl: Long = 0L,
    val activo: FoodSemaphore = FoodSemaphore.EMPTY,
    val resuelto: ResolvedSemaphore = ResolvedSemaphore.EMPTY,
    val sugerencias: ClinicalProfileSuggestions = ClinicalProfileSuggestions.EMPTY
) {
    val personalizado: Boolean get() = historialImportado
}

/**
 * Estado del proceso de importación de sugerencias al perfil.
 *
 * @param condiciones marcadas por el usuario para añadir
 * @param alimentos marcados para añadir a ingredientes prohibidos
 * @param aditivos marcados para añadir a aditivos prohibidos
 * @param alergenos marcados para añadir a alérgenos
 */
data class ImportSelection(
    val condiciones: Set<String> = emptySet(),
    val alimentos: Set<String> = emptySet(),
    val aditivos: Set<String> = emptySet(),
    val alergenos: Set<String> = emptySet()
) {
    val total: Int get() = condiciones.size + alimentos.size + aditivos.size + alergenos.size
    val vacia: Boolean get() = total == 0
}

/**
 * Gestiona el catálogo del Estudio Clínico: su carga, la importación del
 * historial clínico del usuario, la importación de sugerencias al perfil y los
 * ajustes locales sobre las entradas.
 *
 * La app arranca siempre con el catálogo neutro. El historial clínico es una
 * decisión explícita de cada usuario: sin él no hay rasgos, ni condiciones
 * sugeridas, ni personalización, y la interfaz lo dice en lugar de aparentar lo
 * contrario.
 */
class EstudioClinicoViewModel(application: Application) : AndroidViewModel(application) {

    private val TAG = "EstudioClinicoVM"
    private val db = NutriControlDatabase.getDatabase(application.applicationContext)

    private val _estado = MutableStateFlow(EstudioClinicoUiState())
    val estado: StateFlow<EstudioClinicoUiState> = _estado.asStateFlow()

    private val _seleccion = MutableStateFlow(ImportSelection())
    val seleccion: StateFlow<ImportSelection> = _seleccion.asStateFlow()

    private val _mensaje = MutableStateFlow<String?>(null)
    val mensaje: StateFlow<String?> = _mensaje.asStateFlow()

    init {
        cargar()
    }

    /** Lee el catálogo neutro, el historial importado (si lo hay) y los ajustes. */
    fun cargar() {
        viewModelScope.launch {
            try {
                val ctx = getApplication<Application>().applicationContext
                withContext(Dispatchers.IO) {
                    val catalogo = FoodSemaphoreRepository.load(ctx)
                    val historial = db.clinicalHistoryDao().get()
                    val overrides = db.semaphoreOverrideDao().getAll()

                    val importado = historial?.let { leerHistorial(it.json) }
                    val activo = importado ?: catalogo
                    val sugerencias = historial?.let { leerSugerencias(it.json) }
                        ?: ClinicalProfileSuggestions.EMPTY

                    _estado.value = EstudioClinicoUiState(
                        cargando = false,
                        catalogo = catalogo,
                        historialImportado = importado != null,
                        nombreArchivo = historial?.nombreArchivo.orEmpty(),
                        importadoEl = historial?.importado ?: 0L,
                        activo = activo,
                        resuelto = SemaphoreResolver.resolver(activo, overrides),
                        sugerencias = sugerencias
                    )
                }
            } catch (error: Exception) {
                Log.e(TAG, "No se pudo cargar el catálogo clínico", error)
                _estado.value = _estado.value.copy(cargando = false)
                _mensaje.value = "No se pudo cargar el catálogo clínico."
            }
        }
    }

    private fun leerHistorial(json: String): FoodSemaphore? =
        runCatching {
            FoodSemaphoreRepository.parse(
                com.google.gson.JsonParser.parseString(json).asJsonObject
            )
        }.getOrNull()?.takeIf { it.personalizado && !it.isEmpty }

    private fun leerSugerencias(json: String): ClinicalProfileSuggestions =
        runCatching {
            ClinicalProfileRepository.parse(
                com.google.gson.JsonParser.parseString(json).asJsonObject
            )
        }.getOrDefault(ClinicalProfileSuggestions.EMPTY)

    // ── Importación del historial clínico ────────────────────────────────────

    /**
     * Importa el historial clínico desde el archivo que el usuario elige.
     *
     * El archivo debe ser un perfil personal generado por el proyecto Estudio
     * Clínico. La operación es reversible: [olvidarHistorial] vuelve al catálogo
     * neutro sin tocar el perfil ni las restricciones ya guardadas.
     */
    fun importarHistorial(uri: Uri) {
        viewModelScope.launch {
            val ctx = getApplication<Application>().applicationContext
            val resultado = withContext(Dispatchers.IO) {
                runCatching {
                    val contenido = ctx.contentResolver.openInputStream(uri)
                        ?: error("No se ha podido abrir el archivo.")
                    val texto = contenido.use { it.readBytes().toString(Charsets.UTF_8) }

                    // Se valida antes de guardar: si el archivo no sirve, no se
                    // escribe nada y el usuario se queda como estaba.
                    val semaphore = FoodSemaphoreRepository.parseHistorial(
                        java.io.ByteArrayInputStream(texto.toByteArray(Charsets.UTF_8))
                    ).getOrThrow()

                    val sugerencias = ClinicalProfileRepository.parse(
                        com.google.gson.JsonParser.parseString(texto).asJsonObject
                    )
                    require(!semaphore.traits.isEmpty() || !sugerencias.condiciones.isEmpty()) {
                        "El archivo no contiene rasgos clinicos ni condiciones detectadas."
                    }

                    Triple(texto, semaphore, sugerencias)
                }
            }

            resultado.fold(
                onSuccess = { (texto, semaphore, sugerencias) ->
                    val nombre = nombreDeUri(uri)
                    withContext(Dispatchers.IO) {
                        db.clinicalHistoryDao().guardar(
                            ClinicalHistoryEntity(json = texto, nombreArchivo = nombre)
                        )
                    }
                    val overrides = withContext(Dispatchers.IO) {
                        db.semaphoreOverrideDao().getAll()
                    }
                    _estado.value = _estado.value.copy(
                        historialImportado = true,
                        nombreArchivo = nombre,
                        importadoEl = System.currentTimeMillis(),
                        activo = semaphore,
                        resuelto = SemaphoreResolver.resolver(semaphore, overrides),
                        sugerencias = sugerencias
                    )
                    _seleccion.value = ImportSelection()
                    _mensaje.value = buildString {
                        append("Historial clinico importado desde \"$nombre\".")
                        if (semaphore.traits.isNotEmpty()) {
                            append(" ${semaphore.traits.size} rasgo(s) detectados.")
                        }
                        if (sugerencias.condiciones.isNotEmpty()) {
                            append(" Ya puedes anadir las condiciones detectadas a tu perfil.")
                        }
                    }
                },
                onFailure = { error ->
                    _mensaje.value = error.message
                        ?: "No se ha podido importar el archivo."
                }
            )
        }
    }

    private fun nombreDeUri(uri: Uri): String {
        val ctx = getApplication<Application>().applicationContext
        val nombre = runCatching {
            ctx.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val idx = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                if (idx >= 0 && cursor.moveToFirst()) cursor.getString(idx) else null
            }
        }.getOrNull()
        return nombre ?: uri.lastPathSegment?.substringAfterLast('/') ?: "historial.json"
    }

    /** Olvida el historial importado y vuelve al catálogo neutro. */
    fun olvidarHistorial() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { db.clinicalHistoryDao().borrar() }
            val catalogo = _estado.value.catalogo
            val overrides = withContext(Dispatchers.IO) { db.semaphoreOverrideDao().getAll() }
            _estado.value = _estado.value.copy(
                historialImportado = false,
                nombreArchivo = "",
                importadoEl = 0L,
                activo = catalogo,
                resuelto = SemaphoreResolver.resolver(catalogo, overrides),
                sugerencias = ClinicalProfileSuggestions.EMPTY
            )
            _seleccion.value = ImportSelection()
            _mensaje.value = "Historial clinico olvidado. Se muestra el catalogo general sin personalizar."
        }
    }

    fun limpiarMensaje() {
        _mensaje.value = null
    }

    // ── Importación de sugerencias ───────────────────────────────────────────

    fun alternarCondicion(id: String) = actualizarSeleccion { seleccion ->
        seleccion.copy(condiciones = seleccion.condiciones.alternar(id))
    }

    fun alternarAlimento(id: String) = actualizarSeleccion { seleccion ->
        seleccion.copy(alimentos = seleccion.alimentos.alternar(id))
    }

    fun alternarAditivo(id: String) = actualizarSeleccion { seleccion ->
        seleccion.copy(aditivos = seleccion.aditivos.alternar(id))
    }

    fun alternarAlergeno(id: String) = actualizarSeleccion { seleccion ->
        seleccion.copy(alergenos = seleccion.alergenos.alternar(id))
    }

    fun limpiarSeleccion() {
        _seleccion.value = ImportSelection()
    }

    private fun actualizarSeleccion(transformar: (ImportSelection) -> ImportSelection) {
        _seleccion.value = transformar(_seleccion.value)
    }

    private fun Set<String>.alternar(valor: String): Set<String> =
        if (contains(valor)) this - valor else this + valor

    /**
     * Añade al perfil lo que el usuario ha marcado, lo persiste y avisa del
     * resultado. Solo toca los campos correspondientes a las casillas marcadas;
     * el resto del perfil se respeta.
     */
    fun aplicarSeleccion(perfilActual: UserProfileEntity?) {
        val perfil = perfilActual ?: UserProfileEntity()
        val marcado = _seleccion.value
        if (marcado.vacia) {
            _mensaje.value = "No has seleccionado nada que importar."
            return
        }

        val sugerencias = _estado.value.sugerencias
        val actualizado = perfil.aplicarSugerencias(sugerencias, marcado)

        viewModelScope.launch {
            try {
                db.userProfileDao().insertOrUpdate(actualizado)
                _seleccion.value = ImportSelection()
                _mensaje.value = resumenImportacion(perfil, actualizado)
            } catch (error: Exception) {
                Log.e(TAG, "No se pudieron aplicar las sugerencias", error)
                _mensaje.value = "No se pudieron añadir las sugerencias al perfil."
            }
        }
    }

    private fun resumenImportacion(antes: UserProfileEntity, despues: UserProfileEntity): String {
        val condiciones = (despues.conditions - antes.conditions.toSet()).size +
            (despues.customConditions - antes.customConditions.toSet()).size
        val ingredientes = (despues.bannedIngredients - antes.bannedIngredients.toSet()).size
        val aditivos = (despues.bannedAdditiveCodes - antes.bannedAdditiveCodes.toSet()).size
        val alergenos = (despues.selectedAllergenIds - antes.selectedAllergenIds.toSet()).size

        val partes = buildList {
            if (condiciones > 0) add("$condiciones condicion(es)")
            if (ingredientes > 0) add("$ingredientes ingrediente(s)")
            if (aditivos > 0) add("$aditivos aditivo(s)")
            if (alergenos > 0) add("$alergenos alergeno(s)")
        }
        return if (partes.isEmpty()) {
            "Ya tenias todo lo seleccionado en tu perfil."
        } else {
            "Anadido a tu perfil: ${partes.joinToString(", ")}."
        }
    }

    // ── Ajustes locales del semáforo ─────────────────────────────────────────

    /** Retira una entrada del catálogo de la lista del usuario. */
    fun ocultarEntrada(ref: String, tipo: String) {
        viewModelScope.launch {
            db.semaphoreOverrideDao().upsert(
                SemaphoreOverrideEntity(
                    ref = ref,
                    tipo = tipo,
                    accion = SemaphoreOverrideEntity.ACCION_OCULTO
                )
            )
            recargarAjustes()
        }
    }

    /** Devuelve una entrada retirada a su valor original. */
    fun restaurarEntrada(ref: String) {
        viewModelScope.launch {
            db.semaphoreOverrideDao()
                .deleteByRefAndAction(ref, SemaphoreOverrideEntity.ACCION_OCULTO)
            recargarAjustes()
        }
    }

    /**
     * Añade una entrada propia al semáforo.
     *
     * @param tipo "FOOD" o "ADDITIVE"
     * @return verdadero si se añadió; falso si faltaba el nombre o el motivo
     */
    fun anadirEntrada(
        tipo: String,
        nombre: String,
        nivel: SemaphoreLevel,
        grupo: String,
        motivo: String,
        detalle: String
    ): Boolean {
        val limpio = nombre.trim()
        if (limpio.isEmpty()) {
            _mensaje.value = "Escribe un nombre para poder anadirlo."
            return false
        }
        if (motivo.isBlank()) {
            // El motivo es obligatorio: una entrada sin justificación no es
            // auditable y el resto del catálogo sí lo está.
            _mensaje.value = "Escribe el motivo: es lo que hace verificable la valoracion."
            return false
        }

        val ref = if (tipo == SemaphoreOverrideEntity.TIPO_ALIMENTO) {
            SemaphoreOverrideEntity.refAlimento(limpio)
        } else {
            SemaphoreOverrideEntity.refAditivo(limpio)
        }

        viewModelScope.launch {
            db.semaphoreOverrideDao().upsert(
                SemaphoreOverrideEntity(
                    ref = ref,
                    tipo = tipo,
                    accion = SemaphoreOverrideEntity.ACCION_ANADIDO,
                    etiqueta = limpio,
                    nivel = nivel.name,
                    grupo = grupo,
                    etiquetaGrupo = grupo,
                    motivo = motivo.trim(),
                    detalle = detalle.trim()
                )
            )
            recargarAjustes()
        }
        return true
    }

    /** Elimina una entrada propia. */
    fun eliminarEntradaPropia(ref: String) {
        viewModelScope.launch {
            db.semaphoreOverrideDao().deleteByRef(ref)
            recargarAjustes()
        }
    }

    /** Deshace todos los ajustes locales y vuelve al catálogo original. */
    fun restablecerAjustes() {
        viewModelScope.launch {
            db.semaphoreOverrideDao().deleteAll()
            recargarAjustes()
            _mensaje.value = "Ajustes locales eliminados: se muestra el catalogo sin cambios propios."
        }
    }

    private suspend fun recargarAjustes() {
        try {
            val overrides = withContext(Dispatchers.IO) { db.semaphoreOverrideDao().getAll() }
            _estado.value = _estado.value.copy(
                resuelto = SemaphoreResolver.resolver(_estado.value.activo, overrides)
            )
        } catch (error: Exception) {
            Log.e(TAG, "No se pudieron recargar los ajustes del semáforo", error)
            _mensaje.value = "No se pudieron actualizar los ajustes del semáforo."
        }
    }
}

// ── Traducción de sugerencias a campos del perfil ────────────────────────────

/**
 * Vuelca en el perfil solo lo que el usuario haya marcado.
 *
 * Las condiciones con `enumKey` van a la lista de condiciones médicas; el resto
 * entran como condiciones personalizadas, que el usuario puede editar o borrar
 * después. Los alimentos en rojo se convierten en ingredientes prohibidos y los
 * aditivos en rojo, en códigos de aditivo prohibido.
 */
internal fun UserProfileEntity.aplicarSugerencias(
    sugerencias: ClinicalProfileSuggestions,
    marcado: ImportSelection
): UserProfileEntity {
    val condicionesEnum = conditions.toMutableList()
    val condicionesPropias = customConditions.toMutableList()

    sugerencias.condiciones
        .filter { it.id in marcado.condiciones }
        .forEach { sugerida -> anadirCondicion(sugerida, condicionesEnum, condicionesPropias) }

    val ingredientes = bannedIngredients.toMutableList()
    sugerencias.alimentosEnRojo
        .filter { it.id in marcado.alimentos }
        .forEach { if (it.titulo !in ingredientes) ingredientes.add(it.titulo) }

    val aditivos = bannedAdditiveCodes.toMutableList()
    sugerencias.aditivosEnRojo
        .filter { it.id in marcado.aditivos }
        .forEach { if (it.titulo !in aditivos) aditivos.add(it.titulo) }

    val alergenos = selectedAllergenIds.toMutableList()
    sugerencias.alergenos
        .filter { it.id in marcado.alergenos }
        .forEach { if (it.id !in alergenos) alergenos.add(it.id) }

    // Un perfil sin condiciones no debe quedarse en NINGUNO si el usuario acaba
    // de añadir una condición real.
    val finales = if (condicionesEnum.any { it != MedicalCondition.NINGUNO }) {
        condicionesEnum.filter { it != MedicalCondition.NINGUNO }
    } else {
        condicionesEnum
    }

    return copy(
        conditions = finales,
        customConditions = condicionesPropias,
        bannedIngredients = ingredientes,
        bannedAdditiveCodes = aditivos,
        selectedAllergenIds = alergenos
    )
}

private fun anadirCondicion(
    sugerida: SuggestedCondition,
    condicionesEnum: MutableList<MedicalCondition>,
    condicionesPropias: MutableList<String>
) {
    val condicion = sugerida.condicion
    if (condicion != null) {
        if (!condicionesEnum.contains(condicion)) condicionesEnum.add(condicion)
        return
    }
    if (condicionesPropias.none { it.equals(sugerida.etiqueta, ignoreCase = true) }) {
        condicionesPropias.add(sugerida.etiqueta)
    }
}

/** Convierte una lista de sugerencias de alimentos o aditivos en selección. */
internal fun List<SuggestedItem>.todosLosIds(): Set<String> = map { it.id }.toSet()
