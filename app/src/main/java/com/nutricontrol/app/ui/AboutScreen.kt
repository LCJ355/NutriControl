package com.nutricontrol.app.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Feedback
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nutricontrol.app.BuildConfig
import com.nutricontrol.app.update.UpdateChecker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class AboutPage(val titulo: String) {
    MENU("Información y ayuda"),
    UPDATE("Buscar actualización"),
    PRIVACY("Privacidad"),
    VERIFY("Verificar instalación"),
    HISTORY("Novedades"),
    SUGGESTIONS("Sugerencias"),
    CREDITS("Créditos")
}

private sealed class UpdateState {
    data object Checking : UpdateState()
    data class Done(val status: UpdateChecker.Status) : UpdateState()
}

/**
 * Pantalla de informacion y ayuda, inspirada en el menu "i" de Segu-Luky.
 *
 * Reune actualizaciones, guia, privacidad, verificacion de firma, novedades,
 * sugerencias, compartir y creditos. Todo adaptado a los datos y permisos de
 * NutriControl.
 */
@Composable
fun AboutScreen(
    onBack: () -> Unit,
    onOpenInstructions: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var page by rememberSaveable { mutableStateOf(AboutPage.MENU) }
    var updateState by remember { mutableStateOf<UpdateState?>(null) }

    fun comprobarActualizacion() {
        if (updateState is UpdateState.Checking) return
        updateState = UpdateState.Checking
        scope.launch {
            val status = withContext(Dispatchers.IO) {
                UpdateChecker.check(BuildConfig.VERSION_NAME)
            }
            updateState = UpdateState.Done(status)
        }
    }

    LaunchedEffect(page) {
        if (page == AboutPage.UPDATE && updateState == null) {
            comprobarActualizacion()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = {
                    if (page == AboutPage.MENU) onBack() else page = AboutPage.MENU
                }
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = if (page == AboutPage.MENU) {
                        "Volver al inicio"
                    } else {
                        "Volver al menú"
                    }
                )
            }
            Spacer(Modifier.size(4.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = page.titulo,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "NutriControl V-" + BuildConfig.VERSION_NAME,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        when (page) {
            AboutPage.MENU -> AboutMenu(
                onOpenUpdate = { page = AboutPage.UPDATE },
                onOpenInstructions = onOpenInstructions,
                onOpenPrivacy = { page = AboutPage.PRIVACY },
                onOpenVerify = { page = AboutPage.VERIFY },
                onOpenHistory = { page = AboutPage.HISTORY },
                onOpenSuggestions = { page = AboutPage.SUGGESTIONS },
                onShare = { compartirNutriControl(context) },
                onOpenCredits = { page = AboutPage.CREDITS }
            )

            AboutPage.UPDATE -> AboutUpdatePage(
                state = updateState,
                onRetry = ::comprobarActualizacion,
                onOpenLink = { abrirEnlaceExterno(context, it) }
            )

            AboutPage.PRIVACY -> AboutPrivacyPage()

            AboutPage.VERIFY -> AboutVerifyPage(context)

            AboutPage.HISTORY -> AboutHistoryPage(
                onOpenReleases = { abrirEnlaceExterno(context, UpdateChecker.RELEASES_PAGE) }
            )

            AboutPage.SUGGESTIONS -> AboutSuggestionsPage(
                onOpenIssues = { abrirEnlaceExterno(context, UpdateChecker.ISSUES_PAGE) },
                onCopy = { copiarTexto(context, datosDiagnosticos(context), "Datos copiados") }
            )

            AboutPage.CREDITS -> AboutCreditsPage()
        }

        Spacer(Modifier.height(24.dp))

        Text(
            text = "Los datos clínicos y los escaneos se guardan solo en este dispositivo.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(8.dp))
        TextButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) {
            Text("Volver al inicio")
        }
    }
}

@Composable
private fun AboutMenu(
    onOpenUpdate: () -> Unit,
    onOpenInstructions: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenVerify: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenSuggestions: () -> Unit,
    onShare: () -> Unit,
    onOpenCredits: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)
        )
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(26.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Todo en un solo sitio",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Actualizaciones, privacidad, firma del APK y ayuda.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    Spacer(Modifier.height(14.dp))
    Text(
        text = "AYUDA",
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.SemiBold
    )
    Spacer(Modifier.height(6.dp))

    AboutRow(Icons.AutoMirrored.Filled.MenuBook, "Cómo usar", "Guía de escaneo, perfiles y copias", onOpenInstructions)

    Spacer(Modifier.height(14.dp))
    Text(
        text = "APLICACIÓN",
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.SemiBold
    )
    Spacer(Modifier.height(6.dp))

    AboutRow(Icons.Default.SystemUpdate, "Buscar actualización", "Comprobar si hay una versión nueva", onOpenUpdate)
    AboutRow(Icons.Default.Shield, "Privacidad", "Qué se guarda y qué se envía", onOpenPrivacy)
    AboutRow(Icons.Default.VerifiedUser, "Verificar instalación", "Huella de firma del APK", onOpenVerify)

    Spacer(Modifier.height(14.dp))
    Text(
        text = "PROYECTO",
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.SemiBold
    )
    Spacer(Modifier.height(6.dp))

    AboutRow(Icons.Default.History, "Novedades", "Cambios de las últimas versiones", onOpenHistory)
    AboutRow(Icons.Default.Feedback, "Sugerencias", "Fallos o mejoras en GitHub", onOpenSuggestions)
    AboutRow(Icons.Default.Share, "Compartir", "Enviar el enlace de descarga", onShare)
    AboutRow(Icons.Default.Info, "Créditos", "Autor, datos y librerías", onOpenCredits)
}

