package com.nutricontrol.app.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Control para que cada usuario decida si importa su historial clínico.
 *
 * La aplicación no trae analíticas de nadie: el catálogo general funciona sin
 * historial. Este bloque es el único sitio donde entra un dato personal, y
 * siempre a petición del usuario y desde su propio archivo del Estudio Clínico.
 *
 * @param historialImportado verdadero si ya hay un historial activo
 * @param nombreArchivo nombre del archivo importado, para poder identificarlo
 * @param importadoEl marca de tiempo de la importación
 * @param onImportar recibe el archivo elegido con el selector de documentos
 * @param onOlvidar borra el historial importado y vuelve al catálogo general
 */
@Composable
fun HistorialClinicoCard(
    historialImportado: Boolean,
    nombreArchivo: String,
    importadoEl: Long,
    resumen: String,
    onImportar: (Uri) -> Unit,
    onOlvidar: () -> Unit,
    modifier: Modifier = Modifier
) {
    var confirmarOlvido by rememberSaveable { mutableStateOf(false) }

    // Se aceptan varios tipos MIME porque según el gestor de archivos del móvil
    // un .json llega como application/json, text/plain o incluso octet-stream.
    val selector = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) onImportar(uri) }

    fun abrirSelector() {
        selector.launch(
            arrayOf(
                "application/json",
                "text/plain",
                "application/octet-stream",
                "*/*"
            )
        )
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(
                text = "Historial clinico",
                style = MaterialTheme.typography.titleMedium
            )
            Spacer(Modifier.height(4.dp))

            if (historialImportado) {
                Text(
                    text = "Personalizado con tu historial",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = GreenSuccess
                )
                if (nombreArchivo.isNotBlank()) {
                    Text(
                        text = "Archivo: $nombreArchivo" + if (importadoEl > 0L) {
                            " · importado el ${formatearFecha(importadoEl)}"
                        } else "",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (resumen.isNotBlank()) {
                    Text(
                        text = resumen,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { abrirSelector() },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Cambiar archivo")
                    }
                    OutlinedButton(
                        onClick = { confirmarOlvido = true },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Olvidar")
                    }
                }
            } else {
                Text(
                    text = "Sin historial importado",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = OrangeWarning
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "La aplicacion no incluye las analiticas de nadie. El catalogo de " +
                        "alimentos y aditivos funciona sin historial, pero no esta ajustado a ti " +
                        "ni puede decirte que condiciones o restricciones te corresponden.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Para personalizarlo, importa el archivo perfil_personal.json que " +
                        "genera tu propio Estudio Clinico.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = { abrirSelector() },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Importar mi historial clinico")
                }
            }
        }
    }

    if (confirmarOlvido) {
        AlertDialog(
            onDismissRequest = { confirmarOlvido = false },
            title = { Text("Olvidar historial clinico") },
            text = {
                Text(
                    "Se borrara el historial importado y la aplicacion volvera al catalogo " +
                        "general sin personalizar. Tu perfil personal y tus restricciones no se " +
                        "tocan, y puedes volver a importarlo cuando quieras."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onOlvidar()
                    confirmarOlvido = false
                }) { Text("Olvidar") }
            },
            dismissButton = {
                TextButton(onClick = { confirmarOlvido = false }) { Text("Cancelar") }
            }
        )
    }
}

private fun formatearFecha(millis: Long): String =
    SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date(millis))
