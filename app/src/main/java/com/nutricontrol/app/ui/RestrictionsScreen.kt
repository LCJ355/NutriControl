package com.nutricontrol.app.ui

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nutricontrol.app.data.AllergenData
import com.nutricontrol.app.data.ClinicalProfileSuggestions
import com.nutricontrol.app.data.NutrientLimitData
import com.nutricontrol.app.data.SemaphoreAdditive
import com.nutricontrol.app.data.SemaphoreLevel
import com.nutricontrol.app.data.UserProfileEntity
import com.nutricontrol.app.engine.IssueType
import com.nutricontrol.app.ui.components.AnalysisSectionCard
import com.nutricontrol.app.viewmodel.ImportSelection

@Composable
fun RestrictionsScreen(
    initialProfile: UserProfileEntity?,
    profileLoaded: Boolean,
    catalogoAditivos: List<SemaphoreAdditive>,
    sugerencias: ClinicalProfileSuggestions,
    seleccion: ImportSelection,
    cargandoSugerencias: Boolean,
    historialImportado: Boolean,
    nombreArchivoHistorial: String,
    historialImportadoEl: Long,
    resumenHistorial: String,
    mensaje: String?,
    onAlternarAlimento: (String) -> Unit,
    onAlternarAditivo: (String) -> Unit,
    onAlternarAlergeno: (String) -> Unit,
    onAplicarSeleccion: () -> Unit,
    onImportarHistorial: (android.net.Uri) -> Unit,
    onOlvidarHistorial: () -> Unit,
    onLimpiarMensaje: () -> Unit,
    onBack: () -> Unit,
    onSave: (UserProfileEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    if (!profileLoaded) {
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }
    val base = initialProfile ?: UserProfileEntity()

    // Las claves hacen que la lista se reconstruya cuando la importacion cambia
    // el perfil, para que el usuario vea lo que acaba de anadir.
    val claveAlergenos = base.selectedAllergenIds.joinToString("|")
    val claveAditivos = base.bannedAdditiveCodes.joinToString("|")
    val claveIngredientes = base.bannedIngredients.joinToString("|")
    val claveLimites = base.enabledNutrientLimits.joinToString("|")

    val allergens = rememberSaveable(
        claveAlergenos,
        saver = listSaver(
            save = { it.toList() },
            restore = { it.toMutableStateList() }
        )
    ) { base.selectedAllergenIds.toMutableStateList() }
    val additives = rememberSaveable(
        claveAditivos,
        saver = listSaver(
            save = { it.toList() },
            restore = { it.toMutableStateList() }
        )
    ) { base.bannedAdditiveCodes.toMutableStateList() }
    val ingredients = rememberSaveable(
        claveIngredientes,
        saver = listSaver(
            save = { it.toList() },
            restore = { it.toMutableStateList() }
        )
    ) { base.bannedIngredients.toMutableStateList() }
    val nutrientLimits = rememberSaveable(
        claveLimites,
        saver = listSaver(
            save = { it.toList() },
            restore = { it.toMutableStateList() }
        )
    ) { base.enabledNutrientLimits.toMutableStateList() }

    var newIngredient by rememberSaveable { mutableStateOf("") }
    var additiveQuery by rememberSaveable { mutableStateOf("") }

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
                .padding(horizontal = 24.dp, vertical = 28.dp)
        ) {
            Column {
                Text(
                    text = "Restricciones alimentarias",
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color.White
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Configura alergenos, aditivos e ingredientes a evitar",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.85f)
                )
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                MensajeImportacion(mensaje = mensaje, onDescartar = onLimpiarMensaje)
            }
            item {
                HistorialClinicoCard(
                    historialImportado = historialImportado,
                    nombreArchivo = nombreArchivoHistorial,
                    importadoEl = historialImportadoEl,
                    resumen = resumenHistorial,
                    onImportar = onImportarHistorial,
                    onOlvidar = onOlvidarHistorial
                )
            }
            item {
                EstudioClinicoRestriccionesSection(
                    sugerencias = sugerencias,
                    seleccion = seleccion,
                    cargando = cargandoSugerencias,
                    historialImportado = historialImportado,
                    onAlternarAlimento = onAlternarAlimento,
                    onAlternarAditivo = onAlternarAditivo,
                    onAlternarAlergeno = onAlternarAlergeno,
                    onAplicar = onAplicarSeleccion
                )
            }
            item {
                AllergenSection(allergens = allergens)
            }
            item {
                AdditiveSection(
                    additives = additives,
                    catalogo = catalogoAditivos,
                    query = additiveQuery,
                    onQuery = { additiveQuery = it }
                )
            }
            item {
                IngredientSection(
                    ingredients = ingredients,
                    newIngredient = newIngredient,
                    onNewIngredient = { newIngredient = it }
                )
            }
            item {
                NutrientSection(nutrientLimits = nutrientLimits)
            }
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = onBack,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Atras")
                    }
                    Button(
                        modifier = Modifier.weight(1f),
                        onClick = {
                            onSave(
                                base.copy(
                                    selectedAllergenIds = allergens.toList(),
                                    bannedAdditiveCodes = additives.toList(),
                                    bannedIngredients = ingredients.toList().filter { it.isNotBlank() },
                                    enabledNutrientLimits = nutrientLimits.toList()
                                )
                            )
                        },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Guardar")
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun SectionCard(title: String, subtitle: String, content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(12.dp))
            content()
        }
    }
}

