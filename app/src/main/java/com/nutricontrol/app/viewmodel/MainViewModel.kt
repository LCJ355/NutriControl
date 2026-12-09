package com.nutricontrol.app.viewmodel

import android.app.Application
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.gson.Gson
import com.nutricontrol.app.backup.BackupService
import com.nutricontrol.app.data.AdditiveCatalog
import com.nutricontrol.app.data.MenuHistoryEntity
import com.nutricontrol.app.data.NutriControlDatabase
import com.nutricontrol.app.data.ProductHistoryEntity
import com.nutricontrol.app.data.SemaphoreAdditive
import com.nutricontrol.app.data.UserProfileEntity
import com.nutricontrol.app.engine.FullAnalysis
import com.nutricontrol.app.engine.GlucoseAnalysis
import com.nutricontrol.app.engine.MorseFeedback
import com.nutricontrol.app.engine.NutritionEngine
import com.nutricontrol.app.engine.ProductInfo
import com.nutricontrol.app.engine.PurineAnalysis
import com.nutricontrol.app.engine.RecommendationEngine
import com.nutricontrol.app.engine.RestrictionAnalysis
import com.nutricontrol.app.menu.MenuAnalysis
import com.nutricontrol.app.menu.MenuEngine
import com.nutricontrol.app.menu.MenuFetchResult
import com.nutricontrol.app.menu.MenuFetcher
import com.nutricontrol.app.menu.MenuSaveState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class AnalysisSaveState { ASK, SAVED, DISMISSED }

data class NutriControlUiState(
    val profile: UserProfileEntity? = null,
    /** Verdadero cuando Room ya emitió el perfil; evita guardar valores por defecto. */
    val profileLoaded: Boolean = false,
    val history: List<ProductHistoryEntity> = emptyList(),
    val analysis: FullAnalysis? = null,
    /** Id del registro de historial que corresponde al análisis mostrado. */
    val analysisHistoryId: Long? = null,
    /** Pregunta de guardado del análisis actual. */
    val analysisSaveState: AnalysisSaveState = AnalysisSaveState.ASK,
    val productInfo: ProductInfo? = null,
    val ocrText: String = "",
    val isAnalyzing: Boolean = false,
    val errorMessage: String? = null,
    val backupMessage: String? = null,
    val menuAnalysis: MenuAnalysis? = null,
    val menuLoading: Boolean = false,
    val menuProgress: String = "",
    val menuError: String? = null,
    val menuUrl: String = "",
    val menuHistory: List<MenuHistoryEntity> = emptyList(),
    val menuSaveState: MenuSaveState = MenuSaveState.ASK
)

/**
 * ViewModel principal de NutriControl. Encapsula el estado de la aplicacion y
 * la logica de negocio, dejando a la capa de UI la renderizacion y navegacion.
 *
 * El perfil se observa como Flow de Room: cualquier escritura (incluida la
 * importacion de sugerencias desde Estudio Clinico) actualiza la UI sin que dos
 * ViewModels mantengan copias divergentes.
 */
