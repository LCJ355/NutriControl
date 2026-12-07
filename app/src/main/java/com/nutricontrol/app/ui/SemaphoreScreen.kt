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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.nutricontrol.app.data.ResolvedSemaphore
import com.nutricontrol.app.data.SemaphoreEntry
import com.nutricontrol.app.data.SemaphoreLevel
import com.nutricontrol.app.data.SemaphoreOverrideEntity

/**
 * Pantalla de consulta de la relación de alimentos, aditivos, colorantes y
 * edulcorantes valorada en tres niveles.
 *
 * El semáforo llega resuelto desde el proyecto Estudio Clínico
 * (`assets/food_semaphore.json`) más los ajustes locales del usuario. La
 * aplicación no reclasifica nada por su cuenta: muestra el nivel, el motivo y la
 * cantidad recomendada, y permite retirar entradas o añadir las propias.
 *
 * Si el usuario no ha importado su historial clínico, el catálogo se muestra sin
 * personalizar y la pantalla lo advierte: los niveles no se presentan como si
 * fueran suyos.
 */
@Composable
fun SemaphoreScreen(
    resuelto: ResolvedSemaphore,
    cargando: Boolean,
    personalizado: Boolean,
    mensaje: String?,
    onOcultar: (String, String) -> Unit,
    onRestaurar: (String) -> Unit,
    onAnadir: (String, String, SemaphoreLevel, String, String, String) -> Boolean,
    onEliminarPropia: (String) -> Unit,
    onRestablecer: () -> Unit,
    onLimpiarMensaje: () -> Unit,
    onImportarHistorial: (android.net.Uri) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var level by rememberSaveable { mutableStateOf(SemaphoreLevel.SAFE) }
    var query by rememberSaveable { mutableStateOf("") }
    var mostrarAjustes by rememberSaveable { mutableStateOf(false) }
    var mostrarDialogoAnadir by rememberSaveable { mutableStateOf(false) }
    var confirmarRestablecer by rememberSaveable { mutableStateOf(false) }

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
                    text = "Semáforo de alimentos",
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color.White
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = if (personalizado) {
                        "Alimentos, aditivos, colorantes y edulcorantes ajustados a tu historial"
                    } else {
                        "Alimentos, aditivos, colorantes y edulcorantes: catalogo general"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.85f)
                )
            }
        }

        if (cargando) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            return@Column
        }

        val base = resuelto.base
        if (base.isEmpty) {
            Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Text(
                    text = "No se ha podido cargar la relación de semáforo. " +
                        "Comprueba que el archivo food_semaphore.json está en los assets de la aplicación.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            return@Column
        }

        val texto = query.trim().lowercase()
        val alimentos = resuelto.alimentos(level).filter { it.coincide(texto) }
        val aditivos = resuelto.aditivos(level).filter { it.coincide(texto) }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                MensajeImportacion(mensaje = mensaje, onDescartar = onLimpiarMensaje)
            }

            if (personalizado) {
                item { ProfileCard(resuelto) }
            } else {
                item {
                    HistorialClinicoCard(
                        historialImportado = false,
                        nombreArchivo = "",
                        importadoEl = 0L,
                        resumen = "",
                        onImportar = onImportarHistorial,
                        onOlvidar = {}
                    )
                }
            }

            item {
                CounterRow(
                    safe = resuelto.cuenta(SemaphoreLevel.SAFE),
                    moderate = resuelto.cuenta(SemaphoreLevel.MODERATE),
                    avoid = resuelto.cuenta(SemaphoreLevel.AVOID)
                )
            }

            item {
                LevelSelector(selected = level, resuelto = resuelto, onSelect = { level = it })
            }

            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text("Buscar alimento, aditivo o numero E") },
                    shape = RoundedCornerShape(12.dp)
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { mostrarDialogoAnadir = true },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("+ Anadir")
                    }
                    OutlinedButton(
                        onClick = { mostrarAjustes = !mostrarAjustes },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(if (mostrarAjustes) "Ocultar ajustes" else "Mis ajustes (${resuelto.ajustesLocales})")
                    }
                }
            }

            if (mostrarAjustes) {
                item {
                    AjustesLocalesCard(
                        resuelto = resuelto,
                        onRestaurar = onRestaurar,
                        onEliminarPropia = onEliminarPropia,
                        onPedirRestablecer = { confirmarRestablecer = true }
                    )
                }
            }

            item {
                Text(
                    text = levelDescription(level),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (alimentos.isEmpty() && aditivos.isEmpty()) {
                item {
                    Text(
                        text = "Ningun elemento coincide con la busqueda en este nivel.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (alimentos.isNotEmpty()) {
                item { SectionTitle("Alimentos (${alimentos.size})") }
                items(alimentos, key = { "alimento-${it.ref}" }) { entrada ->
                    EntryCard(
                        entrada = entrada,
                        criterios = base.describeCriteria(entrada.criterios).map { it.label },
                        onOcultar = { onOcultar(entrada.ref, entrada.tipo) },
                        onEliminarPropia = { onEliminarPropia(entrada.ref) }
                    )
                }
            }

            if (aditivos.isNotEmpty()) {
                item { SectionTitle("Aditivos, colorantes y edulcorantes (${aditivos.size})") }
                items(aditivos, key = { "aditivo-${it.ref}" }) { entrada ->
                    EntryCard(
                        entrada = entrada,
                        criterios = base.describeCriteria(entrada.criterios).map { it.label },
                        onOcultar = { onOcultar(entrada.ref, entrada.tipo) },
                        onEliminarPropia = { onEliminarPropia(entrada.ref) }
                    )
                }
            }

            item {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = base.disclaimer,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = if (resuelto.ajustesLocales > 0) {
                        "Incluye ${resuelto.ajustesLocales} ajuste(s) propios. " +
                            "Base: ${base.source} · actualizado ${base.generatedAt}"
                    } else {
                        "Fuente: ${base.source} · actualizado ${base.generatedAt}"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                )
                Spacer(Modifier.height(12.dp))
                TextButton(onClick = onBack) { Text("Volver al perfil") }
            }
        }
    }

    if (mostrarDialogoAnadir) {
        DialogoAnadirEntrada(
            onCancelar = { mostrarDialogoAnadir = false },
            onGuardar = { tipo, nombre, nivel, grupo, motivo, detalle ->
                val ok = onAnadir(tipo, nombre, nivel, grupo, motivo, detalle)
                if (ok) mostrarDialogoAnadir = false
                ok
            }
        )
    }

    if (confirmarRestablecer) {
        AlertDialog(
            onDismissRequest = { confirmarRestablecer = false },
            title = { Text("Deshacer mis ajustes") },
            text = {
                Text(
                    "Se eliminaran tus ajustes locales y volvera a verse el semaforo " +
                        "tal como lo calculo el Estudio Clinico. Las condiciones y " +
                        "restricciones que importaste a tu perfil no se tocan."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onRestablecer()
                    confirmarRestablecer = false
                }) { Text("Deshacer ajustes") }
            },
            dismissButton = {
                TextButton(onClick = { confirmarRestablecer = false }) { Text("Cancelar") }
            }
        )
    }
}

