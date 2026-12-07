package com.nutricontrol.app.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.nutricontrol.app.camera.BarcodeScannerPreview
import com.nutricontrol.app.camera.MarcoCaptura
import com.nutricontrol.app.menu.MenuAlert
import com.nutricontrol.app.menu.MenuAlertLevel
import com.nutricontrol.app.menu.MenuAnalysis
import com.nutricontrol.app.menu.MenuDish
import com.nutricontrol.app.menu.MenuFetcher
import com.nutricontrol.app.menu.MenuSaveState

/** Tarjeta de acceso a la lectura de cartas de restaurante desde Inicio. */
@Composable
fun MenuQrFeatureCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val colors = MaterialTheme.colorScheme
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (enabled) {
                colors.surface
            } else {
                colors.surfaceVariant.copy(alpha = 0.45f)
            }
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (enabled) 1.dp else 0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .background(
                        color = if (enabled) {
                            colors.primary.copy(alpha = 0.10f)
                        } else {
                            colors.onSurfaceVariant.copy(alpha = 0.08f)
                        },
                        shape = RoundedCornerShape(14.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.QrCodeScanner,
                    contentDescription = null,
                    tint = if (enabled) colors.primary else colors.onSurfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.size(24.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Carta QR",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = if (enabled) colors.onSurface else colors.onSurfaceVariant.copy(alpha = 0.5f)
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = "Analiza la carta de un restaurante",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = colors.onSurfaceVariant
            )
        }
    }
}

/**
 * Escaner dedicado a QR de cartas. Solo acepta contenido que sea una URL web;
 * cualquier otro QR se rechaza sin salir de la pantalla.
 */
@Composable
fun MenuQrScreen(
    onBack: () -> Unit,
    onUrlDetected: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    var message by rememberSaveable {
        mutableStateOf("Apunta al QR de la carta del restaurante.")
    }
    var scanning by rememberSaveable { mutableStateOf(true) }
    var tamanoVista by remember { mutableStateOf(IntSize.Zero) }

    val ladoRecuadro = 230.dp
    val sombra = Color.Black.copy(alpha = 0.45f)

    val ladoPx = with(density) { ladoRecuadro.toPx() }
    val margenLateral = if (tamanoVista.width > 0) {
        with(density) { ((tamanoVista.width - ladoPx) / 2f).coerceAtLeast(0f).toDp() }
    } else {
        0.dp
    }

    val marco = remember(tamanoVista, density) {
        val ancho = tamanoVista.width.toFloat()
        val alto = tamanoVista.height.toFloat()
        if (ancho <= 0f || alto <= 0f) {
            null
        } else {
            val lado = with(density) { ladoRecuadro.toPx() }
            val izquierda = ((ancho - lado) / 2f).coerceAtLeast(0f)
            val arriba = ((alto - lado) / 2f).coerceAtLeast(0f)
            MarcoCaptura(
                izquierda = izquierda / ancho,
                arriba = arriba / alto,
                derecha = (izquierda + lado) / ancho,
                abajo = (arriba + lado) / alto,
                aspectoVista = ancho / alto
            )
        }
    }

    Column(
        modifier = modifier.fillMaxSize()
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .onSizeChanged { tamanoVista = it }
        ) {
            BarcodeScannerPreview(
                enabled = scanning,
                modifier = Modifier.fillMaxSize(),
                marco = marco,
                soloQr = true,
                onBarcodeDetected = { contenido ->
                    if (scanning) {
                        val url = contenido.trim()
                        if (MenuFetcher.esUrlWeb(url)) {
                            scanning = false
                            onUrlDetected(url)
                        } else {
                            message = "Este QR no contiene una dirección web."
                        }
                    }
                },
                onError = { message = it }
            )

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
                        .height(ladoRecuadro)
                ) {
                    Box(
                        modifier = Modifier
                            .width(margenLateral)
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
                            text = "QR de la carta",
                            color = Color.White.copy(alpha = 0.8f),
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = 8.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .width(margenLateral)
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
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.95f))
                .padding(16.dp)
        ) {
            Text(message, style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(4.dp))
            Text(
                text = "El QR debe abrir una carta web o un PDF.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(12.dp))
            OutlinedButton(
                onClick = onBack,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Atrás")
            }
        }
    }
}

/**
 * Pantalla de resultado: carga, error o carta analizada.
 */
