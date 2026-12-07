package com.nutricontrol.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Report
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nutricontrol.app.engine.MorseSignal
import com.nutricontrol.app.ui.GreenSuccess
import com.nutricontrol.app.ui.OrangeWarning
import com.nutricontrol.app.ui.RedError

/**
 * Semáforo sonoro/visual del resultado:
 * rojo = O, tres pitidos largos (contraindicación), amarillo = S, tres pitidos
 * cortos (advertencia), verde = E, un pitido corto (sin contraindicaciones).
 *
 * El patrón no se escribe: el aviso se emite como pitidos al abrir el resultado.
 * El cuerpo sí dice el motivo concreto: sin él, "Contraindicación detectada" no
 * explica qué es lo que no conviene comer.
 */
@Composable
fun MorseResultBanner(
    signal: MorseSignal,
    modifier: Modifier = Modifier,
    reasons: List<String> = emptyList()
) {
    val color = when (signal) {
        MorseSignal.O -> RedError
        MorseSignal.S -> OrangeWarning
        MorseSignal.SIN_DATOS -> MaterialTheme.colorScheme.outline
        else -> GreenSuccess
    }
    val icon = when (signal) {
        MorseSignal.O -> Icons.Default.Report
        MorseSignal.S -> Icons.Default.Warning
        MorseSignal.SIN_DATOS -> Icons.Default.Info
        else -> Icons.Default.CheckCircle
    }
    val title = when (signal) {
        MorseSignal.O -> "Contraindicación detectada"
        MorseSignal.S -> "Precaución: conviene revisar"
        MorseSignal.SIN_DATOS -> "Sin datos suficientes"
        else -> "Sin contraindicaciones"
    }
    val message = reasons.joinToString(". ").ifEmpty {
        when (signal) {
            MorseSignal.O -> "El resultado presenta avisos incompatibles con las enfermedades de tu perfil."
            MorseSignal.S -> "El resultado presenta avisos que conviene revisar según tu perfil."
            MorseSignal.SIN_DATOS -> "No se han podido leer los datos necesarios del producto."
            else -> "No se han detectado contraindicaciones para las enfermedades de tu perfil."
        }
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = color.copy(alpha = 0.12f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(color),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(22.dp)
            )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = color,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