// ── Búsqueda ─────────────────────────────────────────────────────────────────

private fun SemaphoreEntry.coincide(query: String): Boolean {
    if (query.isEmpty()) return true
    return titulo.lowercase().contains(query) ||
        etiquetaGrupo.lowercase().contains(query) ||
        motivo.lowercase().contains(query) ||
        detalle.lowercase().contains(query)
}

// ── Componentes ──────────────────────────────────────────────────────────────

private fun colorFor(level: SemaphoreLevel): Color = when (level) {
    SemaphoreLevel.SAFE -> GreenSuccess
    SemaphoreLevel.MODERATE -> OrangeWarning
    SemaphoreLevel.AVOID -> RedError
}

private fun lightFor(level: SemaphoreLevel): Color = when (level) {
    SemaphoreLevel.SAFE -> GreenSuccessLight
    SemaphoreLevel.MODERATE -> OrangeWarningLight
    SemaphoreLevel.AVOID -> RedErrorLight
}

private fun levelDescription(level: SemaphoreLevel): String = when (level) {
    SemaphoreLevel.SAFE ->
        "Verde: consumo recomendado. Estos alimentos y aditivos no agravan ningun rasgo alterado de tu perfil."
    SemaphoreLevel.MODERATE ->
        "Amarillo: consumo restringido. Son utiles pero conviene limitar la frecuencia, la cantidad o la forma de preparacion."
    SemaphoreLevel.AVOID ->
        "Rojo: evitar. Agravan de forma directa un rasgo ya alterado en tus analiticas."
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
        modifier = Modifier.padding(top = 4.dp)
    )
}

