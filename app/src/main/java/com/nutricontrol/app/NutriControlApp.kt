package com.nutricontrol.app

import android.app.Activity
import android.net.Uri
import android.content.Intent
import android.provider.Settings
import android.widget.Toast
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalFlorist
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.nutricontrol.app.data.ActivityLevel
import com.nutricontrol.app.data.ClinicalProfileSuggestions
import com.nutricontrol.app.data.MedicalCondition
import com.nutricontrol.app.data.MenuHistoryEntity
import com.nutricontrol.app.data.NutriControlDatabase
import com.nutricontrol.app.data.ProductHistoryEntity
import com.nutricontrol.app.data.UserProfileEntity
import com.nutricontrol.app.camera.BarcodeScannerPreview
import com.nutricontrol.app.camera.CameraPreviewWithCapture
import com.nutricontrol.app.camera.MarcoCaptura
import com.nutricontrol.app.camera.OcrHelper
import com.nutricontrol.app.camera.rememberImageCaptureController
import com.nutricontrol.app.audio.MorsePlayer
import com.nutricontrol.app.engine.FullAnalysis
import com.nutricontrol.app.engine.MorseFeedback
import com.nutricontrol.app.engine.NutritionEngine
import com.nutricontrol.app.engine.ProductInfo
import com.nutricontrol.app.viewmodel.MainViewModel
import com.nutricontrol.app.viewmodel.AnalysisSaveState
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.nutricontrol.app.ui.Green40
import com.nutricontrol.app.ui.GreenSuccess
import com.nutricontrol.app.ui.AboutScreen
import com.nutricontrol.app.ui.HarleyOrange
import com.nutricontrol.app.ui.OrangeWarning
import com.nutricontrol.app.ui.RedError
import com.nutricontrol.app.ui.Teal40
import com.nutricontrol.app.ui.fondoAviso
import com.nutricontrol.app.ui.components.AnalysisSectionCard
import com.nutricontrol.app.ui.components.AnalysisSaveCard
import com.nutricontrol.app.ui.components.FeatureCard
import com.nutricontrol.app.ui.components.MorseResultBanner
import com.nutricontrol.app.ui.components.NutrientBar
import com.nutricontrol.app.ui.components.RecommendationCard
import com.nutricontrol.app.ui.components.ResultBadge
import com.nutricontrol.app.ui.HistorialClinicoCard
import com.nutricontrol.app.ui.InstruccionesScreen
import com.nutricontrol.app.ui.MenuQrFeatureCard
import com.nutricontrol.app.ui.MenuQrScreen
import com.nutricontrol.app.ui.MenuResultScreen
import com.nutricontrol.app.ui.RestrictionsScreen
import com.nutricontrol.app.ui.SemaphoreScreen
import com.nutricontrol.app.ui.MensajeImportacion
import com.nutricontrol.app.viewmodel.EstudioClinicoViewModel
import com.nutricontrol.app.viewmodel.ImportSelection
import com.nutricontrol.app.ui.RestrictionsResultCard
import com.nutricontrol.app.ui.ShareAnalysisButton
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun NutriControlApp(cameraPermissionGranted: Boolean) {
    val viewModel: MainViewModel = viewModel()
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    val estudioViewModel: EstudioClinicoViewModel = viewModel()
    val estudio by estudioViewModel.estado.collectAsStateWithLifecycle()
    val seleccionImportacion by estudioViewModel.seleccion.collectAsStateWithLifecycle()
    val mensajeImportacion by estudioViewModel.mensaje.collectAsStateWithLifecycle()

    var screen by rememberSaveable(
        stateSaver = Saver(
            save = { it.name },
            restore = { AppScreen.valueOf(it) }
        )
    ) { mutableStateOf(AppScreen.Home) }
    var selectedTab by rememberSaveable { mutableStateOf(0) }

    // Destino al que vuelve el boton atras. Se recuerda en los pasos en los que
    // no basta con una regla fija: Result se alcanza tanto desde Inicio como
    // desde Historial, y volver siempre a Inicio perderia el sitio del usuario.
    var volverA by rememberSaveable(
        stateSaver = Saver(
            save = { it?.name.orEmpty() },
            restore = { if (it.isBlank()) null else AppScreen.valueOf(it) }
        )
    ) { mutableStateOf<AppScreen?>(null) }

    val bottomBarScreens = setOf(
        AppScreen.Home, AppScreen.History, AppScreen.Profile
    )

    val detailScreens = setOf(
        AppScreen.Scanner, AppScreen.OcrEdit, AppScreen.Analyzing, AppScreen.Result,
        AppScreen.Barcode, AppScreen.BarcodeResult, AppScreen.MenuQr, AppScreen.MenuResult,
        AppScreen.About
    )

    // Pantallas que son destino de una pestana: al pulsar atras desde ellas se
    // vuelve a Inicio en lugar de cerrar la aplicacion.
    val pantallasPestana = setOf(
        AppScreen.History, AppScreen.Profile
    )

    fun syncTabFromScreen(s: AppScreen) {
        selectedTab = when (s) {
            AppScreen.Home, AppScreen.Scanner, AppScreen.OcrEdit, AppScreen.Analyzing,
            AppScreen.Result, AppScreen.Barcode, AppScreen.BarcodeResult,
            AppScreen.MenuQr, AppScreen.MenuResult,
            AppScreen.Instructions, AppScreen.About -> 0
            AppScreen.History -> 1
            AppScreen.Profile, AppScreen.Restrictions, AppScreen.Semaphore -> 2
        }
    }

    val showBottomBar = screen in bottomBarScreens || screen in detailScreens

    // Boton atras del sistema. Antes no se interceptaba, asi que Android cerraba la
    // activity desde cualquier pantalla. Ahora se navega hacia atras y solo se sale
    // desde Inicio, con una segunda pulsacion como confirmacion.
    //
    // Se registra un OnBackPressedCallback en lugar de usar BackHandler: para salir
    // hay que llamar a finish(). Volver a invocar el despachador desde dentro
    // reentraria en este mismo callback y provocaria un StackOverflowError.
    var ultimaPulsacionAtras by remember { mutableLongStateOf(0L) }
    val contexto = LocalContext.current
    val despachadorAtras = checkNotNull(LocalOnBackPressedDispatcherOwner.current) {
        "Se esperaba un OnBackPressedDispatcherOwner en el contexto de la aplicacion"
    }.onBackPressedDispatcher

    val retroceso = remember {
        object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                val destino = volverA
                volverA = null
                when {
                    screen == AppScreen.Scanner -> {
                        screen = AppScreen.Home
                        selectedTab = 0
                    }
                    screen == AppScreen.OcrEdit -> {
                        screen = AppScreen.Scanner
                        selectedTab = 0
                    }
                    screen == AppScreen.Analyzing -> {
                        screen = AppScreen.OcrEdit
                        selectedTab = 0
                    }
                    screen == AppScreen.MenuQr -> {
                        viewModel.clearMenu()
                        screen = AppScreen.Home
                        selectedTab = 0
                    }
                    screen == AppScreen.About -> {
                        screen = AppScreen.Home
                        selectedTab = 0
                    }
                    screen == AppScreen.MenuResult -> {
                        viewModel.clearMenu()
                        // `volverA` ya se ha consumido arriba: se usa la copia.
                        val anterior = destino ?: AppScreen.Home
                        screen = anterior
                        syncTabFromScreen(anterior)
                    }
                    destino != null -> {
                        screen = destino
                        syncTabFromScreen(destino)
                    }
                    screen == AppScreen.Restrictions || screen == AppScreen.Semaphore -> {
                        screen = AppScreen.Profile
                        selectedTab = 2
                    }
                    screen in pantallasPestana -> {
                        screen = AppScreen.Home
                        selectedTab = 0
                    }
                    else -> {
                        val ahora = System.currentTimeMillis()
                        if (ahora - ultimaPulsacionAtras < 2000L) {
                            // Se cierra la activity directamente; volver a invocar el
                            // despachador reentraria en este callback.
                            (contexto as? Activity)?.finish()
                        } else {
                            ultimaPulsacionAtras = ahora
                            Toast.makeText(
                                contexto,
                                "Pulsa atras otra vez para salir",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                }
            }
        }
    }

    // El callback permanece siempre activo, tambien en Inicio: si se desactiva,
    // Android aplica su comportamiento por defecto y cierra la activity a la
    // primera pulsacion, que es justo lo que se quiere evitar.
    DisposableEffect(despachadorAtras) {
        despachadorAtras.addCallback(retroceso)
        onDispose { retroceso.remove() }
    }

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    val items = listOf(
                        Triple("Inicio", Icons.Default.Home, 0),
                        Triple("Historial", Icons.Default.History, 1),
                        Triple("Perfil", Icons.Default.Person, 2)
                    )
                    items.forEach { (label, icon, index) ->
                        NavigationBarItem(
                            icon = { Icon(icon, contentDescription = label) },
                            label = { Text(label) },
                            selected = selectedTab == index,
                            onClick = {
                                selectedTab = index
                                screen = when (index) {
                                    0 -> AppScreen.Home
                                    1 -> AppScreen.History
                                    else -> AppScreen.Profile
                                }
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = Color(0xFF1A0D00),
                                selectedTextColor = HarleyOrange,
                                indicatorColor = HarleyOrange,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        when (screen) {
            AppScreen.Home -> HomeScreen(
                cameraPermissionGranted = cameraPermissionGranted,
                onScan = {
                    screen = AppScreen.Scanner
                    selectedTab = 0
                },
                onScanBarcode = {
                    volverA = AppScreen.Home
                    screen = AppScreen.Barcode
                },
                onOpenMenuQr = {
                    viewModel.clearMenu()
                    volverA = AppScreen.Home
                    screen = AppScreen.MenuQr
                },
                onOpenInstructions = {
                    volverA = AppScreen.Home
                    screen = AppScreen.Instructions
                },
                onOpenAbout = {
                    volverA = AppScreen.Home
                    screen = AppScreen.About
                    selectedTab = 0
                },
                modifier = Modifier.padding(innerPadding)
            )

            // Las pantallas de detalle reciben el padding del Scaffold: sin el, la
            // barra de navegacion inferior se dibuja ENCIMA de su contenido y tapa
            // los botones (en Escanear, "Capturar" quedaba inalcanzable).
            //
            // Las dos pantallas de camara solo reservan el padding inferior: la
            // vista previa sigue a sangre por arriba y los controles quedan justo
            // sobre la barra.
            AppScreen.Scanner -> ScannerScreen(
                onBack = { screen = AppScreen.Home },
                onOcrReady = { text ->
                    viewModel.setOcrText(text)
                    screen = AppScreen.OcrEdit
                },
                modifier = Modifier.padding(bottom = innerPadding.calculateBottomPadding())
            )

            AppScreen.OcrEdit -> OcrEditScreen(
                initialText = state.ocrText,
                onBack = { screen = AppScreen.Scanner },
                onAnalyze = { correctedText ->
                    viewModel.clearAnalysis()
                    viewModel.analyzeOcrText(correctedText)
                    screen = AppScreen.Analyzing
                },
                modifier = Modifier.padding(innerPadding)
            )

            AppScreen.Analyzing -> {
                LaunchedEffect(state.analysis) {
                    if (state.analysis != null) {
                        screen = AppScreen.Result
                    }
                }
                AnalyzingScreen(
                    modifier = Modifier.padding(innerPadding),
                    errorMessage = state.errorMessage,
                    onBack = {
                        viewModel.clearError()
                        screen = AppScreen.OcrEdit
                    }
                )
            }

            AppScreen.Result -> ResultScreen(
                result = state.analysis,
                saveState = state.analysisSaveState,
                onSaveAnalysis = viewModel::saveCurrentAnalysis,
                onDiscardAnalysis = viewModel::discardCurrentAnalysis,
                onBack = {
                    val destino = volverA ?: AppScreen.Home
                    volverA = null
                    screen = destino
                    syncTabFromScreen(destino)
                },
                modifier = Modifier.padding(innerPadding)
            )

            AppScreen.Profile -> ProfileScreen(
                initialProfile = state.profile,
                profileLoaded = state.profileLoaded,
                sugerencias = estudio.sugerencias,
                seleccion = seleccionImportacion,
                cargandoSugerencias = estudio.cargando,
                historialImportado = estudio.historialImportado,
                nombreArchivoHistorial = estudio.nombreArchivo,
                historialImportadoEl = estudio.importadoEl,
                resumenHistorial = estudio.activo.profileSummary,
                mensaje = mensajeImportacion,
                backupMessage = state.backupMessage,
                onExportBackup = viewModel::exportBackup,
                onImportBackup = { uri ->
                    viewModel.importBackup(uri) {
                        estudioViewModel.cargar()
                    }
                },
                onClearBackupMessage = viewModel::clearBackupMessage,
                onAlternarCondicion = estudioViewModel::alternarCondicion,
                onAplicarSeleccion = { estudioViewModel.aplicarSeleccion(state.profile) },
                onImportarHistorial = estudioViewModel::importarHistorial,
                onOlvidarHistorial = estudioViewModel::olvidarHistorial,
                onLimpiarMensaje = estudioViewModel::limpiarMensaje,
                onBack = { screen = AppScreen.Home },
                onOpenRestrictions = { screen = AppScreen.Restrictions },
                onOpenSemaphore = { screen = AppScreen.Semaphore },
                onSave = { updated ->
                    viewModel.saveProfile(updated)
                    screen = AppScreen.Home
                    selectedTab = 0
                },
                modifier = Modifier.padding(innerPadding)
            )

            AppScreen.Semaphore -> SemaphoreScreen(
                resuelto = estudio.resuelto,
                cargando = estudio.cargando,
                personalizado = estudio.personalizado,
                mensaje = mensajeImportacion,
                onOcultar = estudioViewModel::ocultarEntrada,
                onRestaurar = estudioViewModel::restaurarEntrada,
                onAnadir = estudioViewModel::anadirEntrada,
                onEliminarPropia = estudioViewModel::eliminarEntradaPropia,
                onRestablecer = estudioViewModel::restablecerAjustes,
                onLimpiarMensaje = estudioViewModel::limpiarMensaje,
                onImportarHistorial = estudioViewModel::importarHistorial,
                onBack = { screen = AppScreen.Profile },
                modifier = Modifier.padding(innerPadding)
            )

            AppScreen.Restrictions -> RestrictionsScreen(
                initialProfile = state.profile,
                profileLoaded = state.profileLoaded,
                catalogoAditivos = estudio.activo.additives,
                sugerencias = estudio.sugerencias,
                seleccion = seleccionImportacion,
                cargandoSugerencias = estudio.cargando,
                historialImportado = estudio.historialImportado,
                nombreArchivoHistorial = estudio.nombreArchivo,
                historialImportadoEl = estudio.importadoEl,
                resumenHistorial = estudio.activo.profileSummary,
                mensaje = mensajeImportacion,
                onAlternarAlimento = estudioViewModel::alternarAlimento,
                onAlternarAditivo = estudioViewModel::alternarAditivo,
                onAlternarAlergeno = estudioViewModel::alternarAlergeno,
                onAplicarSeleccion = { estudioViewModel.aplicarSeleccion(state.profile) },
                onImportarHistorial = estudioViewModel::importarHistorial,
                onOlvidarHistorial = estudioViewModel::olvidarHistorial,
                onLimpiarMensaje = estudioViewModel::limpiarMensaje,
                onBack = { screen = AppScreen.Profile },
                onSave = { updated ->
                    viewModel.saveProfile(updated)
                    screen = AppScreen.Profile
                },
                modifier = Modifier.padding(innerPadding)
            )

            AppScreen.Barcode -> BarcodeScannerScreen(
                onBack = {
                    val destino = volverA ?: AppScreen.Home
                    volverA = null
                    screen = destino
                    syncTabFromScreen(destino)
                },
                onProductFound = { info ->
                    viewModel.clearAnalysis()
                    viewModel.analyzeBarcodeProduct(info)
                    screen = AppScreen.BarcodeResult
                },
                modifier = Modifier.padding(bottom = innerPadding.calculateBottomPadding())
            )

            AppScreen.BarcodeResult -> BarcodeResultScreen(
                product = state.productInfo,
                result = state.analysis,
                saveState = state.analysisSaveState,
                onSaveAnalysis = viewModel::saveCurrentAnalysis,
                onDiscardAnalysis = viewModel::discardCurrentAnalysis,
                onBack = {
                    val destino = volverA ?: AppScreen.Home
                    volverA = null
                    screen = destino
                    syncTabFromScreen(destino)
                },
                onScanLabel = {
                    // Se conserva productInfo para guardar el código de barras
                    // junto al análisis OCR, aunque el producto no esté en OFF.
                    viewModel.clearError()
                    screen = AppScreen.Scanner
                    selectedTab = 0
                },
                modifier = Modifier.padding(innerPadding)
            )

            AppScreen.MenuQr -> MenuQrScreen(
                onBack = {
                    viewModel.clearMenu()
                    screen = AppScreen.Home
                    selectedTab = 0
                },
                onUrlDetected = { url ->
                    viewModel.analyzeMenuUrl(url)
                    screen = AppScreen.MenuResult
                    selectedTab = 0
                },
                modifier = Modifier.padding(bottom = innerPadding.calculateBottomPadding())
            )

            AppScreen.MenuResult -> MenuResultScreen(
                analysis = state.menuAnalysis,
                loading = state.menuLoading,
                progress = state.menuProgress,
                error = state.menuError,
                url = state.menuUrl,
                saveState = state.menuSaveState,
                onSave = viewModel::saveMenuAnalysis,
                onDismissSave = viewModel::dismissMenuSave,
                onRetry = {
                    if (state.menuUrl.isNotBlank()) {
                        viewModel.analyzeMenuUrl(state.menuUrl)
                    }
                },
                onScanAnother = {
                    viewModel.clearMenu()
                    volverA = AppScreen.Home
                    screen = AppScreen.MenuQr
                    selectedTab = 0
                },
                onBack = {
                    viewModel.clearMenu()
                    screen = AppScreen.Home
                    selectedTab = 0
                },
                modifier = Modifier.padding(innerPadding)
            )

            AppScreen.History -> HistoryScreen(
                history = state.history,
                menuHistory = state.menuHistory,
                onBack = { screen = AppScreen.Home },
                onViewItem = { item ->
                    viewModel.openHistoryItem(item)
                    volverA = AppScreen.History
                    screen = AppScreen.Result
                },
                onDeleteItem = { item ->
                    viewModel.deleteHistoryItem(item)
                },
                onViewMenu = { item ->
                    if (viewModel.openMenuHistoryItem(item)) {
                        volverA = AppScreen.History
                        screen = AppScreen.MenuResult
                        selectedTab = 1
                    }
                },
                onDeleteMenu = { item ->
                    viewModel.deleteMenuHistoryItem(item)
                },
                onClearAll = {
                    viewModel.clearHistory()
                    viewModel.clearMenuHistory()
                },
                modifier = Modifier.padding(innerPadding)
            )

            AppScreen.Instructions -> InstruccionesScreen(
                version = BuildConfig.VERSION_NAME,
                onBack = {
                    val destino = volverA ?: AppScreen.Home
                    volverA = null
                    screen = destino
                    syncTabFromScreen(destino)
                    selectedTab = 0
                },
                modifier = Modifier.padding(innerPadding)
            )

            AppScreen.About -> AboutScreen(
                onBack = {
                    screen = AppScreen.Home
                    selectedTab = 0
                },
                onOpenInstructions = {
                    volverA = AppScreen.About
                    screen = AppScreen.Instructions
                },
                modifier = Modifier.padding(innerPadding)
            )
        }
    }
}

private enum class AppScreen {
    Home, Scanner, OcrEdit, Analyzing, Result, Profile, Barcode, BarcodeResult, History,
    Restrictions, Semaphore, Instructions, MenuQr, MenuResult, About
}

/**
 * Importación de condiciones detectadas en el Estudio Clínico.
 *
 * Ofrece cada hallazgo analítico por separado y exige marcarlo y pulsar el botón:
 * la app nunca declara una enfermedad ni añade nada sin confirmación. El texto de
 * cada sugerencia describe el dato analítico, no un diagnóstico.
 */
@Composable
private fun EstudioClinicoCondicionesSection(
    sugerencias: ClinicalProfileSuggestions,
    seleccion: ImportSelection,
    cargando: Boolean,
    historialImportado: Boolean,
    yaEnPerfil: (String) -> Boolean,
    onAlternar: (String) -> Unit,
    onAplicar: () -> Unit
) {
    if (cargando) return
    // Sin historial importado no hay nada que sugerir: las condiciones salen de
    // las analíticas, y la app no trae las de nadie.
    if (!historialImportado || sugerencias.condiciones.isEmpty()) return

    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "Detectado en tus analiticas (${sugerencias.condiciones.size})",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = sugerencias.avisoImportacion,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(8.dp))

        sugerencias.condiciones.forEach { sugerida ->
            val yaEsta = yaEnPerfil(sugerida.etiqueta)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp),
                verticalAlignment = Alignment.Top
            ) {
                Checkbox(
                    checked = yaEsta || seleccion.condiciones.contains(sugerida.id),
                    enabled = !yaEsta,
                    onCheckedChange = { onAlternar(sugerida.id) }
                )
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = sugerida.etiqueta,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    Text(
                        text = sugerida.detalle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = sugerida.nota,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f)
                    )
                    if (yaEsta) {
                        Text(
                            text = "Ya esta en tu perfil",
                            style = MaterialTheme.typography.bodySmall,
                            color = GreenSuccess
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        OutlinedButton(
            onClick = onAplicar,
            enabled = seleccion.condiciones.isNotEmpty(),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text(
                if (seleccion.condiciones.isNotEmpty())
                    "Anadir ${seleccion.condiciones.size} a enfermedades conocidas"
                else
                    "Anadir a enfermedades conocidas"
            )
        }
    }
}

@Composable
private fun HomeScreen(
    cameraPermissionGranted: Boolean,
    onScan: () -> Unit,
    onScanBarcode: () -> Unit,
    onOpenMenuQr: () -> Unit,
    onOpenInstructions: () -> Unit,
    onOpenAbout: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        // Cabecera con degradado y esquinas inferiores redondeadas.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
                .background(
                    Brush.linearGradient(
                        colors = listOf(Green40, Teal40)
                    )
                )
                .padding(horizontal = 20.dp, vertical = 20.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .background(Color.White.copy(alpha = 0.16f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocalFlorist,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Text(
                        text = "NutriControl",
                        color = Color.White,
                        style = MaterialTheme.typography.headlineSmall
                            .copy(fontWeight = FontWeight.Bold),
                        modifier = Modifier.weight(1f)
                    )
                    // Acceso al menu de informacion y ayuda ("i").
                    Surface(
                        onClick = onOpenAbout,
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.18f),
                        modifier = Modifier
                            .size(34.dp)
                            .semantics { contentDescription = "Información y ayuda" }
                    ) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "i",
                                color = Color.White,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    // La version es pulsable: abre las instrucciones.
                    Surface(
                        onClick = onOpenInstructions,
                        shape = RoundedCornerShape(20.dp),
                        color = Color.White.copy(alpha = 0.18f)
                    ) {
                        Text(
                            text = shortVersionLabel(),
                            color = Color.White,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "Analizador de composición de preparados alimenticios",
                    color = Color.White.copy(alpha = 0.85f),
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(start = 56.dp)
                )
            }
        }

        if (!cameraPermissionGranted) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 20.dp, top = 16.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = fondoAviso())
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .background(OrangeWarning.copy(alpha = 0.14f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.CameraAlt,
                                contentDescription = null,
                                tint = OrangeWarning,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Permiso de cámara",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "La cámara necesita permiso para escanear etiquetas y códigos de barras.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Button(
                        onClick = {
                            val intent = Intent(
                                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                Uri.parse("package:${context.packageName}")
                            )
                            context.startActivity(intent)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Abrir ajustes de la app")
                    }
                }
            }
        }

        Column(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                FeatureCard(
                    title = "Escanear etiqueta",
                    subtitle = "Captura texto con OCR",
                    icon = Icons.Default.CameraAlt,
                    onClick = onScan,
                    enabled = cameraPermissionGranted,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
                FeatureCard(
                    title = "Código de barras",
                    subtitle = "Busca en Open Food Facts",
                    icon = Icons.Default.QrCodeScanner,
                    onClick = onScanBarcode,
                    enabled = cameraPermissionGranted,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
            }

            MenuQrFeatureCard(
                onClick = onOpenMenuQr,
                enabled = cameraPermissionGranted
            )

        }
    }
}

@Composable
private fun ScannerScreen(
    onBack: () -> Unit,
    onOcrReady: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val captureController = rememberImageCaptureController()
    val scope = rememberCoroutineScope()
    var processing by rememberSaveable { mutableStateOf(false) }
    var cameraReady by remember { mutableStateOf(false) }
    var message by rememberSaveable { mutableStateOf("Coloca la etiqueta dentro del encuadre.") }
    var tamanoVista by remember { mutableStateOf(IntSize.Zero) }

    // Recuadro algo mas amplio que antes (240 dp de alto, 24 dp de margen).
    val altoRecuadro = 240.dp
    val margenRecuadro = 24.dp
    val sombra = Color.Black.copy(alpha = 0.45f)

    Box(
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged { tamanoVista = it }
    ) {
        CameraPreviewWithCapture(
            controller = captureController,
            modifier = Modifier.fillMaxSize(),
            onReady = { cameraReady = true },
            onError = { message = it }
        )

        // Se oscurece solo lo que queda fuera del recuadro; la banda central se
        // deja limpia para que la camara enfoque bien la etiqueta.
        Column(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .background(sombra)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(altoRecuadro)
            ) {
                Box(
                    modifier = Modifier
                        .width(margenRecuadro)
                        .fillMaxHeight()
                        .background(sombra)
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.dp)
                            .background(GreenSuccess)
                            .align(Alignment.TopCenter)
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.dp)
                            .background(GreenSuccess)
                            .align(Alignment.BottomCenter)
                    )
                    Box(
                        modifier = Modifier
                            .width(2.dp)
                            .fillMaxHeight()
                            .background(GreenSuccess)
                            .align(Alignment.CenterStart)
                    )
                    Box(
                        modifier = Modifier
                            .width(2.dp)
                            .fillMaxHeight()
                            .background(GreenSuccess)
                            .align(Alignment.CenterEnd)
                    )
                    Text(
                        text = "Etiqueta aquí",
                        color = Color.White.copy(alpha = 0.8f),
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 8.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .width(margenRecuadro)
                        .fillMaxHeight()
                        .background(sombra)
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .background(sombra)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.9f))
                .padding(16.dp)
        ) {
            Text(message, style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(onClick = onBack, enabled = !processing) {
                    Text("Atras")
                }

                Button(
                    modifier = Modifier.weight(1f),
                    enabled = cameraReady && !processing,
                    onClick = {
                        processing = true
                        message = "Leyendo etiqueta..."
                        // El marco se pasa en fracciones de la vista: asi el OCR
                        // recorta la foto a la banda que el usuario ve encuadrada.
                        val anchoVista = tamanoVista.width.toFloat()
                        val altoVista = tamanoVista.height.toFloat()
                        val marco = if (anchoVista > 0f && altoVista > 0f) {
                            val margenPx = with(density) { margenRecuadro.toPx() }
                            val altoPx = with(density) { altoRecuadro.toPx() }
                            MarcoCaptura(
                                izquierda = margenPx / anchoVista,
                                arriba = ((altoVista - altoPx) / 2f) / altoVista,
                                derecha = (anchoVista - margenPx) / anchoVista,
                                abajo = ((altoVista + altoPx) / 2f) / altoVista,
                                aspectoVista = anchoVista / altoVista
                            )
                        } else {
                            null
                        }
                        captureController.capture(
                            context = context,
                            onCaptured = { uri ->
                                OcrHelper.runOcr(context, uri, marco) { text ->
                                    processing = false
                                    runCatching { uri.path?.let { File(it).delete() } }
                                    scope.launch { MorsePlayer.play(MorseFeedback.forScan(text)) }
                                    onOcrReady(text)
                                }
                            },
                            onError = { error ->
                                processing = false
                                message = error
                            }
                        )
                    }
                ) {
                    if (processing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(24.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text("Capturar")
                    }
                }
            }
        }
    }
}

