package com.nutricontrol.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nutricontrol.app.engine.Recommendation
import com.nutricontrol.app.engine.RecommendationLevel
import com.nutricontrol.app.ui.GreenSuccess
import com.nutricontrol.app.ui.GreenSuccessLight
import com.nutricontrol.app.ui.OrangeWarning
import com.nutricontrol.app.ui.OrangeWarningLight
import com.nutricontrol.app.ui.RedError
import com.nutricontrol.app.ui.RedErrorLight

@Composable
fun RecommendationCard(
    recommendation: Recommendation,
    modifier: Modifier = Modifier
) {
    val (color, container, icon) = when (recommendation.level) {
        RecommendationLevel.RECOMENDADO ->
            Triple(GreenSuccess, GreenSuccessLight, Icons.Default.CheckCircle)
        RecommendationLevel.RESTRINGIR ->
            Triple(OrangeWarning, OrangeWarningLight, Icons.Default.Warning)
        RecommendationLevel.NO_RECOMENDADO ->
            Triple(RedError, RedErrorLight, Icons.Default.Cancel)
        RecommendationLevel.SIN_DATOS ->
            Triple(
                MaterialTheme.colorScheme.onSurfaceVariant,
                MaterialTheme.colorScheme.surfaceVariant,
                Icons.Default.Info
            )
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = container)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(36.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = recommendation.level.label,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = color
                )
                Spacer(Modifier.height(4.dp))
                recommendation.reasons.forEach { reason ->
                    Text(
                        text = "• $reason",
                        style = MaterialTheme.typography.bodySmall,
                        color = color
                    )
                    Spacer(Modifier.height(2.dp))
                }
            }
        }
    }
}