/**
 * Aviso de que el catálogo no está personalizado.
 *
 * Se muestra encima del listado porque los niveles que siguen debajo se
 * calcularon con el perfil de otra persona, y presentarlos como propios sería
 * engañoso. El propio texto del historial clínico ya explica cómo importarlo.
 */

@Composable
private fun ProfileCard(resuelto: ResolvedSemaphore) {
    val data = resuelto.base
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(
                text = "Perfil que justifica el semaforo",
                style = MaterialTheme.typography.titleMedium
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = data.profileSummary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(10.dp))
            data.traits.forEach { trait ->
                if (trait.level == SemaphoreLevel.SAFE) return@forEach
                Row(
                    modifier = Modifier.padding(vertical = 3.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .padding(top = 5.dp)
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(colorFor(trait.level))
                    )
                    Column {
                        Text(
                            text = "${trait.label} · ${trait.level.label}",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                        )
                        Text(
                            text = trait.reason,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CounterRow(safe: Int, moderate: Int, avoid: Int) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        CounterCell("Verde", safe, GreenSuccess, GreenSuccessLight, Modifier.weight(1f))
        CounterCell("Amarillo", moderate, OrangeWarning, OrangeWarningLight, Modifier.weight(1f))
        CounterCell("Rojo", avoid, RedError, RedErrorLight, Modifier.weight(1f))
    }
}

@Composable
private fun CounterCell(
    label: String,
    value: Int,
    color: Color,
    background: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = background)
    ) {
        Column(Modifier.padding(12.dp)) {
            Text(
                text = value.toString(),
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = color
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun LevelSelector(
    selected: SemaphoreLevel,
    resuelto: ResolvedSemaphore,
    onSelect: (SemaphoreLevel) -> Unit
) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(SemaphoreLevel.entries.toList()) { level ->
            FilterChip(
                selected = level == selected,
                onClick = { onSelect(level) },
                label = { Text("${level.shortLabel} (${resuelto.cuenta(level)})") },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = lightFor(level),
                    selectedLabelColor = colorFor(level)
                )
            )
        }
    }
}

/** Panel con las entradas retiradas y las añadidas por el usuario. */
@Composable
private fun AjustesLocalesCard(
    resuelto: ResolvedSemaphore,
    onRestaurar: (String) -> Unit,
    onEliminarPropia: (String) -> Unit,
    onPedirRestablecer: () -> Unit
) {
    val propias = resuelto.entradas.filter { it.propio }
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(Modifier.padding(16.dp)) {
            Text("Mis ajustes", style = MaterialTheme.typography.titleMedium)
            Text(
                text = "Lo que retiras o anades aqui no cambia la valoracion del estudio: " +
                    "solo tu lista. Puedes deshacerlo cuando quieras.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(10.dp))

            if (resuelto.ocultos.isEmpty() && propias.isEmpty()) {
                Text(
                    text = "Todavia no has retirado ni anadido nada.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (resuelto.ocultos.isNotEmpty()) {
                Text(
                    text = "Retirados (${resuelto.ocultos.size})",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                resuelto.ocultos.forEach { entrada ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(entrada.titulo, style = MaterialTheme.typography.bodyMedium)
                            Text(
                                text = entrada.etiquetaGrupo,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        TextButton(onClick = { onRestaurar(entrada.ref) }) { Text("Restaurar") }
                    }
                }
                Spacer(Modifier.height(8.dp))
            }

            if (propias.isNotEmpty()) {
                Text(
                    text = "Anadidos por ti (${propias.size})",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                propias.forEach { entrada ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(end = 8.dp)
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(colorFor(entrada.nivel))
                        )
                        Column(Modifier.weight(1f)) {
                            Text(entrada.titulo, style = MaterialTheme.typography.bodyMedium)
                            Text(
                                text = "${entrada.etiquetaGrupo} · ${entrada.nivel.label}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        TextButton(onClick = { onEliminarPropia(entrada.ref) }) { Text("Eliminar") }
                    }
                }
                Spacer(Modifier.height(8.dp))
            }

            if (resuelto.ajustesLocales > 0) {
                OutlinedButton(
                    onClick = onPedirRestablecer,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Deshacer todos mis ajustes")
                }
            }
        }
    }
}

/** Formulario para añadir una entrada propia al semáforo. */
@Composable
private fun DialogoAnadirEntrada(
    onCancelar: () -> Unit,
    onGuardar: (String, String, SemaphoreLevel, String, String, String) -> Boolean
) {
    var esAlimento by remember { mutableStateOf(true) }
    var nombre by remember { mutableStateOf("") }
    var grupo by remember { mutableStateOf("") }
    var nivel by remember { mutableStateOf(SemaphoreLevel.MODERATE) }
    var motivo by remember { mutableStateOf("") }
    var detalle by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onCancelar,
        title = { Text("Anadir al semaforo") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = esAlimento,
                        onClick = { esAlimento = true },
                        label = { Text("Alimento") }
                    )
                    FilterChip(
                        selected = !esAlimento,
                        onClick = { esAlimento = false },
                        label = { Text("Aditivo") }
                    )
                }
                OutlinedTextField(
                    value = nombre,
                    onValueChange = { nombre = it },
                    label = { Text(if (esAlimento) "Nombre del alimento" else "Codigo o nombre (E102)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SemaphoreLevel.entries.forEach { opcion ->
                        FilterChip(
                            selected = nivel == opcion,
                            onClick = { nivel = opcion },
                            label = { Text(opcion.shortLabel) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = lightFor(opcion),
                                selectedLabelColor = colorFor(opcion)
                            )
                        )
                    }
                }
                OutlinedTextField(
                    value = grupo,
                    onValueChange = { grupo = it },
                    label = { Text(if (esAlimento) "Grupo (ej: lacteos)" else "Tipo (ej: Colorante)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
                OutlinedTextField(
                    value = motivo,
                    onValueChange = { motivo = it },
                    label = { Text("Motivo (obligatorio)") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
                OutlinedTextField(
                    value = detalle,
                    onValueChange = { detalle = it },
                    label = { Text(if (esAlimento) "Cantidad recomendada" else "Donde aparece") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
                Text(
                    text = "El motivo es obligatorio: el resto de la relacion esta justificada y " +
                        "una entrada sin explicacion no se puede revisar.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onGuardar(
                        if (esAlimento) SemaphoreOverrideEntity.TIPO_ALIMENTO
                        else SemaphoreOverrideEntity.TIPO_ADITIVO,
                        nombre,
                        nivel,
                        grupo,
                        motivo,
                        detalle
                    )
                }
            ) { Text("Anadir") }
        },
        dismissButton = {
            TextButton(onClick = onCancelar) { Text("Cancelar") }
        }
    )
}

@Composable
private fun EntryCard(
    entrada: SemaphoreEntry,
    criterios: List<String>,
    onOcultar: () -> Unit,
    onEliminarPropia: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .width(5.dp)
                    .height(96.dp)
                    .background(colorFor(entrada.nivel))
            )
            Column(Modifier.padding(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = entrada.titulo,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = lightFor(entrada.nivel)
                    ) {
                        Text(
                            text = entrada.etiquetaGrupo,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                if (entrada.detalle.isNotBlank()) {
                    Text(
                        text = "${entrada.detalleEtiqueta}: ${entrada.detalle}",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                        color = colorFor(entrada.nivel)
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(text = entrada.motivo, style = MaterialTheme.typography.bodySmall)
                if (entrada.alergenos.isNotEmpty()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Alergenos: ${entrada.alergenos.joinToString(", ")}",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF8E24AA)
                    )
                }
                if (entrada.alternativas.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Alternativa: ${entrada.alternativas}",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF0D47A1)
                    )
                }
                if (criterios.isNotEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = criterios.joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f)
                    )
                }
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (entrada.propio) {
                        TextButton(onClick = onEliminarPropia) { Text("Eliminar") }
                    } else {
                        TextButton(onClick = onOcultar) { Text("Quitar de mi lista") }
                    }
                }
            }
        }
    }
}