@Composable
private fun AboutUpdatePage(
    state: UpdateState?,
    onRetry: () -> Unit,
    onOpenLink: (String) -> Unit
) {
    val version = BuildConfig.VERSION_NAME
    val done = state as? UpdateState.Done
    val available = done?.status as? UpdateChecker.Status.Available

    AboutText(
        when {
            state is UpdateState.Checking ->
                "Comprobando la última versión publicada en GitHub…"
            available != null ->
                "Hay una versión nueva: ${available.tag}.\nTu versión instalada es la $version."
            done?.status == UpdateChecker.Status.UpToDate ->
                "Estás al día. La $version es la última versión publicada."
            done?.status == UpdateChecker.Status.NoReleases ->
                "Todavía no hay ninguna versión publicada en GitHub.\nTu versión instalada es la $version."
            done?.status is UpdateChecker.Status.Failed ->
                "No se pudo comprobar ahora mismo (${done.status.detail}).\nRevisa la conexión e inténtalo otra vez."
            else -> "Pulsa el botón para comprobar si hay una versión nueva."
        }
    )

    Spacer(Modifier.height(14.dp))

    if (state is UpdateState.Checking) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
            Spacer(Modifier.size(10.dp))
            Text("Consultando GitHub…", style = MaterialTheme.typography.bodySmall)
        }
    } else {
        if (available != null) {
            Button(
                onClick = { onOpenLink(available.url) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Abrir descarga")
            }
            Spacer(Modifier.height(8.dp))
        }
        OutlinedButton(
            onClick = { onOpenLink(UpdateChecker.RELEASES_PAGE) },
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text("Abrir GitHub")
        }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(
            onClick = onRetry,
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text("Comprobar otra vez")
        }
    }
}

@Composable
private fun AboutPrivacyPage() {
    AboutSection("Qué se guarda en el teléfono") {
        AboutBullet("Tu perfil: peso, altura, actividad y condiciones que configures.")
        AboutBullet("El historial de escaneos que decidas guardar.")
        AboutBullet("El historial clínico solo si importas perfil_personal.json.")
        AboutBullet("Los ajustes del semáforo y las cartas que guardes.")
    }
    AboutSection("Qué se envía") {
        AboutText(
            "Los códigos de barras se consultan en Open Food Facts y las cartas QR se " +
                "descargan de la dirección HTTPS del restaurante. No se envían tu perfil " +
                "ni tu historial clínico."
        )
        AboutText(
            "No hay cuentas, anuncios, analítica ni servidor propio de NutriControl."
        )
    }
    AboutSection("Copia de seguridad") {
        AboutText(
            "La copia se genera en el archivo que elijas y puede incluir datos clínicos. " +
                "Guárdala en un lugar seguro y no la compartas sin revisar su contenido."
        )
        AboutText(
            "La app tiene allowBackup=false: Android no envía la base de datos a la nube."
        )
    }
    AboutSection("Permisos") {
        AboutBullet("Cámara: leer etiquetas y códigos QR.")
        AboutBullet("Internet: Open Food Facts, cartas y búsqueda de actualizaciones.")
        AboutBullet("No se pide ubicación, contactos ni micrófono.")
    }
}

