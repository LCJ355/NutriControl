package com.nutricontrol.app.camera

import android.content.Context
import android.net.Uri
import android.util.Range
import android.util.Size
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.core.UseCaseGroup
import androidx.camera.core.ViewPort
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import java.io.File
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

/**
 * Limita cuantos fotogramas se analizan por segundo.
 *
 * La camara entrega unos 30 fotogramas por segundo y analizarlos todos dispara el
 * consumo: medido en un OPPO A5, mantener el escaner de codigos de barras abierto
 * costaba alrededor del 111 % de un nucleo de CPU de forma continua. Un codigo de
 * barras no necesita 30 lecturas por segundo, asi que se analiza unos pocos y el
 * resto se descartan cerrando el fotograma cuanto antes para no gastar bateria.
 *
 * Es logica pura para poder comprobarse en pruebas: recibe el reloj como parametro.
 */
internal class LimitadorDeFotogramas(private val intervaloMs: Long) {

    private var ultimoAnalisis = Long.MIN_VALUE

    /** Verdadero si toca analizar el fotograma correspondiente a [ahoraMs]. */
    fun debeAnalizar(ahoraMs: Long): Boolean {
        if (ultimoAnalisis != Long.MIN_VALUE && ahoraMs - ultimoAnalisis < intervaloMs) {
            return false
        }
        ultimoAnalisis = ahoraMs
        return true
    }
}

/** Analiza como maximo [MAX_FOTOGRAMAS_POR_SEGUNDO] fotogramas por segundo. */
private const val MAX_FOTOGRAMAS_POR_SEGUNDO = 4

/**
 * Indica si el centro de una deteccion cae dentro del recuadro visible.
 *
 * CameraX entrega los fotogramas ya recortados al area de la vista previa
 * (ViewPort), asi que basta normalizar las coordenadas con el tamano del
 * fotograma analizado.
 */
internal fun centroDentroDelMarco(
    centroX: Float,
    centroY: Float,
    anchoImagen: Int,
    altoImagen: Int,
    rotacionGrados: Int,
    marco: MarcoCaptura
): Boolean {
    // ML Kit devuelve las coordenadas sobre la imagen ya girada a vertical.
    val girada = rotacionGrados == 90 || rotacionGrados == 270
    val ancho = if (girada) altoImagen else anchoImagen
    val alto = if (girada) anchoImagen else altoImagen
    if (ancho <= 0 || alto <= 0) return false
    val x = centroX / ancho
    val y = centroY / alto
    return x >= marco.izquierda && x <= marco.derecha &&
        y >= marco.arriba && y <= marco.abajo
}

/**
 * Controlador que expone la captura de imagen de la camara a la capa de UI.
 * Se crea con [rememberImageCaptureController] y se vincula dentro de
 * [CameraPreviewWithCapture].
 */
class ImageCaptureController internal constructor() {

    internal var imageCapture: ImageCapture? = null

    val isReady: Boolean
        get() = imageCapture != null

    fun capture(
        context: Context,
        onCaptured: (Uri) -> Unit,
        onError: (String) -> Unit
    ) {
        val capture = imageCapture ?: run {
            onError("La camara no esta lista todavia.")
            return
        }

        val file = File.createTempFile("label_", ".jpg", context.cacheDir)
        val options = ImageCapture.OutputFileOptions.Builder(file).build()

        capture.takePicture(
            options,
            ContextCompat.getMainExecutor(context),
            object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                    onCaptured(Uri.fromFile(file))
                }

                override fun onError(exception: ImageCaptureException) {
                    onError("Error al capturar: ${exception.message}")
                }
            }
        )
    }
}

/** Selecciona como maximo [ancho]x[alto] para no analizar fotogramas mas grandes de lo necesario. */
private fun resolucionAcotada(ancho: Int, alto: Int): ResolutionSelector =
    ResolutionSelector.Builder()
        .setResolutionStrategy(
            ResolutionStrategy(
                Size(ancho, alto),
                ResolutionStrategy.FALLBACK_RULE_CLOSEST_LOWER_THEN_HIGHER
            )
        )
        .build()