@Composable
private fun OcrEditScreen(
    initialText: String,
    onBack: () -> Unit,
    onAnalyze: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var editedText by rememberSaveable(initialText) { mutableStateOf(initialText) }

    Column(
        modifier = modifier.fillMaxSize().padding(20.dp)
    ) {
        Text("Texto reconocido", style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(4.dp))
        Text(
            "Puedes corregir el texto antes de analizarlo.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(16.dp))

        OutlinedTextField(
            value = editedText,
            onValueChange = { editedText = it },
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            label = { Text("Texto OCR") },
            minLines = 10,
            shape = RoundedCornerShape(12.dp)
        )

        Spacer(Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(
                onClick = onBack,
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Atras")
            }

            Button(
                modifier = Modifier.weight(1f),
                onClick = { if (editedText.isNotBlank()) onAnalyze(editedText) },
                enabled = editedText.isNotBlank(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Analizar")
            }
        }
    }
}

@Composable
private fun AnalyzingScreen(
    modifier: Modifier = Modifier,
    errorMessage: String? = null,
    onBack: () -> Unit = {}
) {
    if (errorMessage != null) {
        Column(
            modifier = modifier.fillMaxSize().padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                "No se pudo completar el análisis",
                style = MaterialTheme.typography.headlineSmall,
                color = RedError,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(12.dp))
            Text(
                errorMessage,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(20.dp))
            Button(onClick = onBack, shape = RoundedCornerShape(12.dp)) {
                Text("Volver")
            }
        }
        return
    }

    val infiniteTransition = rememberInfiniteTransition(label = "analyzing")
    val progress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "progress"
    )
    val dotCount by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 3f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "dots"
    )

    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(modifier = Modifier.size(80.dp), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(
                progress = { progress },
                modifier = Modifier.size(80.dp),
                color = MaterialTheme.colorScheme.primary,
                strokeWidth = 6.dp
            )
            Icon(
                imageVector = Icons.Default.LocalFlorist,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(36.dp)
            )
        }
        Spacer(Modifier.height(24.dp))
        val dots = ".".repeat(dotCount.toInt())
        Text(
            "Analizando$dots",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Medium
        )
        Spacer(Modifier.height(8.dp))
        Text(
            "Procesando informacion nutricional",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ResultScreen(
    result: FullAnalysis?,
    saveState: AnalysisSaveState,
    onSaveAnalysis: () -> Unit,
    onDiscardAnalysis: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    LaunchedEffect(result?.timestamp) {
        result?.let { MorsePlayer.play(MorseFeedback.forResult(it)) }
    }
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {
        Text("Resultado del análisis", style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(16.dp))

        if (result == null) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Text(
                    "No hay ningun analisis disponible.",
                    modifier = Modifier.padding(16.dp),
                    style = MaterialTheme.typography.bodyLarge
                )
            }
        } else {
            MorseResultBanner(
                signal = MorseFeedback.forResult(result),
                reasons = result.recommendation.reasons
            )

            Spacer(Modifier.height(16.dp))

            RecommendationCard(recommendation = result.recommendation)

            Spacer(Modifier.height(16.dp))

            AnalysisSectionCard(
                title = "Glucosa",
                label = result.glucose.label,
                icon = Icons.Default.WaterDrop
            ) {
                result.glucose.carbs?.let { NutrientBar(label = "Hidratos de carbono", value = it) }
                Spacer(Modifier.height(8.dp))
                result.glucose.sugars?.let { NutrientBar(label = "Azúcares", value = it) }
                Spacer(Modifier.height(8.dp))
                result.glucose.fiber?.let { NutrientBar(label = "Fibra", value = it) }
                Spacer(Modifier.height(12.dp))
                Text(
                    text = result.glucose.reason,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(Modifier.height(12.dp))

            AnalysisSectionCard(
                title = "Ácido úrico",
                label = result.uricAcid.label,
                icon = Icons.Default.Favorite
            ) {
                Text(
                    text = result.uricAcid.reason,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(Modifier.height(12.dp))

            RestrictionsResultCard(result = result)

            Spacer(Modifier.height(24.dp))

            if (result.scannedWith.isNotEmpty()) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (result.scannedWith == "OCR") Icons.Default.CameraAlt else Icons.Default.QrCodeScanner,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            "Escaneado con: ${result.scannedWith}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
            }

            ShareAnalysisButton(
                context = androidx.compose.ui.platform.LocalContext.current,
                result = result,
                productName = null
            )
            Spacer(Modifier.height(8.dp))

            AnalysisSaveCard(
                state = saveState,
                onSave = onSaveAnalysis,
                onDiscard = onDiscardAnalysis
            )
            Spacer(Modifier.height(8.dp))

            Button(
                onClick = onBack,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Volver al inicio")
            }
        }
    }
}

private fun formatVal(v: Double): String {
    return if (v == v.toLong().toDouble()) v.toLong().toString() else "%.1f".format(v)
}

private fun shortVersionLabel(): String {
    val parts = BuildConfig.VERSION_NAME.split(".")
    return "V-" + parts.take(2).joinToString(".")
}

@Composable
private fun BarcodeScannerScreen(
    onBack: () -> Unit,
    onProductFound: (ProductInfo) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    var message by rememberSaveable { mutableStateOf("Apunta la camara al codigo de barras.") }
    var scanning by rememberSaveable { mutableStateOf(true) }
    val scope = rememberCoroutineScope()
    var tamanoVista by remember { mutableStateOf(IntSize.Zero) }

    val altoRecuadro = 120.dp
    val margenRecuadro = 40.dp
    val sombra = Color.Black.copy(alpha = 0.45f)

    // Solo se aceptan codigos cuyo centro caiga en esta franja.
    val marco = remember(tamanoVista, density) {
        val ancho = tamanoVista.width.toFloat()
        val alto = tamanoVista.height.toFloat()
        if (ancho <= 0f || alto <= 0f) {
            null
        } else {
            val margenPx = with(density) { margenRecuadro.toPx() }
            val altoPx = with(density) { altoRecuadro.toPx() }
            MarcoCaptura(
                izquierda = margenPx / ancho,
                arriba = ((alto - altoPx) / 2f) / alto,
                derecha = (ancho - margenPx) / ancho,
                abajo = ((alto + altoPx) / 2f) / alto,
                aspectoVista = ancho / alto
            )
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged { tamanoVista = it }
    ) {
        BarcodeScannerPreview(
            enabled = scanning,
            modifier = Modifier.fillMaxSize(),
            marco = marco,
            onBarcodeDetected = { raw ->
                if (scanning) {
                    scanning = false
                    val code = extractBarcodeFromQr(raw)
                    message = "Codigo detectado: $code"
                    scope.launch {
                        message = "Buscando producto $code..."
                        val cacheDao = NutriControlDatabase.getDatabase(context).cachedProductDao()
                        val product = OpenFoodFactsApi.lookupBarcode(code, cacheDao)
                        scope.launch { MorsePlayer.play(MorseFeedback.forScan(product.found)) }
                        onProductFound(product)
                    }
                }
            },
            onError = { message = it }
        )

        // Se oscurece solo lo que queda fuera del recuadro.
        Column(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .background(sombra)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(altoRecuadro)
            ) {
                Box(
                    modifier = Modifier
                        .width(margenRecuadro)
                        .fillMaxHeight()
                        .background(sombra)
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.dp)
                            .background(GreenSuccess)
                            .align(Alignment.TopCenter)
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.dp)
                            .background(GreenSuccess)
                            .align(Alignment.BottomCenter)
                    )
                    Box(
                        modifier = Modifier
                            .width(2.dp)
                            .fillMaxHeight()
                            .background(GreenSuccess)
                            .align(Alignment.CenterStart)
                    )
                    Box(
                        modifier = Modifier
                            .width(2.dp)
                            .fillMaxHeight()
                            .background(GreenSuccess)
                            .align(Alignment.CenterEnd)
                    )
                    Text(
                        text = "Código de barras aquí",
                        color = Color.White.copy(alpha = 0.8f),
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 8.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .width(margenRecuadro)
                        .fillMaxHeight()
                        .background(sombra)
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .background(sombra)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.9f))
                .padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (!scanning) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                }
                Text(message, style = MaterialTheme.typography.bodyMedium)
            }
            Spacer(Modifier.height(12.dp))
            OutlinedButton(onClick = onBack, shape = RoundedCornerShape(12.dp)) {
                Text("Atras")
            }
        }
    }
}