@Composable
private fun AboutVerifyPage(context: Context) {
    val datos = remember { datosInstalacion(context) }
    val firma = remember { firmaSha256(context) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Datos de la instalación", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            InfoRow("Versión", datos.version)
            InfoRow("Código", datos.versionCode)
            InfoRow("Paquete", datos.paquete)
            InfoRow("Tipo", datos.tipoBuild)
            InfoRow("Android", datos.android)
            InfoRow("Dispositivo", datos.dispositivo)
            InfoRow("ABI", datos.abi)
            InfoRow("Instalada", datos.instalada)
            InfoRow("Actualizada", datos.actualizada)
        }
    }

    Spacer(Modifier.height(14.dp))

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                "Huella de firma (SHA-256)",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                firma ?: "No disponible",
                style = MaterialTheme.typography.bodySmall,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedButton(
                onClick = {
                    if (firma != null) copiarTexto(context, firma, "Huella copiada")
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp),
                shape = RoundedCornerShape(12.dp),
                enabled = firma != null
            ) {
                Text("Copiar huella")
            }
        }
    }

    Spacer(Modifier.height(10.dp))
    AboutText(
        "Esta huella debe coincidir con la publicada en la release de GitHub. " +
            "Si no coincide, el APK no es el build oficial: desinstálalo y descarga " +
            "la versión publicada."
    )
}

@Composable
private fun AboutHistoryPage(onOpenReleases: () -> Unit) {
    AboutSection("1.2.0") {
        AboutBullet("Release firmada para Android 10 o superior.")
        AboutBullet("Inicio solo con acciones; los análisis se guardan desde el resultado.")
        AboutBullet("Guardar o eliminar cada análisis tras el escaneo.")
        AboutBullet("Historial con borrado individual de productos y cartas.")
        AboutBullet("Tema oscuro, acentos naranja y pantalla de información.")
    }
    AboutSection("1.1.0") {
        AboutBullet("Lector de cartas QR con análisis por perfil e historial opcional.")
        AboutBullet("Copia de seguridad completa y restauración transaccional.")
        AboutBullet("Open Food Facts v3 y mejoras de red.")
    }
    AboutSection("1.0.1") {
        AboutBullet("Copia de seguridad local, migración Room 7→8 y correcciones de navegación.")
    }
    Spacer(Modifier.height(8.dp))
    OutlinedButton(
        onClick = onOpenReleases,
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp),
        shape = RoundedCornerShape(12.dp)
    ) {
        Text("Ver todas las versiones en GitHub")
    }
}

@Composable
private fun AboutSuggestionsPage(onOpenIssues: () -> Unit, onCopy: () -> Unit) {
    AboutText(
        "Para fallos o mejoras, abre una incidencia en GitHub. Si prefieres, copia " +
            "los datos de la app y pégalos donde te los pidan."
    )
    AboutText(
        "Los datos copiados incluyen versión, modelo, Android y huella de firma. " +
            "No incluyen tu perfil, tu historial clínico ni tus escaneos."
    )
    Spacer(Modifier.height(12.dp))
    Button(
        onClick = onOpenIssues,
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp),
        shape = RoundedCornerShape(12.dp)
    ) {
        Text("Abrir incidencias en GitHub")
    }
    Spacer(Modifier.height(8.dp))
    OutlinedButton(
        onClick = onCopy,
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp),
        shape = RoundedCornerShape(12.dp)
    ) {
        Text("Copiar datos de la app")
    }
}

@Composable
private fun AboutCreditsPage() {
    AboutSection("Autor") {
        AboutText("Idea y desarrollo: Luciano CJ.")
    }
    AboutSection("Datos") {
        AboutBullet("Open Food Facts (ODbL) para productos y Nutri-Score.")
        AboutBullet("ML Kit de Google para OCR y códigos de barras.")
        AboutBullet("Catálogo clínico y de aditivos de Estudio Clínico.")
    }
    AboutSection("Tecnología") {
        AboutBullet("Kotlin, Jetpack Compose y Material 3.")
        AboutBullet("Room, OkHttp, Gson y Jsoup.")
        AboutBullet("Tipografía del título: Great Vibes (SIL Open Font License).")
    }
}

