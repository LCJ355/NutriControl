package com.nutricontrol.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nutricontrol.app.ui.colorAviso
import com.nutricontrol.app.ui.colorError
import com.nutricontrol.app.ui.colorExito
import com.nutricontrol.app.ui.fondoAviso
import com.nutricontrol.app.ui.fondoError
import com.nutricontrol.app.ui.fondoExito

@Composable
fun AnalysisSectionCard(
    title: String,
    label: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit = {}
) {
    val (bgColor, iconBg) = when {
        label.contains("FAVORABLE") || label.contains("SIN ALERTAS") ->
            fondoExito() to colorExito()
        label.contains("PRECAUCION") || label.contains("PRECAUCIÓN") ||
            label.contains("REVISAR") || label.contains("MEJORABLE") ->
            fondoAviso() to colorAviso()
        label.contains("ALTO") ->
            fondoError() to colorError()
        else ->
            MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.primary
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = bgColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .background(iconBg.copy(alpha = 0.15f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconBg,
                        modifier = Modifier.size(22.dp)
                    )
                }
                // El titulo ocupa todo el ancho disponible y la etiqueta va
                // debajo: asi ningun titulo se parte en trozos de palabra.
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        title,
                        style = MaterialTheme.typography.titleMedium
                    )
                    if (label.isNotBlank()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            label,
                            style = MaterialTheme.typography.bodyMedium,
                            color = iconBg,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            content()
        }
    }
}
