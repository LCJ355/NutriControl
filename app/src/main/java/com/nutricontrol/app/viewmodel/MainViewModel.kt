package com.nutricontrol.app.viewmodel

import android.app.Application
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.gson.Gson
import com.nutricontrol.app.backup.BackupService
import com.nutricontrol.app.data.AdditiveCatalog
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class NutriControlUiState(
    val profile: UserProfileEntity? = null,
    /** Verdadero cuando Room ya emitió el perfil; evita guardar valores por defecto. */
    val profileLoaded: Boolean = false,
    val history: List<ProductHistoryEntity> = emptyList(),
    val analysis: FullAnalysis? = null,
    val productInfo: ProductInfo? = null,
    val ocrText: String = "",
    val isAnalyzing: Boolean = false,
    val errorMessage: String? = null,
    val backupMessage: String? = null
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
            it.copy(analysis = null, productInfo = null, errorMessage = null)
        }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun clearBackupMessage() {
        _uiState.update { it.copy(backupMessage = null) }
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
                val (result, history) = withContext(Dispatchers.IO) {
                    val importResult = BackupService.import(context, uri, db)
                    importResult to db.productHistoryDao().getAll()
                }
                _uiState.update {
                    it.copy(
                        history = history,
                        analysis = null,
                        productInfo = null,
                        backupMessage = "Copia restaurada: ${result.historyCount} escaneos, " +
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

                db.productHistoryDao().insert(
                    historyEntity(
                        result = result,
                        barcode = current.productInfo?.barcode ?: "",
                        productName = current.productInfo?.productName ?: "",
                        brand = current.productInfo?.brands ?: "",
                        ocrText = text
                    )
                )
                val history = db.productHistoryDao().getAll()
                _uiState.update {
                    it.copy(analysis = result, history = history, isAnalyzing = false)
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

                db.productHistoryDao().insert(
                    historyEntity(
                        result = result,
                        barcode = info.barcode,
                        productName = info.productName ?: "",
                        brand = info.brands ?: "",
                        ocrText = ""
                    )
                )
                val history = db.productHistoryDao().getAll()
                _uiState.update {
                    it.copy(analysis = result, history = history, isAnalyzing = false)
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
                _uiState.update { it.copy(history = history) }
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
                _uiState.update { it.copy(history = emptyList()) }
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
            it.copy(analysis = analysis, productInfo = null, errorMessage = null)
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
