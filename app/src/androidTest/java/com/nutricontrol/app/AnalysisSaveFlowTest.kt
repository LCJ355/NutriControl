package com.nutricontrol.app

import android.app.Application
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.google.common.truth.Truth.assertThat
import com.nutricontrol.app.data.NutriControlDatabase
import com.nutricontrol.app.viewmodel.AnalysisSaveState
import com.nutricontrol.app.viewmodel.MainViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Comprueba que un analisis nuevo no se guarda solo y que el usuario decide
 * entre Guardar y Eliminar.
 */
@RunWith(AndroidJUnit4::class)
class AnalysisSaveFlowTest {

    private val app: Application
        get() = InstrumentationRegistry.getInstrumentation()
            .targetContext.applicationContext as Application

    private lateinit var db: NutriControlDatabase

    private val textoOcr = """
        Hidratos de carbono: 20 g
        Azúcares: 5 g
        Fibra: 3 g
        Grasas saturadas: 2 g
        Sal: 0,5 g
        Proteínas: 4 g
    """.trimIndent()

    @Before
    fun preparar() = runBlocking {
        db = NutriControlDatabase.getDatabase(app)
        db.productHistoryDao().deleteAll()
    }

    @After
    fun limpiar() = runBlocking {
        db.productHistoryDao().deleteAll()
    }

    @Test
    fun elAnalisisNoSeGuardaHastaPulsarGuardar() = runBlocking {
        val vm = MainViewModel(app)
        vm.setOcrText(textoOcr)
        vm.analyzeOcrText(textoOcr)

        val conAnalisis = withTimeout(30_000) {
            vm.uiState.first { it.analysis != null && !it.isAnalyzing }
        }
        assertThat(conAnalisis.analysisSaveState).isEqualTo(AnalysisSaveState.ASK)
        assertThat(conAnalisis.history).isEmpty()
        assertThat(conAnalisis.analysisHistoryId).isNull()

        vm.saveCurrentAnalysis()

        val guardado = withTimeout(30_000) {
            vm.uiState.first { it.analysisSaveState == AnalysisSaveState.SAVED }
        }
        assertThat(guardado.analysisHistoryId).isNotNull()
        assertThat(guardado.history).hasSize(1)
    }

    @Test
    fun eliminarDescartaElAnalisisSinGuardarlo() = runBlocking {
        val vm = MainViewModel(app)
        vm.setOcrText(textoOcr)
        vm.analyzeOcrText(textoOcr)

        withTimeout(30_000) {
            vm.uiState.first { it.analysis != null && !it.isAnalyzing }
        }

        vm.discardCurrentAnalysis()

        val descartado = withTimeout(10_000) {
            vm.uiState.first { it.analysisSaveState == AnalysisSaveState.DISMISSED }
        }
        assertThat(descartado.history).isEmpty()
    }
}
