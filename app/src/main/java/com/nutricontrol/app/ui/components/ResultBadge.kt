package com.nutricontrol.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.nutricontrol.app.ui.colorAviso
import com.nutricontrol.app.ui.colorError
import com.nutricontrol.app.ui.colorExito
import com.nutricontrol.app.ui.fondoAviso
import com.nutricontrol.app.ui.fondoError
import com.nutricontrol.app.ui.fondoExito

@Composable
fun ResultBadge(
    label: String,
    modifier: Modifier = Modifier
) {
    val (bgColor, textColor) = when {
        label.contains("FAVORABLE") || label.contains("SIN ALERTAS") ->
            fondoExito() to colorExito()
        label.contains("PRECAUCION") || label.contains("PRECAUCIÓN") ||
            label.contains("REVISAR") ->
            fondoAviso() to colorAviso()
        label.contains("ALTO") ->
            fondoError() to colorError()
        else ->
            MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
    }

    Text(
        text = label,
        style = MaterialTheme.typography.labelLarge,
        color = textColor,
        maxLines = 1,
        softWrap = false,
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(bgColor)
            .padding(horizontal = 12.dp, vertical = 6.dp)
    )
}