@Composable
internal fun BarcodeResultScreen(
    product: ProductInfo?,
    result: FullAnalysis?,
    saveState: AnalysisSaveState,
    onSaveAnalysis: () -> Unit,
    onDiscardAnalysis: () -> Unit,
    onBack: () -> Unit,
    onScanLabel: () -> Unit,
    modifier: Modifier = Modifier
) {
    LaunchedEffect(result?.timestamp) {
        result?.let { MorsePlayer.play(MorseFeedback.forResult(it)) }
    }
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {
        Text("Resultado por código de barras", style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(16.dp))

        if (product == null) {
            Text("No hay datos disponibles.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.QrCodeScanner,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                    Column {
                        Text("Codigo de barras", style = MaterialTheme.typography.labelMedium)
                        Text(product.barcode, style = MaterialTheme.typography.titleMedium)
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            if (!product.found) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = RedError.copy(alpha = 0.1f))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            "Producto no encontrado",
                            style = MaterialTheme.typography.titleMedium,
                            color = RedError
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            product.error ?: "Este codigo no esta en la base de datos de Open Food Facts.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(12.dp))
                        Button(
                            onClick = onScanLabel,
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Escanear etiqueta de todos modos")
                        }
                    }
                }
            } else {
                product.productName?.let { name ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text("Producto", style = MaterialTheme.typography.labelMedium)
                            Text(name, style = MaterialTheme.typography.titleMedium)
                            product.brands?.let {
                                Text(
                                    "Marca: $it",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                }

                product.nutriscoreGrade?.let { grade ->
                    val gradeLabel = when (grade.lowercase()) {
                        "a" -> "A - Excelente"
                        "b" -> "B - Bueno"
                        "c" -> "C - Regular"
                        "d" -> "D - Malo"
                        "e" -> "E - Muy mala"
                        else -> grade.uppercase()
                    }
                    val gradeColor = when (grade.lowercase()) {
                        "a", "b" -> GreenSuccess
                        "c" -> OrangeWarning
                        else -> RedError
                    }
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = gradeColor.copy(alpha = 0.1f))
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.BarChart,
                                contentDescription = null,
                                tint = gradeColor,
                                modifier = Modifier.size(28.dp)
                            )
                            Column {
                                Text("Nutri-Score", style = MaterialTheme.typography.labelMedium)
                                Text(
                                    gradeLabel,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = gradeColor
                                )
                                Text(
                                    "Calificacion de la A (mejor) a la E (peor). Definida por el Gobierno de Francia y adoptada por la Union Europea.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                product.lastModified?.let { millis ->
                                    Spacer(Modifier.height(4.dp))
                                    val fecha = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
                                        .format(Date(millis))
                                    Text(
                                        "Basado en los datos del producto, editados por ultima vez el $fecha en Open Food Facts.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                }

                if (result != null) {
                    MorseResultBanner(
                        signal = MorseFeedback.forResult(result),
                        reasons = result.recommendation.reasons
                    )
                    Spacer(Modifier.height(12.dp))

                    RecommendationCard(recommendation = result.recommendation)
                    Spacer(Modifier.height(12.dp))

                    AnalysisSectionCard(
                        title = "Glucosa",
                        label = result.glucose.label,
                        icon = Icons.Default.WaterDrop
                    ) {
                        result.glucose.carbs?.let { NutrientBar(label = "Hidratos de carbono", value = it) }
                        Spacer(Modifier.height(8.dp))
                        result.glucose.sugars?.let { NutrientBar(label = "Azúcares", value = it) }
                        Spacer(Modifier.height(8.dp))
                        result.glucose.fiber?.let { NutrientBar(label = "Fibra", value = it) }
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = result.glucose.reason,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.height(12.dp))

                    AnalysisSectionCard(
                        title = "Ácido úrico",
                        label = result.uricAcid.label,
                        icon = Icons.Default.Favorite
                    ) {
                        Text(
                            text = result.uricAcid.reason,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.height(12.dp))

                    RestrictionsResultCard(result = result)
                }

                if (product.nutrimentsPer100g.isNotEmpty()) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                "Información nutricional (por 100 g)",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Spacer(Modifier.height(12.dp))

                            val labels = listOf(
                                Triple("energy-kcal", "Energía", "kcal"),
                                Triple("carbohydrates", "Hidratos de carbono", "g"),
                                Triple("sugars", "Azúcares", "g"),
                                Triple("fiber", "Fibra", "g"),
                                Triple("proteins", "Proteínas", "g"),
                                Triple("fat", "Grasas", "g"),
                                Triple("saturated-fat", "Grasas saturadas", "g"),
                                Triple("trans-fat", "Grasas trans", "g"),
                                Triple("salt", "Sal", "g"),
                                Triple("sodium", "Sodio", "mg")
                            )

                            for ((key, label, unidad) in labels) {
                                product.nutrimentsPer100g[key]?.let { value ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 4.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(label, style = MaterialTheme.typography.bodyMedium)
                                        Text(
                                            "${formatVal(value)} $unidad",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(20.dp))
            if (result != null) {
                ShareAnalysisButton(
                    context = androidx.compose.ui.platform.LocalContext.current,
                    result = result,
                    productName = product.productName
                )
                Spacer(Modifier.height(8.dp))

                AnalysisSaveCard(
                    state = saveState,
                    onSave = onSaveAnalysis,
                    onDiscard = onDiscardAnalysis
                )
                Spacer(Modifier.height(8.dp))
            }
            Button(
                onClick = onBack,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Volver al inicio")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProfileScreen(
    initialProfile: UserProfileEntity?,
    profileLoaded: Boolean,
    sugerencias: ClinicalProfileSuggestions,
    seleccion: ImportSelection,
    cargandoSugerencias: Boolean,
    historialImportado: Boolean,
    nombreArchivoHistorial: String,
    historialImportadoEl: Long,
    resumenHistorial: String,
    mensaje: String?,
    backupMessage: String?,
    onExportBackup: (android.net.Uri) -> Unit,
    onImportBackup: (android.net.Uri) -> Unit,
    onClearBackupMessage: () -> Unit,
    onAlternarCondicion: (String) -> Unit,
    onAplicarSeleccion: () -> Unit,
    onImportarHistorial: (android.net.Uri) -> Unit,
    onOlvidarHistorial: () -> Unit,
    onLimpiarMensaje: () -> Unit,
    onBack: () -> Unit,
    onOpenRestrictions: () -> Unit,
    onOpenSemaphore: () -> Unit,
    onSave: (UserProfileEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val exportBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri -> if (uri != null) onExportBackup(uri) }

    val importBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) onImportBackup(uri) }

    if (!profileLoaded) {
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }
    val profile = initialProfile ?: UserProfileEntity()
    var name by rememberSaveable(profile.name) { mutableStateOf(profile.name) }
    var weight by rememberSaveable(profile.weight) { mutableStateOf(profile.weight.toString()) }
    var height by rememberSaveable(profile.height) { mutableStateOf(profile.height.toString()) }
    var activityLevel by rememberSaveable(profile.activityLevel.name) {
        mutableStateOf(profile.activityLevel)
    }
    val conditions = rememberSaveable(
        saver = listSaver(
            save = { it.map(MedicalCondition::name) },
            restore = { nombres -> nombres.map(MedicalCondition::valueOf).toMutableStateList() }
        )
    ) { profile.conditions.toMutableStateList() }
    val customConditions = rememberSaveable(
        saver = listSaver(
            save = { it.toList() },
            restore = { valores -> valores.toMutableStateList() }
        )
    ) { profile.customConditions.toMutableStateList() }

    // La importación desde el Estudio Clínico escribe directamente en el perfil
    // guardado, así que la lista local se sincroniza para que el usuario vea lo
    // que acaba de añadir sin salir de la pantalla.
    LaunchedEffect(profile.customConditions, profile.conditions) {
        val nuevas = profile.customConditions.filterNot { nueva ->
            customConditions.any { it.equals(nueva, ignoreCase = true) }
        }
        customConditions.addAll(nuevas)
        conditions.clear()
        conditions.addAll(profile.conditions)
    }
    var newConditionText by rememberSaveable { mutableStateOf("") }
    var activityExpanded by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState())
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Green40, Teal40)
                    )
                )
                .padding(horizontal = 24.dp, vertical = 28.dp)
        ) {
            Column {
                Text(
                    text = "Perfil personal",
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color.White
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Configura tus datos para un analisis mas preciso",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.85f)
                )
            }
        }

        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Datos personales", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Nombre") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        singleLine = true
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedTextField(
                            value = weight,
                            onValueChange = { weight = it },
                            label = { Text("Peso (kg)") },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = height,
                            onValueChange = { height = it },
                            label = { Text("Altura (cm)") },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            singleLine = true
                        )
                    }
                    val peso = weight.toDoubleOrNull()
                    val altura = height.toDoubleOrNull()
                    if (peso != null && altura != null && altura > 0) {
                        val imc = peso / ((altura / 100.0) * (altura / 100.0))
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "IMC orientativo: %.1f".format(imc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Actividad fisica", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(12.dp))
                    ExposedDropdownMenuBox(
                        expanded = activityExpanded,
                        onExpandedChange = { activityExpanded = it }
                    ) {
                        OutlinedTextField(
                            value = activityLevel.name.replace("_", " ").lowercase()
                                .replaceFirstChar { it.uppercase() },
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Nivel de actividad") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = activityExpanded) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
                            shape = RoundedCornerShape(12.dp)
                        )
                        ExposedDropdownMenu(
                            expanded = activityExpanded,
                            onDismissRequest = { activityExpanded = false }
                        ) {
                            ActivityLevel.entries.forEach { level ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            level.name.replace("_", " ").lowercase()
                                                .replaceFirstChar { it.uppercase() }
                                        )
                                    },
                                    onClick = {
                                        activityLevel = level
                                        activityExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Condiciones medicas", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    MedicalCondition.entries.forEach { condition ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp)
                        ) {
                            Checkbox(
                                checked = conditions.contains(condition),
                                onCheckedChange = { checked ->
                                    if (checked) conditions.add(condition)
                                    else conditions.remove(condition)
                                }
                            )
                            Text(
                                condition.name.replace("_", " ").lowercase()
                                    .replaceFirstChar { it.uppercase() }
                            )
                        }
                    }
                }
            }

            HistorialClinicoCard(
                historialImportado = historialImportado,
                nombreArchivo = nombreArchivoHistorial,
                importadoEl = historialImportadoEl,
                resumen = resumenHistorial,
                onImportar = onImportarHistorial,
                onOlvidar = onOlvidarHistorial
            )

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Copia de seguridad", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Incluye perfil, historial de escaneos, historial clínico, ajustes del " +
                            "semáforo y caché de productos. El archivo contiene datos clínicos: " +
                            "guárdalo en un lugar seguro.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (backupMessage != null) {
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                backupMessage,
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            TextButton(
                                onClick = onClearBackupMessage
                            ) {
                                Text("X")
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            modifier = Modifier.weight(1f),
                            onClick = {
                                val fecha = SimpleDateFormat("yyyyMMdd_HHmm", Locale.getDefault())
                                    .format(Date())
                                exportBackupLauncher.launch("nutricontrol_backup_$fecha.json")
                            },
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Exportar copia")
                        }
                        OutlinedButton(
                            modifier = Modifier.weight(1f),
                            onClick = {
                                importBackupLauncher.launch(
                                    arrayOf(
                                        "application/json",
                                        "text/plain",
                                        "application/octet-stream",
                                        "*/*"
                                    )
                                )
                            },
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Restaurar copia")
                        }
                    }
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Enfermedades conocidas", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Agrega condiciones o enfermedades actuales para un analisis mas preciso",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(12.dp))

                    MensajeImportacion(mensaje = mensaje, onDescartar = onLimpiarMensaje)

                    EstudioClinicoCondicionesSection(
                        sugerencias = sugerencias,
                        seleccion = seleccion,
                        cargando = cargandoSugerencias,
                        historialImportado = historialImportado,
                        yaEnPerfil = { etiqueta ->
                            customConditions.any { it.equals(etiqueta, ignoreCase = true) }
                        },
                        onAlternar = onAlternarCondicion,
                        onAplicar = onAplicarSeleccion
                    )

                    Spacer(Modifier.height(12.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = newConditionText,
                            onValueChange = { newConditionText = it },
                            label = { Text("Ej: Asma, Colesterol alto...") },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            singleLine = true
                        )
                        Button(
                            onClick = {
                                val trimmed = newConditionText.trim()
                                if (trimmed.isNotEmpty() && !customConditions.contains(trimmed)) {
                                    customConditions.add(trimmed)
                                    newConditionText = ""
                                }
                            },
                            enabled = newConditionText.trim().isNotEmpty(),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("+")
                        }
                    }
                    if (customConditions.isNotEmpty()) {
                        Spacer(Modifier.height(12.dp))
                        customConditions.forEach { condition ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 2.dp)
                            ) {
                                Text(
                                    text = condition,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = { customConditions.remove(condition) }
                                ) {
                                    Text(
                                        "X",
                                        color = MaterialTheme.colorScheme.error,
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Sistema de recomendacion", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Segun tus enfermedades conocidas, cada producto analizado se clasifica con estos colores:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(12.dp))
                    RecommendationLegendRow(
                        color = GreenSuccess,
                        title = "Recomendado",
                        subtitle = "Apto para tu perfil"
                    )
                    Spacer(Modifier.height(8.dp))
                    RecommendationLegendRow(
                        color = OrangeWarning,
                        title = "Restringir",
                        subtitle = "Consumir con moderacion o en raciones pequenas"
                    )
                    Spacer(Modifier.height(8.dp))
                    RecommendationLegendRow(
                        color = RedError,
                        title = "No recomendado",
                        subtitle = "Evitar por incompatibilidad con tu perfil"
                    )
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                onClick = onOpenRestrictions
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.BarChart,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Restricciones alimentarias",
                            style = MaterialTheme.typography.titleMedium
                        )
                        val restrictionCount = profile.selectedAllergenIds.size +
                            profile.bannedAdditiveCodes.size +
                            profile.bannedIngredients.size +
                            profile.enabledNutrientLimits.size
                        Text(
                            text = if (restrictionCount > 0)
                                "$restrictionCount restriccion activa"
                            else
                                "Alergenos, aditivos, ingredientes y limites",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = ">",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                onClick = onOpenSemaphore
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(GreenSuccess.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocalFlorist,
                            contentDescription = null,
                            tint = GreenSuccess,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Semáforo de alimentos",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = if (historialImportado) {
                                "Verde, amarillo y rojo ajustados a tu historial clinico"
                            } else {
                                "Catalogo general de alimentos, aditivos, colorantes y edulcorantes"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = ">",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onBack,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Atras")
                }
                Button(
                    modifier = Modifier.weight(1f),
                    onClick = {
                        val condicionesParaGuardar =
                            if (conditions.any { it != MedicalCondition.NINGUNO }) {
                                conditions.filter { it != MedicalCondition.NINGUNO }
                            } else {
                                conditions.toList()
                            }
                        onSave(
                            profile.copy(
                                name = name,
                                weight = weight.toDoubleOrNull() ?: profile.weight,
                                height = height.toDoubleOrNull() ?: profile.height,
                                activityLevel = activityLevel,
                                conditions = condicionesParaGuardar,
                                customConditions = customConditions.toList()
                            )
                        )
                    },
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Guardar")
                }
            }
        }
    }
}

