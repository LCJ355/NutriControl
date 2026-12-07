package com.nutricontrol.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/**
 * Instrucciones de uso, accesibles pulsando el numero de version en la pantalla
 * de Inicio.
 *
 * Estan dentro de la aplicacion a proposito: quien recibe el APK no tiene el
 * LEEME.md a mano, y estas son las cuatro cosas que hay que saber para empezar
 * (que la app no trae analiticas de nadie, como importar las propias, como se lee
 * el semaforo y que no es una herramienta diagnostica).
 */
@Composable
fun InstruccionesScreen(
    version: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.primary,
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
                        )
                    )
                )
                .padding(horizontal = 24.dp, vertical = 24.dp)
        ) {
            Column {
                Text(
                    text = "Instrucciones",
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color.White
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "NutriControl $version",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.85f)
                )
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Seccion("1. Que hace la aplicacion") {
                    Parrafo(
                        "Analiza la etiqueta de un producto alimenticio: le haces una foto " +
                            "y la aplicacion lee su composicion, o escaneas el codigo de barras " +
                            "y busca el producto en Open Food Facts."
                    )
                    Parrafo(
                        "Con esos datos valora el producto en dos ejes: el efecto sobre la " +
                            "glucosa (hidratos, azucares y fibra) y el aporte de purinas " +
                            "(relacionado con el acido urico)."
                    )
                }
            }

            item {
                Seccion("2. La aplicacion no trae tus analiticas") {
                    Parrafo(
                        "El catalogo de alimentos y aditivos que viene instalado es general: " +
                            "no contiene los datos clinicos de nadie. Funciona sin configurar " +
                            "nada, pero sus valoraciones no estan ajustadas a ti."
                    )
                    Parrafo(
                        "Para personalizarlo, importa tu historial clinico (apartado 3). " +
                            "Mientras no lo hagas, la aplicacion te lo recuerda en el semaforo " +
                            "y en las restricciones."
                    )
                }
            }

            item {
                Seccion("3. Importar tu historial clinico") {
                    Paso("En el proyecto Estudio Clinico, ejecuta python semaforo/exportar.py.")
                    Paso("Copia el archivo export/nutricontrol/perfil_personal.json al movil.")
                    Paso(
                        "En la aplicacion: Perfil, Historial clinico, Importar mi historial " +
                            "clinico. Elige ese archivo."
                    )
                    Paso(
                        "Apareceran las condiciones detectadas en tus analisis. Marca las que " +
                            "quieras anadir y pulsa el boton: nada se anade sin que lo confirmes."
                    )
                    Parrafo(
                        "El boton Olvidar borra el historial importado y vuelve al catalogo " +
                            "general, sin tocar tu perfil ni tus restricciones."
                    )
                }
            }

            item {
                Seccion("4. Como se lee el semaforo") {
                    Nivel(
                        Color(0xFF4CAF50),
                        "Verde - Recomendado",
                        "No agrava ningun factor de riesgo de tu perfil."
                    )
                    Nivel(
                        Color(0xFFFF9800),
                        "Amarillo - Restringir",
                        "Es util, pero conviene limitar la frecuencia, la cantidad o la forma " +
                            "de preparacion."
                    )
                    Nivel(
                        Color(0xFFE53935),
                        "Rojo - Evitar",
                        "Agrava de forma directa un factor ya alterado en tus analisis."
                    )
                    Parrafo(
                        "Cada ficha indica el motivo y la cantidad recomendada. Puedes quitar " +
                            "entradas de tu lista o anadir las tuyas propias, siempre que " +
                            "expliques el motivo."
                    )
                }
            }

            item {
                Seccion("5. Aviso importante") {
                    Parrafo(
                        "Esta aplicacion es una herramienta informativa. No diagnostica, no " +
                            "sustituye el criterio de un profesional sanitario y no afirma que " +
                            "un producto sea seguro para ti."
                    )
                    Parrafo(
                        "Las valoraciones son orientativas y se basan en criterios publicados " +
                            "(ADA, ESC/EAS, EULAR, EFSA, IARC). Ante cualquier duda sobre tu " +
                            "alimentacion o tu medicacion, consulta con tu medico."
                    )
                }
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                ) {
                    Column(Modifier.padding(14.dp)) {
                        Text(
                            text = "Privacidad",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Tus analisis y tus escaneos se guardan solo en este " +
                                "telefono. La unica conexion a internet es la consulta del " +
                                "codigo de barras a Open Food Facts, y los productos ya " +
                                "consultados quedan guardados para no volver a pedirlos.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item {
                Spacer(Modifier.height(4.dp))
                Button(
                    onClick = onBack,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Volver al inicio")
                }
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun Seccion(titulo: String, contenido: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(
                text = titulo,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
            Spacer(Modifier.height(8.dp))
            contenido()
        }
    }
}

@Composable
private fun Parrafo(texto: String) {
    Text(
        text = texto,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(bottom = 8.dp)
    )
}

@Composable
private fun Paso(texto: String) {
    Row(modifier = Modifier.padding(bottom = 6.dp)) {
        Text(
            text = "•",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(end = 8.dp)
        )
        Text(
            text = texto,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun Nivel(color: Color, titulo: String, descripcion: String) {
    Row(modifier = Modifier.padding(bottom = 10.dp)) {
        Box(
            modifier = Modifier
                .padding(top = 4.dp, end = 10.dp)
                .size(12.dp)
                .background(color, CircleShape)
        )
        Column {
            Text(
                text = titulo,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
            )
            Text(
                text = descripcion,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