@Composable
private fun AboutRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun AboutSection(title: String, content: @Composable () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 10.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
            content()
        }
    }
}

@Composable
private fun AboutText(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun AboutBullet(text: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("•", color = MaterialTheme.colorScheme.primary)
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium
        )
    }
}

private data class DatosInstalacion(
    val version: String,
    val versionCode: String,
    val paquete: String,
    val tipoBuild: String,
    val android: String,
    val dispositivo: String,
    val abi: String,
    val instalada: String,
    val actualizada: String
)

private fun datosInstalacion(context: Context): DatosInstalacion {
    val info = runCatching {
        context.packageManager.getPackageInfo(context.packageName, 0)
    }.getOrNull()
    val formato = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
    return DatosInstalacion(
        version = info?.versionName ?: BuildConfig.VERSION_NAME,
        versionCode = info?.let {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) it.longVersionCode.toString()
            else @Suppress("DEPRECATION") it.versionCode.toString()
        } ?: "?",
        paquete = context.packageName,
        tipoBuild = if (BuildConfig.DEBUG) "debug" else "release",
        android = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
        dispositivo = "${Build.MANUFACTURER} ${Build.MODEL}".trim(),
        abi = Build.SUPPORTED_ABIS.firstOrNull() ?: "?",
        instalada = info?.firstInstallTime?.let { formato.format(Date(it)) } ?: "?",
        actualizada = info?.lastUpdateTime?.let { formato.format(Date(it)) } ?: "?"
    )
}

private fun firmaSha256(context: Context): String? = runCatching {
    val info = context.packageManager.getPackageInfo(
        context.packageName,
        PackageManager.GET_SIGNING_CERTIFICATES
    )
    val firmante = info.signingInfo?.apkContentsSigners?.firstOrNull()
        ?: return@runCatching null
    MessageDigest.getInstance("SHA-256")
        .digest(firmante.toByteArray())
        .joinToString(":") { "%02X".format(it) }
}.getOrNull()

private fun datosDiagnosticos(context: Context): String {
    val datos = datosInstalacion(context)
    return buildString {
        appendLine("NutriControl ${datos.version} (${datos.versionCode})")
        appendLine("Paquete: ${datos.paquete}")
        appendLine("Build: ${datos.tipoBuild}")
        appendLine("Android: ${datos.android}")
        appendLine("Dispositivo: ${datos.dispositivo}")
        appendLine("ABI: ${datos.abi}")
        firmaSha256(context)?.let { appendLine("Firma: $it") }
    }
}

private fun copiarTexto(context: Context, texto: String, mensaje: String) {
    val portapapeles = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    if (portapapeles == null) {
        Toast.makeText(context, "No se pudo copiar", Toast.LENGTH_SHORT).show()
        return
    }
    portapapeles.setPrimaryClip(ClipData.newPlainText("NutriControl", texto))
    Toast.makeText(context, mensaje, Toast.LENGTH_SHORT).show()
}

private fun abrirEnlaceExterno(context: Context, url: String) {
    val abierto = runCatching {
        context.startActivity(
            Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
        true
    }.getOrDefault(false)
    if (!abierto) {
        Toast.makeText(context, "No hay ninguna app para abrir el enlace", Toast.LENGTH_SHORT).show()
    }
}

private fun compartirNutriControl(context: Context) {
    val texto = "NutriControl: analizador de etiquetas y cartas de restaurante. " +
        "Última versión: ${UpdateChecker.RELEASES_PAGE}"
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "NutriControl")
        putExtra(Intent.EXTRA_TEXT, texto)
    }
    val abierto = runCatching {
        context.startActivity(
            Intent.createChooser(intent, "Compartir NutriControl")
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
        true
    }.getOrDefault(false)
    if (!abierto) {
        Toast.makeText(context, "No hay ninguna app para compartir", Toast.LENGTH_SHORT).show()
    }
}