@Composable
private fun RecommendationLegendRow(
    color: Color,
    title: String,
    subtitle: String
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(16.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(color)
        )
        Spacer(Modifier.width(12.dp))
        Column {
            Text(
                title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium
            )
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun HistoryScreen(
    history: List<ProductHistoryEntity>,
    menuHistory: List<MenuHistoryEntity>,
    onBack: () -> Unit,
    onViewItem: (ProductHistoryEntity) -> Unit,
    onDeleteItem: (ProductHistoryEntity) -> Unit,
    onViewMenu: (MenuHistoryEntity) -> Unit,
    onDeleteMenu: (MenuHistoryEntity) -> Unit,
    onClearAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showClearDialog by rememberSaveable { mutableStateOf(false) }
    var productoAEliminar by remember { mutableStateOf<ProductHistoryEntity?>(null) }
    var menuAEliminar by remember { mutableStateOf<MenuHistoryEntity?>(null) }

    Column(modifier = modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Green40, Teal40)
                    )
                )
                .padding(horizontal = 24.dp, vertical = 28.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Historial",
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                    Spacer(Modifier.height(4.dp))
                    val resumen = buildList {
                        if (history.isNotEmpty()) {
                            add(
                                if (history.size == 1) "1 escaneo"
                                else "${history.size} escaneos"
                            )
                        }
                        if (menuHistory.isNotEmpty()) {
                            add(
                                if (menuHistory.size == 1) "1 carta"
                                else "${menuHistory.size} cartas"
                            )
                        }
                    }.joinToString(" · ").ifEmpty { "Sin elementos" }
                    Text(
                        text = resumen,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                }
                if (history.isNotEmpty() || menuHistory.isNotEmpty()) {
                    TextButton(onClick = { showClearDialog = true }) {
                        Text("Vaciar", color = Color.White)
                    }
                }
            }
        }

        if (history.isEmpty() && menuHistory.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Default.History,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                    modifier = Modifier.size(64.dp)
                )
                Spacer(Modifier.height(16.dp))
                Text(
                    "No hay productos ni cartas en el historial.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "Escanea un producto o una carta QR para verlo aquí.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    textAlign = TextAlign.Center
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(top = 16.dp, bottom = 80.dp)
            ) {
                if (menuHistory.isNotEmpty()) {
                    item(key = "titulo-cartas") {
                        Text(
                            text = "CARTAS ANALIZADAS",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(top = 4.dp, bottom = 2.dp)
                        )
                    }
                    items(menuHistory, key = { "menu-${it.id}" }) { item ->
                        MenuHistoryCard(
                            item = item,
                            onView = { onViewMenu(item) },
                            onDelete = { menuAEliminar = item }
                        )
                    }
                }

                if (history.isNotEmpty()) {
                    if (menuHistory.isNotEmpty()) {
                        item(key = "titulo-productos") {
                            Text(
                                text = "PRODUCTOS",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(top = 10.dp, bottom = 2.dp)
                            )
                        }
                    }
                    items(history, key = { "producto-${it.id}" }) { item ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            onClick = { onViewItem(item) },
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(
                                            if (item.overallLabel == "SIN ALERTAS")
                                                GreenSuccess.copy(alpha = 0.15f)
                                            else
                                                RedError.copy(alpha = 0.15f)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (item.overallLabel == "SIN ALERTAS")
                                            Icons.Default.LocalFlorist
                                        else
                                            Icons.Default.Favorite,
                                        contentDescription = null,
                                        tint = if (item.overallLabel == "SIN ALERTAS")
                                            GreenSuccess
                                        else
                                            RedError,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            item.productName.ifEmpty {
                                                item.barcode.ifEmpty { "Sin nombre" }
                                            },
                                            style = MaterialTheme.typography.titleSmall,
                                            modifier = Modifier.weight(1f)
                                        )
                                        IconButton(
                                            onClick = { productoAEliminar = item },
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Delete,
                                                contentDescription = "Eliminar análisis",
                                                tint = RedError,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                    if (item.brand.isNotEmpty()) {
                                        Text(
                                            item.brand,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    val date = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
                                        .format(Date(item.scanDate))
                                    Text(
                                        date,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    ResultBadge(label = item.overallLabel)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    productoAEliminar?.let { item ->
        AlertDialog(
            onDismissRequest = { productoAEliminar = null },
            title = { Text("Eliminar análisis") },
            text = {
                Text(
                    "Se eliminará este análisis del historial. " +
                        "Esta acción no se puede deshacer."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteItem(item)
                        productoAEliminar = null
                    }
                ) {
                    Text("Eliminar", color = RedError)
                }
            },
            dismissButton = {
                TextButton(onClick = { productoAEliminar = null }) {
                    Text("Cancelar")
                }
            }
        )
    }

    menuAEliminar?.let { item ->
        AlertDialog(
            onDismissRequest = { menuAEliminar = null },
            title = { Text("Eliminar carta") },
            text = {
                Text(
                    "Se eliminará esta carta del historial. " +
                        "Esta acción no se puede deshacer."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteMenu(item)
                        menuAEliminar = null
                    }
                ) {
                    Text("Eliminar", color = RedError)
                }
            },
            dismissButton = {
                TextButton(onClick = { menuAEliminar = null }) {
                    Text("Cancelar")
                }
            }
        )
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text("Vaciar historial") },
            text = {
                Text("Se eliminarán todos los productos y cartas del historial. Esta acción no se puede deshacer.")
            },
            confirmButton = {
                TextButton(onClick = {
                    onClearAll()
                    showClearDialog = false
                }) {
                    Text("Vaciar", color = RedError)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text("Cancelar")
                }
            }
        )
    }
}

@Composable
private fun MenuHistoryCard(
    item: MenuHistoryEntity,
    onView: () -> Unit,
    onDelete: () -> Unit
) {
    val color = when {
        item.dangerCount > 0 -> RedError
        item.warningCount > 0 -> OrangeWarning
        else -> GreenSuccess
    }
    val etiqueta = if (item.dangerCount > 0 || item.warningCount > 0) "REVISAR" else "SIN ALERTAS"
    val fuente = if (item.source == "PDF") "PDF" else "Web"

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        onClick = onView,
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(color.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.QrCodeScanner,
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = item.domain.ifBlank { "Carta de restaurante" },
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Eliminar carta",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                Text(
                    text = if (item.dishesCount == 1) {
                        "1 plato · $fuente"
                    } else {
                        "${item.dishesCount} platos · $fuente"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
                        .format(Date(item.savedAt)),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                )
                Spacer(Modifier.height(6.dp))
                ResultBadge(label = etiqueta)
            }
        }
    }
}

private fun extractBarcodeFromQr(raw: String): String {
    val barcodePatterns = listOf(
        Regex("""openfoodfacts\.org/product/(\d+)"""),
        Regex("""world\.openfoodfacts\.org/product/(\d+)"""),
        Regex("""/product/(\d+)"""),
        Regex("""(\d{8,14})""")
    )
    for (pattern in barcodePatterns) {
        val match = pattern.find(raw)
        if (match != null) return match.groupValues[1]
    }
    return raw
}