/** Aviso con el resultado de la última importación desde el Estudio Clínico. */
@Composable
internal fun MensajeImportacion(mensaje: String?, onDescartar: () -> Unit) {
    if (mensaje.isNullOrBlank()) return
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = GreenSuccessLight)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, top = 10.dp, bottom = 10.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = mensaje,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onDescartar) {
                Text("X", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

/**
 * Importación de restricciones sugeridas por el Estudio Clínico.
 *
 * Solo se ofrecen los elementos que el semáforo sitúa en "evitar": volcar los
 * amarillos convertiría una recomendación de moderación en una prohibición.
 * Nada se añade sin marcar la casilla y pulsar el botón.
 */
@Composable
private fun EstudioClinicoRestriccionesSection(
    sugerencias: ClinicalProfileSuggestions,
    seleccion: ImportSelection,
    cargando: Boolean,
    historialImportado: Boolean,
    onAlternarAlimento: (String) -> Unit,
    onAlternarAditivo: (String) -> Unit,
    onAlternarAlergeno: (String) -> Unit,
    onAplicar: () -> Unit
) {
    SectionCard(
        title = "Desde el estudio clinico",
        subtitle = "Alimentos, aditivos y alergenos que el semaforo situa en rojo. " +
            "Revisa y anade solo lo que quieras usar como restriccion."
    ) {
        if (cargando) {
            Text(
                "Cargando datos del estudio...",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            return@SectionCard
        }

        if (!historialImportado) {
            Text(
                "Estas sugerencias salen de tus analiticas, asi que no hay ninguna hasta que " +
                    "importes tu historial clinico. Importalo arriba y volveran a aparecer aqui.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            return@SectionCard
        }

        if (sugerencias.isEmpty) {
            Text(
                "Tu historial no incluye restricciones sugeridas.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            return@SectionCard
        }

        Text(
            text = "${sugerencias.profileSummary} · ${sugerencias.desde} a ${sugerencias.hasta}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(12.dp))

        // Cada grupo se despliega a peticion. Con un historial importado pueden ser
        // mas de 70 sugerencias: construirlas todas de golpe al abrir la pantalla
        // bloquea la interfaz y en telefonia modesta puede tumbar la aplicacion.
        if (sugerencias.alergenos.isNotEmpty()) {
            GrupoImportacion(
                titulo = "Alergenos detectados",
                total = sugerencias.alergenos.size,
                seleccionados = sugerencias.alergenos.count { seleccion.alergenos.contains(it.id) },
                onAlternarTodo = {
                    if (sugerencias.alergenos.all { seleccion.alergenos.contains(it.id) }) {
                        sugerencias.alergenos.forEach { onAlternarAlergeno(it.id) }
                    } else {
                        sugerencias.alergenos
                            .filterNot { seleccion.alergenos.contains(it.id) }
                            .forEach { onAlternarAlergeno(it.id) }
                    }
                }
            ) {
                sugerencias.alergenos.forEach { alergeno ->
                    FilaImportacion(
                        titulo = alergeno.nombre,
                        motivo = alergeno.motivo,
                        marcado = seleccion.alergenos.contains(alergeno.id),
                        onCambiar = { onAlternarAlergeno(alergeno.id) }
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
        }

        if (sugerencias.aditivosEnRojo.isNotEmpty()) {
            GrupoImportacion(
                titulo = "Aditivos a evitar",
                total = sugerencias.aditivosEnRojo.size,
                seleccionados = sugerencias.aditivosEnRojo.count { seleccion.aditivos.contains(it.id) },
                onAlternarTodo = {
                    if (sugerencias.aditivosEnRojo.all { seleccion.aditivos.contains(it.id) }) {
                        sugerencias.aditivosEnRojo.forEach { onAlternarAditivo(it.id) }
                    } else {
                        sugerencias.aditivosEnRojo
                            .filterNot { seleccion.aditivos.contains(it.id) }
                            .forEach { onAlternarAditivo(it.id) }
                    }
                }
            ) {
                sugerencias.aditivosEnRojo.forEach { aditivo ->
                    FilaImportacion(
                        titulo = aditivo.titulo,
                        motivo = aditivo.motivo,
                        marcado = seleccion.aditivos.contains(aditivo.id),
                        onCambiar = { onAlternarAditivo(aditivo.id) }
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
        }

        if (sugerencias.alimentosEnRojo.isNotEmpty()) {
            GrupoImportacion(
                titulo = "Alimentos a evitar",
                total = sugerencias.alimentosEnRojo.size,
                seleccionados = sugerencias.alimentosEnRojo.count { seleccion.alimentos.contains(it.id) },
                onAlternarTodo = {
                    if (sugerencias.alimentosEnRojo.all { seleccion.alimentos.contains(it.id) }) {
                        sugerencias.alimentosEnRojo.forEach { onAlternarAlimento(it.id) }
                    } else {
                        sugerencias.alimentosEnRojo
                            .filterNot { seleccion.alimentos.contains(it.id) }
                            .forEach { onAlternarAlimento(it.id) }
                    }
                }
            ) {
                sugerencias.alimentosEnRojo.forEach { alimento ->
                    FilaImportacion(
                        titulo = "${alimento.titulo} · ${alimento.grupo}",
                        motivo = alimento.motivo,
                        marcado = seleccion.alimentos.contains(alimento.id),
                        onCambiar = { onAlternarAlimento(alimento.id) }
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        Text(
            text = sugerencias.avisoImportacion,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onAplicar,
                enabled = seleccion.total > 0,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(if (seleccion.total > 0) "Anadir ${seleccion.total}" else "Anadir")
            }
        }
    }
}

@Composable
private fun GrupoImportacion(
    titulo: String,
    total: Int,
    seleccionados: Int,
    onAlternarTodo: () -> Unit,
    contenido: @Composable () -> Unit
) {
    var desplegado by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "$titulo ($total)",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.weight(1f)
        )
        if (seleccionados > 0) {
            Text(
                text = "$seleccionados marcado(s)",
                style = MaterialTheme.typography.bodySmall,
                color = GreenSuccess
            )
            Spacer(Modifier.width(6.dp))
        }
        TextButton(onClick = { desplegado = !desplegado }) {
            Text(if (desplegado) "Ocultar" else "Ver y elegir")
        }
    }

    if (desplegado) {
        TextButton(onClick = onAlternarTodo) {
            Text(if (seleccionados == total) "Quitar todos" else "Marcar todos")
        }
        contenido()
        Spacer(Modifier.height(4.dp))
    }
}

@Composable
private fun FilaImportacion(
    titulo: String,
    motivo: String,
    marcado: Boolean,
    onCambiar: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.Top
    ) {
        Checkbox(checked = marcado, onCheckedChange = { onCambiar() })
        Column(modifier = Modifier.weight(1f)) {
            Text(titulo, style = MaterialTheme.typography.bodyMedium)
            Text(
                text = motivo,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun AllergenSection(allergens: MutableList<String>) {
    SectionCard(
        title = "Alergenos",
        subtitle = "Marco los alergenos que debes evitar en tus alimentos"
    ) {
        AllergenData.all.forEach { allergen ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Checkbox(
                    checked = allergens.contains(allergen.id),
                    onCheckedChange = { checked ->
                        if (checked) {
                            if (!allergens.contains(allergen.id)) allergens.add(allergen.id)
                        } else {
                            allergens.remove(allergen.id)
                        }
                    }
                )
                Text(allergen.name, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
private fun AdditiveSection(
    additives: MutableList<String>,
    catalogo: List<SemaphoreAdditive>,
    query: String,
    onQuery: (String) -> Unit
) {
    SectionCard(
        title = "Aditivos, colorantes y edulcorantes",
        subtitle = "Catalogo valorado segun tus analiticas. Marca los que quieras evitar: " +
            "los de nivel rojo son los mas restrictivos."
    ) {
        if (catalogo.isEmpty()) {
            Text(
                "No se ha podido cargar el catalogo de aditivos del estudio clinico.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            return@SectionCard
        }

        OutlinedTextField(
            value = query,
            onValueChange = onQuery,
            label = { Text("Buscar aditivo (ej: E621 o aspartamo)") },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            singleLine = true
        )
        Spacer(Modifier.height(12.dp))

        val q = query.lowercase().trim()
        val filtered = if (q.isBlank()) {
            catalogo
        } else {
            catalogo.filter {
                it.code.lowercase().contains(q) ||
                    it.name.lowercase().contains(q) ||
                    it.typeLabel.lowercase().contains(q)
            }
        }

        if (filtered.isEmpty()) {
            Text(
                "Ningun aditivo coincide con la busqueda.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            return@SectionCard
        }

        // OJO: aquí NO puede ir un LazyColumn. Esta seccion vive dentro del
        // LazyColumn de la pantalla, y anidar dos componentes con scroll vertical
        // hace que Compose mida el interno con altura infinita y lance
        // IllegalStateException al abrir la pantalla. Se usa un Column normal, que
        // ademas es correcto porque el catalogo es una lista finita y conocida.
        Column(modifier = Modifier.fillMaxWidth()) {
            filtered.forEach { additive ->
                val color = when (additive.level) {
                    SemaphoreLevel.SAFE -> GreenSuccess
                    SemaphoreLevel.MODERATE -> OrangeWarning
                    SemaphoreLevel.AVOID -> RedError
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top
                ) {
                    Checkbox(
                        checked = additives.contains(additive.code),
                        onCheckedChange = { checked ->
                            if (checked) {
                                if (!additives.contains(additive.code)) additives.add(additive.code)
                            } else {
                                additives.remove(additive.code)
                            }
                        }
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                additive.code,
                                style = MaterialTheme.typography.labelLarge,
                                color = color,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(additive.name, style = MaterialTheme.typography.bodyMedium)
                        }
                        Text(
                            "${additive.typeLabel} · ${additive.level.label}",
                            style = MaterialTheme.typography.bodySmall,
                            color = color
                        )
                        Text(
                            additive.reason,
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
private fun IngredientSection(
    ingredients: MutableList<String>,
    newIngredient: String,
    onNewIngredient: (String) -> Unit
) {
    SectionCard(
        title = "Ingredientes prohibidos",
        subtitle = "Añade ingredientes concretos que quieras evitar (ej: aceite de palma, aspartamo)"
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = newIngredient,
                onValueChange = onNewIngredient,
                label = { Text("Ej: aceite de palma") },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp),
                singleLine = true
            )
            Button(
                onClick = {
                    val trimmed = newIngredient.trim()
                    if (trimmed.isNotEmpty() && !ingredients.contains(trimmed)) {
                        ingredients.add(trimmed)
                        onNewIngredient("")
                    }
                },
                enabled = newIngredient.trim().isNotEmpty(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("+")
            }
        }
        if (ingredients.isEmpty()) {
            Spacer(Modifier.height(8.dp))
            Text(
                "No has añadido ingredientes prohibidos.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            Spacer(Modifier.height(8.dp))
            ingredients.forEach { ingredient ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp)
                ) {
                    Text(
                        text = ingredient,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { ingredients.remove(ingredient) }) {
                        Text(
                            "X",
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NutrientSection(nutrientLimits: MutableList<String>) {
    SectionCard(
        title = "Limites nutricionales",
        subtitle = "Activa los nutrientes que quieres vigilar. Se alerta si un producto supera los limites diarios."
    ) {
        NutrientLimitData.defaults.forEach { limit ->
            if (limit.warningThreshold < 0) return@forEach
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Checkbox(
                    checked = nutrientLimits.contains(limit.key),
                    onCheckedChange = { checked ->
                        if (checked) {
                            if (!nutrientLimits.contains(limit.key)) nutrientLimits.add(limit.key)
                        } else {
                            nutrientLimits.remove(limit.key)
                        }
                    }
                )
                Column {
                    Text(limit.name, style = MaterialTheme.typography.bodyMedium)
                    Text(
                        "Limite diario: ${if (limit.unit == "mg") limit.dailyLimit.toInt() else limit.dailyLimit.toInt()} ${limit.unit}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

fun shareAnalysis(context: Context, result: com.nutricontrol.app.engine.FullAnalysis, productName: String?) {
    val label = when {
        result.overallLabel.contains("SIN ALERTAS") -> "SIN ALERTAS"
        result.overallLabel.contains("REVISAR") -> "REVISAR"
        else -> result.overallLabel
    }
    val sb = StringBuilder()
    sb.appendLine("NutriControl - Resultado del analisis")
    sb.appendLine("---------------------------------")
    if (!productName.isNullOrBlank()) sb.appendLine("Producto: $productName")
    sb.appendLine("Valoracion general: $label")
    sb.appendLine()
    sb.appendLine("Glucosa: ${result.glucose.label}")
    sb.appendLine("  ${result.glucose.reason}")
    sb.appendLine()
    sb.appendLine("Ácido úrico: ${result.uricAcid.label}")
    sb.appendLine("  ${result.uricAcid.reason}")
    if (result.restrictions.issues.isNotEmpty()) {
        val calidad = result.restrictions.issues.filter { it.type == IssueType.NUTRI_SCORE }
        val restricciones = result.restrictions.issues.filter { it.type != IssueType.NUTRI_SCORE }
        if (calidad.isNotEmpty()) {
            sb.appendLine()
            sb.appendLine("Calidad del producto:")
            calidad.forEach { issue -> sb.appendLine("  - ${issue.title}") }
        }
        if (restricciones.isNotEmpty()) {
            sb.appendLine()
            sb.appendLine("Restricciones alimentarias:")
            restricciones.forEach { issue -> sb.appendLine("  - ${issue.title}") }
        }
    }
    sb.appendLine()
    sb.appendLine("Fuente: NutriControl")

    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, sb.toString())
    }
    context.startActivity(Intent.createChooser(sendIntent, "Compartir resultado"))
}

@Composable
fun RestrictionsResultCard(
    result: com.nutricontrol.app.engine.FullAnalysis,
    modifier: Modifier = Modifier
) {
    val issues = result.restrictions.issues
    // El Nutri-Score valora la calidad global del producto, no es una
    // restricción personal. Se muestra aparte para no mezclarlo con alérgenos
    // ni ingredientes prohibidos.
    val calidad = issues.filter { it.type == IssueType.NUTRI_SCORE }
    val restricciones = issues.filter { it.type != IssueType.NUTRI_SCORE }

    Column(modifier = modifier) {
        if (calidad.isNotEmpty()) {
            CalidadProductoCard(calidad)
            Spacer(Modifier.height(12.dp))
        }

        val label = when {
            restricciones.any { it.level.danger } -> "PRECAUCIÓN"
            restricciones.isNotEmpty() -> "PRECAUCIÓN"
            else -> "FAVORABLE"
        }

        // Encabezado con el nombre de lo detectado. Antes decía
        // "1 componente(s) incompatible(s)" y no aclaraba cuál era.
        val encabezado = when {
            restricciones.isEmpty() -> null
            restricciones.size == 1 -> {
                val issue = restricciones.first()
                if (issue.level.danger) {
                    "Componente incompatible con tu perfil: ${issue.title}"
                } else {
                    "Aspecto que conviene revisar: ${issue.title}"
                }
            }
            else -> {
                val peligros = restricciones.count { it.level.danger }
                val avisos = restricciones.size - peligros
                when {
                    peligros > 0 && avisos > 0 ->
                        "$peligros componente${if (peligros == 1) "" else "s"} incompatible${if (peligros == 1) "" else "s"} y $avisos aspecto${if (avisos == 1) "" else "s"} a revisar:"
                    peligros > 0 ->
                        "$peligros componente${if (peligros == 1) "" else "s"} incompatible${if (peligros == 1) "" else "s"} con tu perfil:"
                    else ->
                        "$avisos aspecto${if (avisos == 1) "" else "s"} que conviene revisar:"
                }
            }
        }

        AnalysisSectionCard(
            title = "Restricciones alimentarias",
            label = label,
            icon = Icons.Default.Check
        ) {
            if (restricciones.isEmpty()) {
                Text(
                    text = if (issues.isEmpty()) {
                        result.restrictions.summary.ifEmpty { "No se han configurado restricciones." }
                    } else {
                        "No se han detectado alérgenos, ingredientes ni aditivos incompatibles con tu perfil."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Text(
                    text = encabezado.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                restricciones.forEach { issue ->
                    FilaRestriccion(
                        issue = issue,
                        mostrarTitulo = restricciones.size > 1
                    )
                }
            }
        }
    }
}

/** Tarjeta independiente para la valoración nutricional global (Nutri-Score). */
@Composable
private fun CalidadProductoCard(issues: List<com.nutricontrol.app.engine.RestrictionIssue>) {
    val grado = issues
        .firstOrNull { it.title.startsWith("Nutri-Score", ignoreCase = true) }
        ?.title
        ?.substringAfter(":")
        ?.trim()
        ?.uppercase()
        .orEmpty()

    AnalysisSectionCard(
        title = "Calidad del producto",
        label = "MEJORABLE",
        icon = Icons.Default.Star
    ) {
        if (grado.isNotEmpty()) {
            Text(
                text = "Nutri-Score $grado",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium
            )
            Spacer(Modifier.height(4.dp))
        }
        issues.forEach { issue ->
            if (grado.isEmpty() || issue.title.startsWith("Nutri-Score", ignoreCase = true)) {
                Text(
                    text = issue.message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (grado.isNotEmpty()) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Escala de A (mejor) a E (peor). Valora el conjunto del producto, no un ingrediente concreto.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun FilaRestriccion(
    issue: com.nutricontrol.app.engine.RestrictionIssue,
    mostrarTitulo: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(
                    if (issue.level.danger) RedError else OrangeWarning
                )
        )
        Column {
            // Con un único elemento su título ya está en el encabezado.
            if (mostrarTitulo) {
                Text(
                    text = issue.title,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium
                )
            }
            Text(
                text = issue.message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun ShareAnalysisButton(
    context: Context,
    result: com.nutricontrol.app.engine.FullAnalysis,
    productName: String?,
    modifier: Modifier = Modifier
) {
    Button(
        onClick = { shareAnalysis(context, result, productName) },
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp)
    ) {
        Icon(Icons.Default.Check, contentDescription = null)
        Spacer(Modifier.width(8.dp))
        Text("Compartir resultado")
    }
}