@Composable
fun MenuResultScreen(
    analysis: MenuAnalysis?,
    loading: Boolean,
    progress: String,
    error: String?,
    url: String,
    saveState: MenuSaveState,
    onSave: () -> Unit,
    onDismissSave: () -> Unit,
    onRetry: () -> Unit,
    onScanAnother: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    fun abrirNavegador() {
        if (url.isBlank()) return
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {
        Text(
            text = "Carta de restaurante",
            style = MaterialTheme.typography.headlineMedium
        )
        Spacer(Modifier.height(4.dp))
        if (analysis?.domain?.isNotBlank() == true) {
            Text(
                text = analysis.domain,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else if (url.isNotBlank()) {
            Text(
                text = url,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(Modifier.height(16.dp))

        when {
            loading -> MenuLoadingCard(progress)
            error != null -> MenuErrorCard(
                message = error,
                onRetry = onRetry,
                onOpenBrowser = ::abrirNavegador
            )
            analysis != null -> MenuAnalysisContent(analysis)
            else -> MenuErrorCard(
                message = "No hay ninguna carta analizada.",
                onRetry = onRetry,
                onOpenBrowser = ::abrirNavegador
            )
        }

        if (analysis != null && !loading) {
            Spacer(Modifier.height(12.dp))
            MenuSaveCard(
                state = saveState,
                onSave = onSave,
                onDismiss = onDismissSave
            )
        }

        Spacer(Modifier.height(20.dp))

        if (analysis != null && !loading) {
            Text(
                text = "Análisis orientativo: la carta no indica la composición exacta de cada plato. " +
                    "Confirma los alérgenos con el restaurante.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(12.dp))
        }

        if (url.isNotBlank()) {
            OutlinedButton(
                onClick = ::abrirNavegador,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Abrir carta original")
            }
            Spacer(Modifier.height(8.dp))
        }

        Button(
            onClick = onScanAnother,
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp),
            shape = RoundedCornerShape(12.dp)
        ) {
            Icon(Icons.Default.QrCodeScanner, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Escanear otra carta")
        }
        Spacer(Modifier.height(4.dp))
        TextButton(
            onClick = onBack,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Volver al inicio")
        }
    }
}

@Composable
private fun MenuSaveCard(
    state: MenuSaveState,
    onSave: () -> Unit,
    onDismiss: () -> Unit
) {
    when (state) {
        MenuSaveState.DISMISSED -> Unit

        MenuSaveState.SAVED -> {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = GreenSuccessLight)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        Icons.Default.Check,
                        contentDescription = null,
                        tint = GreenSuccess,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Carta guardada en el historial.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        MenuSaveState.ASK -> {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "¿Guardar esta carta en el historial?",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Podrás volver a consultarla desde Historial sin descargarla otra vez.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onSave,
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Guardar")
                        }
                        OutlinedButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Ahora no")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MenuLoadingCard(progress: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            CircularProgressIndicator()
            Spacer(Modifier.height(14.dp))
            Text(
                text = progress.ifBlank { "Analizando la carta…" },
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun MenuErrorCard(
    message: String,
    onRetry: () -> Unit,
    onOpenBrowser: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = RedErrorLight)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .background(RedError.copy(alpha = 0.12f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.Warning,
                        contentDescription = null,
                        tint = RedError,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f)
                )
            }
            Button(
                onClick = onRetry,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Reintentar")
            }
            OutlinedButton(
                onClick = onOpenBrowser,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Abrir en el navegador")
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MenuAnalysisContent(analysis: MenuAnalysis) {
    MenuSummaryCard(analysis)

    if (analysis.notes.isNotEmpty()) {
        Spacer(Modifier.height(10.dp))
        analysis.notes.forEach { nota ->
            Text(
                text = "• $nota",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 2.dp)
            )
        }
    }

    Spacer(Modifier.height(16.dp))

    if (analysis.dishes.isEmpty()) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant
            )
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    Icons.Default.SearchOff,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "No se han detectado platos en el texto de la carta.",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
        return
    }

    var seccionActual: String? = null
    analysis.dishes.forEach { plato ->
        if (plato.section != null && plato.section != seccionActual) {
            seccionActual = plato.section
            Spacer(Modifier.height(12.dp))
            Text(
                text = seccionActual.orEmpty().uppercase(),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(4.dp))
        }
        DishCard(plato)
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun MenuSummaryCard(analysis: MenuAnalysis) {
    val colorFondo = when {
        analysis.dangerCount > 0 -> RedErrorLight
        analysis.warningCount > 0 -> OrangeWarningLight
        else -> GreenSuccessLight
    }
    val colorTexto = when {
        analysis.dangerCount > 0 -> RedError
        analysis.warningCount > 0 -> OrangeWarning
        else -> GreenSuccess
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = colorFondo)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = when {
                    analysis.dangerCount > 0 -> {
                        if (analysis.dangerCount == 1) {
                            "1 plato con alérgenos o ingredientes incompatibles"
                        } else {
                            "${analysis.dangerCount} platos con alérgenos o ingredientes incompatibles"
                        }
                    }
                    analysis.warningCount > 0 -> {
                        if (analysis.warningCount == 1) {
                            "1 plato que conviene revisar"
                        } else {
                            "${analysis.warningCount} platos que conviene revisar"
                        }
                    }
                    else ->
                        "No se han detectado avisos en la carta"
                },
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = colorTexto
            )
            Text(
                text = if (analysis.dishes.size == 1) {
                    "1 plato analizado · ${analysis.source.label}"
                } else {
                    "${analysis.dishes.size} platos analizados · ${analysis.source.label}"
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (analysis.dangerCount > 0 && analysis.warningCount > 0) {
                Text(
                    text = if (analysis.warningCount == 1) {
                        "1 plato adicional con avisos menores."
                    } else {
                        "${analysis.warningCount} platos adicionales con avisos menores."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun DishCard(dish: MenuDish) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val color = when (dish.level) {
                    MenuAlertLevel.DANGER -> RedError
                    MenuAlertLevel.WARNING -> OrangeWarning
                    null -> GreenSuccess
                }
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(color)
                )
                Text(
                    text = dish.name,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.weight(1f)
                )
            }

            if (dish.alerts.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    dish.alerts.forEach { alerta -> AlertChip(alerta) }
                }
                Spacer(Modifier.height(6.dp))
                dish.alerts.take(3).forEach { alerta ->
                    Text(
                        text = "• ${alerta.detail}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 1.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun AlertChip(alert: MenuAlert) {
    val fondo: Color
    val texto: Color
    when (alert.level) {
        MenuAlertLevel.DANGER -> {
            fondo = RedErrorLight
            texto = RedError
        }
        MenuAlertLevel.WARNING -> {
            fondo = OrangeWarningLight
            texto = Color(0xFFB26A00)
        }
    }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(fondo)
            .padding(horizontal = 9.dp, vertical = 4.dp)
    ) {
        Text(
            text = alert.title,
            style = MaterialTheme.typography.labelSmall,
            color = texto,
            fontWeight = FontWeight.Medium
        )
    }
}
