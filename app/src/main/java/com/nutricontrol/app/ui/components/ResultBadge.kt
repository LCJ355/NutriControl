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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.nutricontrol.app.ui.GreenSuccess
import com.nutricontrol.app.ui.GreenSuccessDark
import com.nutricontrol.app.ui.OrangeWarning
import com.nutricontrol.app.ui.OrangeWarningDark
import com.nutricontrol.app.ui.RedError
import com.nutricontrol.app.ui.RedErrorDark

@Composable
fun ResultBadge(
    label: String,
    modifier: Modifier = Modifier
) {
    val (bgColor, textColor) = when {
        label.contains("FAVORABLE") || label.contains("SIN ALERTAS") ->
            Color(0xFFE8F5E9) to Color(0xFF2E7D3F)
        label.contains("PRECAUCION") || label.contains("PRECAUCIÓN") ||
            label.contains("REVISAR") ->
            Color(0xFFFFF3E0) to Color(0xFFE65100)
        label.contains("ALTO") ->
            Color(0xFFFFEBEE) to Color(0xFFC62828)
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