@Composable
fun rememberImageCaptureController(): ImageCaptureController =
    remember { ImageCaptureController() }

/**
 * Vista previa de camara con soporte de captura de fotografia.
 * El [controller] resultante permite disparar la captura desde la UI.
 */
@Composable
fun CameraPreviewWithCapture(
    controller: ImageCaptureController,
    modifier: Modifier = Modifier,
    onReady: () -> Unit = {},
    onError: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val previewView = remember { PreviewView(context) }
    val currentOnReady by rememberUpdatedState(onReady)
    val currentOnError by rememberUpdatedState(onError)

    DisposableEffect(lifecycleOwner) {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        cameraProviderFuture.addListener({
            try {
                val cameraProvider = cameraProviderFuture.get()
                val preview = Preview.Builder().build().also {
                    it.surfaceProvider = previewView.surfaceProvider
                }
                val capture = ImageCapture.Builder().build()

                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(
                    lifecycleOwner,
                    CameraSelector.DEFAULT_BACK_CAMERA,
                    preview,
                    capture
                )
                controller.imageCapture = capture
                currentOnReady()
            } catch (e: Exception) {
                currentOnError("No se pudo iniciar la camara: ${e.message}")
            }
        }, ContextCompat.getMainExecutor(context))

        onDispose {
            controller.imageCapture = null
            runCatching {
                ProcessCameraProvider.getInstance(context).get().unbindAll()
            }
        }
    }

    AndroidView(
        modifier = modifier,
        factory = { previewView }
    )
}

/**
 * Vista previa de camara con deteccion de codigos de barras.
 * Cuando [enabled] es true se analizan los fotogramas y se emite el primer
 * codigo detectado a traves de [onBarcodeDetected].
 *
 * El analisis esta limitado en frecuencia y en resolucion, y se ejecuta en su
 * propio hilo: hacerlo en el hilo principal obligaba a la CPU a trabajar de forma
 * continua y con la maxima prioridad mientras el escaner estaba abierto.
 */