class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val TAG = "MainViewModel"
    private val db = NutriControlDatabase.getDatabase(application.applicationContext)
    private val gson = Gson()

    /** El catálogo de aditivos no cambia mientras el proceso vive. */
    private var additiveCache: List<SemaphoreAdditive>? = null

    private val _uiState = MutableStateFlow(NutriControlUiState())
    val uiState: StateFlow<NutriControlUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            db.userProfileDao().observeProfile().collect { profile ->
                _uiState.update {
                    it.copy(
                        profile = profile ?: UserProfileEntity(),
                        profileLoaded = true
                    )
                }
            }
        }
        loadHistory()
        loadMenuHistory()
    }

    private fun loadMenuHistory() {
        viewModelScope.launch {
            runCatching { db.menuHistoryDao().getAll() }
                .onSuccess { menus ->
                    _uiState.update { it.copy(menuHistory = menus) }
                }
                .onFailure { error ->
                    Log.e(TAG, "No se pudo cargar el historial de cartas", error)
                }
        }
    }

    private fun loadHistory() {
        viewModelScope.launch {
            runCatching { db.productHistoryDao().getAll() }
                .onSuccess { history ->
                    _uiState.update { it.copy(history = history) }
                }
                .onFailure { error ->
                    Log.e(TAG, "No se pudo cargar el historial", error)
                }
        }
    }

    private suspend fun additiveCatalog(): List<SemaphoreAdditive> {
        additiveCache?.let { return it }
        return withContext(Dispatchers.IO) {
            AdditiveCatalog.all(getApplication<Application>().applicationContext)
                .also { additiveCache = it }
        }
    }

    fun setOcrText(text: String) {
        _uiState.update { it.copy(ocrText = text) }
    }

    fun clearAnalysis() {
        _uiState.update {
            it.copy(
                analysis = null,
                analysisHistoryId = null,
                analysisSaveState = AnalysisSaveState.ASK,
                productInfo = null,
                errorMessage = null
            )
        }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    /**
     * Guarda el análisis actual en el historial. Hasta que el usuario confirma,
     * el escaneo no se persiste.
     */
    fun saveCurrentAnalysis() {
        val estado = _uiState.value
        val result = estado.analysis ?: return
        if (estado.analysisHistoryId != null || estado.analysisSaveState == AnalysisSaveState.SAVED) {
            _uiState.update { it.copy(analysisSaveState = AnalysisSaveState.SAVED) }
            return
        }

        val esOcr = result.scannedWith == "OCR"
        val entidad = historyEntity(
            result = result,
            barcode = estado.productInfo?.barcode ?: "",
            productName = estado.productInfo?.productName ?: "",
            brand = estado.productInfo?.brands ?: "",
            ocrText = if (esOcr) estado.ocrText else ""
        )

        viewModelScope.launch {
            runCatching {
                val id = db.productHistoryDao().insert(entidad)
                id to db.productHistoryDao().getAll()
            }.onSuccess { (id, history) ->
                _uiState.update {
                    it.copy(
                        analysisHistoryId = id,
                        analysisSaveState = AnalysisSaveState.SAVED,
                        history = history
                    )
                }
            }.onFailure { error ->
                Log.e(TAG, "No se pudo guardar el análisis", error)
            }
        }
    }

    /** El usuario decide no guardar el análisis: no se persiste en el historial. */
    fun discardCurrentAnalysis() {
        _uiState.update { it.copy(analysisSaveState = AnalysisSaveState.DISMISSED) }
    }

    fun clearBackupMessage() {
        _uiState.update { it.copy(backupMessage = null) }
    }

    /**
     * Descarga la carta de la URL leida en el QR y la analiza con el perfil
     * actual. La descarga y el OCR corren fuera del hilo principal; el estado
     * intermedio permite mostrar el progreso de las paginas del PDF.
     */
    fun analyzeMenuUrl(url: String) {
        _uiState.update {
            it.copy(
                menuUrl = url,
                menuLoading = true,
                menuProgress = "Descargando la carta…",
                menuError = null,
                menuAnalysis = null,
                menuSaveState = MenuSaveState.ASK
            )
        }
        viewModelScope.launch {
            val resultado = runCatching {
                MenuFetcher.descargar(
                    context = getApplication<Application>().applicationContext,
                    url = url,
                    onProgress = { mensaje ->
                        _uiState.update { it.copy(menuProgress = mensaje) }
                    }
                )
            }.getOrElse { error ->
                MenuFetchResult.Error(
                    "No se pudo descargar la carta: ${error.message ?: "error desconocido"}"
                )
            }

            when (resultado) {
                is MenuFetchResult.Success -> {
                    val perfil = _uiState.value.profile
                    val analysis = withContext(Dispatchers.Default) {
                        MenuEngine.analizar(
                            texto = resultado.text,
                            url = resultado.finalUrl,
                            fuente = resultado.source,
                            truncado = resultado.truncated,
                            perfil = perfil
                        )
                    }
                    _uiState.update {
                        it.copy(
                            menuLoading = false,
                            menuProgress = "",
                            menuAnalysis = analysis,
                            menuError = null,
                            menuSaveState = MenuSaveState.ASK
                        )
                    }
                }

                is MenuFetchResult.Error -> {
                    _uiState.update {
                        it.copy(
                            menuLoading = false,
                            menuProgress = "",
                            menuError = resultado.message
                        )
                    }
                }
            }
        }
    }

    /** Reinicia el flujo de cartas al volver al escaner o al inicio. */
    fun clearMenu() {
        _uiState.update {
            it.copy(
                menuAnalysis = null,
                menuLoading = false,
                menuProgress = "",
                menuError = null,
                menuUrl = "",
                menuSaveState = MenuSaveState.ASK
            )
        }
    }

    /**
     * Guarda la carta actual en el historial. Solo se llama cuando el usuario
     * responde que sí a la pregunta que aparece al terminar el analisis.
     */
    fun saveMenuAnalysis() {
        val analysis = _uiState.value.menuAnalysis ?: return
        if (_uiState.value.menuHistory.any { it.url == analysis.url }) {
            _uiState.update { it.copy(menuSaveState = MenuSaveState.SAVED) }
            return
        }
        val entidad = MenuHistoryEntity(
            url = analysis.url,
            domain = analysis.domain,
            source = analysis.source.name,
            savedAt = System.currentTimeMillis(),
            dangerCount = analysis.dangerCount,
            warningCount = analysis.warningCount,
            dishesCount = analysis.dishes.size,
            analysisJson = gson.toJson(analysis)
        )
        viewModelScope.launch {
            runCatching {
                db.menuHistoryDao().insert(entidad)
                db.menuHistoryDao().getAll()
            }.onSuccess { menus ->
                _uiState.update {
                    it.copy(
                        menuHistory = menus,
                        menuSaveState = MenuSaveState.SAVED
                    )
                }
            }.onFailure { error ->
                Log.e(TAG, "No se pudo guardar la carta", error)
            }
        }
    }

    /** El usuario decide no guardar la carta: no se vuelve a preguntar por ella. */
    fun dismissMenuSave() {
        _uiState.update { it.copy(menuSaveState = MenuSaveState.DISMISSED) }
    }

    /**
     * Reabre una carta guardada. Devuelve verdadero si el JSON es válido; si no,
     * la UI se queda en el historial en lugar de abrir una pantalla vacía.
     */
    fun openMenuHistoryItem(item: MenuHistoryEntity): Boolean {
        val analysis = runCatching {
            gson.fromJson(item.analysisJson, MenuAnalysis::class.java)
        }.getOrNull() ?: return false

        _uiState.update {
            it.copy(
                menuAnalysis = analysis,
                menuUrl = analysis.url,
                menuLoading = false,
                menuProgress = "",
                menuError = null,
                menuSaveState = MenuSaveState.SAVED
            )
        }
        return true
    }

    fun deleteMenuHistoryItem(item: MenuHistoryEntity) {
        viewModelScope.launch {
            runCatching {
                db.menuHistoryDao().deleteById(item.id)
                db.menuHistoryDao().getAll()
            }.onSuccess { menus ->
                _uiState.update { it.copy(menuHistory = menus) }
            }.onFailure { error ->
                Log.e(TAG, "No se pudo borrar la carta", error)
            }
        }
    }

    fun clearMenuHistory() {
        viewModelScope.launch {
            runCatching {
                db.menuHistoryDao().deleteAll()
            }.onSuccess {
                _uiState.update { it.copy(menuHistory = emptyList()) }
            }.onFailure { error ->
                Log.e(TAG, "No se pudo vaciar el historial de cartas", error)
            }
        }
    }

    /** Guarda en el Uri elegido por el usuario todo el contenido local de la app. */
    fun exportBackup(uri: Uri) {
        viewModelScope.launch {
            try {
                val context = getApplication<Application>().applicationContext
                val backup = withContext(Dispatchers.IO) {
                    BackupService.export(context, uri, db)
                }
                _uiState.update {
                    it.copy(
                        backupMessage = "Copia exportada: ${backup.history.size} escaneos, " +
                            "${backup.menuHistory.orEmpty().size} cartas, " +
                            "${backup.semaphoreOverrides.size} ajustes y " +
                            "${if (backup.clinicalHistory != null) "historial clínico" else "sin historial clínico"}.",
                        errorMessage = null
                    )
                }
            } catch (error: Exception) {
                Log.e(TAG, "No se pudo exportar la copia", error)
                _uiState.update {
                    it.copy(
                        backupMessage = "No se pudo exportar la copia: ${error.message}",
                        errorMessage = null
                    )
                }
            }
        }
    }

    /** Restaura una copia completa y avisa al llamador para recargar el estudio. */
    fun importBackup(uri: Uri, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            try {
                val context = getApplication<Application>().applicationContext
                val (result, history, menus) = withContext(Dispatchers.IO) {
                    val importResult = BackupService.import(context, uri, db)
                    Triple(
                        importResult,
                        db.productHistoryDao().getAll(),
                        db.menuHistoryDao().getAll()
                    )
                }
                _uiState.update {
                    it.copy(
                        history = history,
                        menuHistory = menus,
                        analysis = null,
                        analysisHistoryId = null,
                        analysisSaveState = AnalysisSaveState.ASK,
                        productInfo = null,
                        backupMessage = "Copia restaurada: ${result.historyCount} escaneos, " +
                            "${result.menusCount} cartas, " +
                            "${result.overridesCount} ajustes y " +
                            "${if (result.hasClinicalHistory) "historial clínico" else "sin historial clínico"}.",
                        errorMessage = null
                    )
                }
                onSuccess()
            } catch (error: Exception) {
                Log.e(TAG, "No se pudo restaurar la copia", error)
                _uiState.update {
                    it.copy(
                        backupMessage = "No se pudo restaurar la copia: ${error.message}",
                        errorMessage = null
                    )
                }
            }
        }
    }

    fun analyzeOcrText(text: String) {
        if (!MorseFeedback.isUsableOcrText(text)) {
            _uiState.update {
                it.copy(
                    ocrText = text,
                    isAnalyzing = false,
                    errorMessage = "No se ha reconocido texto suficiente. Corrige el texto o vuelve a hacer la foto."
                )
            }
            return
        }

        _uiState.update { it.copy(ocrText = text, isAnalyzing = true, errorMessage = null) }
        viewModelScope.launch {
            try {
                val current = _uiState.value
                val purineFoods = db.purineFoodDao().getAll()
                val purineAliases = db.purineAliasDao().getAll()
                val additives = additiveCatalog()

                val result = withContext(Dispatchers.Default) {
                    NutritionEngine.analyze(
                        ocrText = text,
                        productInfo = current.productInfo,
                        profile = current.profile,
                        purineFoods = purineFoods,
                        purineAliases = purineAliases,
                        additiveCatalog = additives
                    )
                }

                _uiState.update {
                    it.copy(
                        analysis = result,
                        analysisHistoryId = null,
                        analysisSaveState = AnalysisSaveState.ASK,
                        isAnalyzing = false
                    )
                }
            } catch (error: Exception) {
                Log.e(TAG, "Error analizando el texto OCR", error)
                _uiState.update {
                    it.copy(
                        isAnalyzing = false,
                        errorMessage = "No se pudo analizar el producto. Inténtalo de nuevo."
                    )
                }
            }
        }
    }

    fun analyzeBarcodeProduct(info: ProductInfo) {
        if (!info.found) {
            _uiState.update {
                it.copy(
                    productInfo = info,
                    analysis = null,
                    analysisHistoryId = null,
                    analysisSaveState = AnalysisSaveState.ASK,
                    isAnalyzing = false,
                    errorMessage = info.error ?: "Producto no encontrado en Open Food Facts."
                )
            }
            return
        }

        _uiState.update {
            it.copy(productInfo = info, isAnalyzing = true, errorMessage = null)
        }
        viewModelScope.launch {
            try {
                val current = _uiState.value
                val purineFoods = db.purineFoodDao().getAll()
                val purineAliases = db.purineAliasDao().getAll()
                val additives = additiveCatalog()

                val result = withContext(Dispatchers.Default) {
                    NutritionEngine.analyze(
                        ocrText = null,
                        productInfo = info,
                        profile = current.profile,
                        purineFoods = purineFoods,
                        purineAliases = purineAliases,
                        additiveCatalog = additives
                    )
                }

                _uiState.update {
                    it.copy(
                        analysis = result,
                        analysisHistoryId = null,
                        analysisSaveState = AnalysisSaveState.ASK,
                        isAnalyzing = false
                    )
                }
            } catch (error: Exception) {
                Log.e(TAG, "Error analizando el código de barras", error)
                _uiState.update {
                    it.copy(
                        isAnalyzing = false,
                        errorMessage = "No se pudo analizar el producto. Inténtalo de nuevo."
                    )
                }
            }
        }
    }

    private fun historyEntity(
        result: FullAnalysis,
        barcode: String,
        productName: String,
        brand: String,
        ocrText: String
    ): ProductHistoryEntity = ProductHistoryEntity(
        barcode = barcode,
        productName = productName,
        brand = brand,
        ocrText = ocrText,
        scannedWith = result.scannedWith,
        glucoseLabel = result.glucose.label,
        glucoseCarbs = result.glucose.carbs,
        glucoseSugars = result.glucose.sugars,
        glucoseFiber = result.glucose.fiber,
        glucoseReason = result.glucose.reason,
        uricAcidLabel = result.uricAcid.label,
        uricAcidReason = result.uricAcid.reason,
        overallLabel = result.overallLabel,
        analysisJson = gson.toJson(result)
    )

    fun saveProfile(updated: UserProfileEntity) {
        viewModelScope.launch {
            try {
                db.userProfileDao().insertOrUpdate(updated)
            } catch (error: Exception) {
                Log.e(TAG, "No se pudo guardar el perfil", error)
                _uiState.update {
                    it.copy(errorMessage = "No se pudo guardar el perfil. Inténtalo de nuevo.")
                }
            }
        }
    }

    fun deleteHistoryItem(item: ProductHistoryEntity) {
        viewModelScope.launch {
            runCatching {
                db.productHistoryDao().deleteById(item.id)
                db.productHistoryDao().getAll()
            }.onSuccess { history ->
                _uiState.update { estado ->
                    val eraElActual = estado.analysisHistoryId == item.id
                    estado.copy(
                        history = history,
                        analysis = if (eraElActual) null else estado.analysis,
                        analysisHistoryId = if (eraElActual) null else estado.analysisHistoryId,
                        analysisSaveState = if (eraElActual) AnalysisSaveState.ASK else estado.analysisSaveState
                    )
                }
            }.onFailure { error ->
                Log.e(TAG, "No se pudo borrar el historial", error)
            }
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            runCatching {
                db.productHistoryDao().deleteAll()
            }.onSuccess {
                _uiState.update {
                    it.copy(
                        history = emptyList(),
                        analysis = null,
                        analysisHistoryId = null,
                        analysisSaveState = AnalysisSaveState.ASK
                    )
                }
            }.onFailure { error ->
                Log.e(TAG, "No se pudo vaciar el historial", error)
            }
        }
    }

    /**
     * Abre un escaneo antiguo. Los registros nuevos guardan el análisis completo
     * en `analysisJson`; los antiguos se reconstruyen de forma conservadora para
     * no mostrar "Recomendado" si tenían algún aviso.
     */
    fun openHistoryItem(item: ProductHistoryEntity) {
        val guardado = runCatching {
            if (item.analysisJson.isBlank()) null
            else gson.fromJson(item.analysisJson, FullAnalysis::class.java)
        }.getOrNull()

        val analysis = guardado?.copy(timestamp = item.scanDate) ?: fallbackAnalysis(item)
        _uiState.update {
            it.copy(
                analysis = analysis,
                analysisHistoryId = item.id,
                analysisSaveState = AnalysisSaveState.SAVED,
                productInfo = null,
                errorMessage = null
            )
        }
    }

    private fun fallbackAnalysis(item: ProductHistoryEntity): FullAnalysis {
        val teniaAviso = item.overallLabel == "REVISAR"
        val recommendation = RecommendationEngine.evaluate(
            glucoseLabel = item.glucoseLabel,
            uricAcidLabel = item.uricAcidLabel,
            hasDanger = teniaAviso,
            hasWarning = false,
            profile = _uiState.value.profile
        )
        return FullAnalysis(
            glucose = GlucoseAnalysis(
                label = item.glucoseLabel,
                reason = item.glucoseReason,
                carbs = item.glucoseCarbs,
                sugars = item.glucoseSugars,
                fiber = item.glucoseFiber,
                score = 0
            ),
            uricAcid = PurineAnalysis(
                label = item.uricAcidLabel,
                reason = item.uricAcidReason,
                matchedFoods = emptyList(),
                estimatedPurines = null
            ),
            restrictions = RestrictionAnalysis(
                issues = emptyList(),
                summary = if (teniaAviso) {
                    "Registro antiguo: vuelve a escanear el producto para ver el detalle de las restricciones."
                } else {
                    ""
                },
                hasDanger = teniaAviso,
                hasWarning = false
            ),
            recommendation = recommendation,
            overallLabel = item.overallLabel,
            overallReason = if (teniaAviso) {
                "El registro antiguo tenía avisos, pero no guardaba su detalle."
            } else {
                ""
            },
            scannedWith = item.scannedWith,
            timestamp = item.scanDate
        )
    }
}