@Composable
fun BarcodeScannerPreview(
    enabled: Boolean,
    modifier: Modifier = Modifier,
    marco: MarcoCaptura? = null,
    soloQr: Boolean = false,
    onBarcodeDetected: (String) -> Unit,
    onError: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val previewView = remember { PreviewView(context) }
    val currentEnabled by rememberUpdatedState(enabled)
    val currentMarco by rememberUpdatedState(marco)
    val currentOnBarcode by rememberUpdatedState(onBarcodeDetected)
    val currentOnError by rememberUpdatedState(onError)

    val barcodeScanner = remember(soloQr) {
        val formatos = if (soloQr) {
            intArrayOf(Barcode.FORMAT_QR_CODE)
        } else {
            intArrayOf(
                Barcode.FORMAT_EAN_13,
                Barcode.FORMAT_EAN_8,
                Barcode.FORMAT_UPC_A,
                Barcode.FORMAT_UPC_E,
                Barcode.FORMAT_CODE_128,
                Barcode.FORMAT_QR_CODE
            )
        }
        val options = BarcodeScannerOptions.Builder()
            .setBarcodeFormats(formatos[0], *formatos.drop(1).toIntArray())
            .build()
        BarcodeScanning.getClient(options)
    }

    // Un solo hilo basta: el limitador evita que se acumulen analisis, porque un
    // fotograma no se cierra hasta que ML Kit termina con el.
    val hiloAnalisis: ExecutorService = remember { Executors.newSingleThreadExecutor() }

    // El analizador y el escaner viven mientras la pantalla este montada: al
    // desactivarse el escaneo se desvincula la camara, pero no se destruyen, para
    // poder reanudar sin volver a crearlos.
    DisposableEffect(Unit) {
        onDispose {
            barcodeScanner.close()
            hiloAnalisis.shutdown()
        }
    }

    // Con [enabled] en falso no basta con descartar fotogramas: la camara seguiria
    // encendida y gastando bateria durante la busqueda del producto y en cualquier
    // pausa. Se desvincula por completo y se vuelve a vincular al reanudar.
    DisposableEffect(lifecycleOwner, enabled) {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        val limitador = LimitadorDeFotogramas(1000L / MAX_FOTOGRAMAS_POR_SEGUNDO)

        if (!enabled) {
            runCatching {
                cameraProviderFuture.get().unbindAll()
            }
            onDispose { }
        } else {
            cameraProviderFuture.addListener({
                try {
                    val cameraProvider = cameraProviderFuture.get()
                    val preview = Preview.Builder()
                        // 30 fps bastan para ver el encuadre y evitan que la vista
                        // previa se dibuje al doble de ritmo en pantallas de 60 Hz.
                        .setTargetFrameRate(Range(15, 30))
                        .build()
                        .also { it.surfaceProvider = previewView.surfaceProvider }

                    val imageAnalysis = ImageAnalysis.Builder()
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .setResolutionSelector(resolucionAcotada(1280, 720))
                        .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_YUV_420_888)
                        .build()
                        .also { analysis ->
                            analysis.setAnalyzer(hiloAnalisis) { imageProxy ->
                                if (!currentEnabled) {
                                    imageProxy.close()
                                    return@setAnalyzer
                                }
                                val mediaImage = imageProxy.image
                                if (mediaImage == null) {
                                    imageProxy.close()
                                    return@setAnalyzer
                                }
                                if (!limitador.debeAnalizar(System.currentTimeMillis())) {
                                    imageProxy.close()
                                    return@setAnalyzer
                                }
                                val image = InputImage.fromMediaImage(
                                    mediaImage,
                                    imageProxy.imageInfo.rotationDegrees
                                )
                                barcodeScanner.process(image)
                                    .addOnSuccessListener { barcodes ->
                                        val marcoActual = currentMarco
                                        val barcode = barcodes.firstOrNull { candidato ->
                                            val caja = candidato.boundingBox
                                                ?: return@firstOrNull false
                                            if (marcoActual == null) {
                                                true
                                            } else {
                                                centroDentroDelMarco(
                                                    centroX = caja.exactCenterX(),
                                                    centroY = caja.exactCenterY(),
                                                    anchoImagen = mediaImage.width,
                                                    altoImagen = mediaImage.height,
                                                    rotacionGrados = imageProxy.imageInfo.rotationDegrees,
                                                    marco = marcoActual
                                                )
                                            }
                                        }
                                        val raw = barcode?.rawValue
                                        if (!raw.isNullOrBlank() && currentEnabled) {
                                            currentOnBarcode(raw)
                                        }
                                    }
                                    .addOnCompleteListener { imageProxy.close() }
                            }
                        }

                    // Sin un viewport comun, el analisis puede recibir fotogramas de
                    // la resolucion completa del sensor y reescalarlos: trabajo de mas
                    // para buscar un codigo de barras.
                    val viewPort: ViewPort = previewView.viewPort
                        ?: run {
                            currentOnError("La vista previa de la camara no esta lista.")
                            return@addListener
                        }

                    cameraProvider.unbindAll()
                    cameraProvider.bindToLifecycle(
                        lifecycleOwner,
                        CameraSelector.DEFAULT_BACK_CAMERA,
                        UseCaseGroup.Builder()
                            .setViewPort(viewPort)
                            .addUseCase(preview)
                            .addUseCase(imageAnalysis)
                            .build()
                    )
                } catch (e: Exception) {
                    currentOnError("No se pudo iniciar la camara: ${e.message}")
                }
            }, ContextCompat.getMainExecutor(context))

            onDispose {
                runCatching {
                    ProcessCameraProvider.getInstance(context).get().unbindAll()
                }
            }
        }
    }

    AndroidView(
        modifier = modifier,
        factory = { previewView }
    )
}