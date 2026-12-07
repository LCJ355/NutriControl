package com.nutricontrol.app.menu

import com.nutricontrol.app.data.AllergenData
import com.nutricontrol.app.data.ENumberMatcher
import com.nutricontrol.app.data.MedicalCondition
import com.nutricontrol.app.data.UserProfileEntity
import java.net.URI

/**
 * Analiza el texto de una carta de restaurante y genera avisos por plato.
 *
 * Una carta no es una etiqueta nutricional: no trae gramajes ni valores por
 * 100 g. Por eso este motor no calcula calorias ni macros; solo busca
 * ingredientes y elaboraciones que puedan chocar con el perfil del usuario.
 */
object MenuEngine {

    private const val MAX_PLATOS = 200
    private const val MAX_LINEA = 140

    private val SECCIONES = setOf(
        "entrantes", "para compartir", "primeros", "segundos", "principales",
        "postres", "bebidas", "vinos", "cervezas", "cocteles", "tapas",
        "raciones", "ensaladas", "carnes", "pescados", "arroces", "pizzas",
        "hamburguesas", "sandwiches", "desayunos", "menu", "menu del dia",
        "alergenos", "informacion", "guarniciones", "salsas", "helados"
    )

    private val LINEAS_IGNORADAS = setOf(
        "iva incluido", "iva no incluido", "pan y cubiertos", "servicio incluido",
        "suplemento", "precio", "impuestos incluidos", "carta", "menu"
    )

    private val CONTACTO = Regex("""(?:\+?\d[\s.\-]?){7,}""")

    // Terminos culinarios que no aparecen en las etiquetas de los productos pero
    // si en las cartas. Se suman a las palabras clave de AllergenData.
    private val TERMINOS_ALERGENOS: Map<String, List<String>> = mapOf(
        "gluten" to listOf(
            "pan", "panes", "pasta", "pizza", "empanado", "empanada", "rebozado",
            "rebozada", "croqueta", "croquetas", "masa", "hojaldre", "brioche",
            "cerveza", "cuscus", "couscous", "seitan", "bizcocho", "galleta",
            "tostada", "bocadillo", "sandwich", "hamburguesa", "lasana",
            "canelones", "macarrones", "espagueti", "fideos", "tempura", "panko",
            "raviolis", "ravioli", "noodles", "burrito", "taco", "fajita",
            "crepe", "torrija", "churro", "churros", "tarta"
        ),
        "milk" to listOf(
            "queso", "nata", "mantequilla", "bechamel", "yogur", "helado",
            "lactosa", "flan", "natillas", "mousse"
        ),
        "eggs" to listOf(
            "mayonesa", "tortilla", "revuelto", "merengue", "bizcocho",
            "empanado", "rebozado", "croqueta", "flan"
        ),
        "fish" to listOf(
            "atun", "bacalao", "salmon", "anchoa", "sardina", "merluza",
            "lubina", "dorada", "pez", "pescado", "boqueron", "trucha",
            "bonito", "rape", "rodaballo"
        ),
        "crustaceans" to listOf(
            "gamba", "gambas", "langostino", "langostinos", "camaron",
            "cangrejo", "bogavante", "langosta", "marisco", "mariscos"
        ),
        "molluscs" to listOf(
            "mejillon", "mejillones", "almeja", "almejas", "calamar",
            "calamares", "pulpo", "caracol", "caracoles", "vieira", "vieiras"
        ),
        "nuts" to listOf(
            "almendra", "almendras", "nuez", "nueces", "avellana", "avellanas",
            "pistacho", "pistachos", "anacardo", "cacahuete", "cacahuetes"
        ),
        "peanuts" to listOf("cacahuete", "cacahuetes", "mani"),
        "soybeans" to listOf("soja", "tofu", "edamame", "tempeh"),
        "sesame" to listOf("sesamo", "tahini", "ajonjoli"),
        "celery" to listOf("apio"),
        "mustard" to listOf("mostaza"),
        "sulphites" to listOf("sulfito", "sulfitos"),
        "lupins" to listOf("altramuz", "altramuces")
    )

    private val TERMINOS_DIABETES = listOf(
        "azucar", "azucares", "miel", "postre", "tarta", "helado", "chocolate",
        "refresco", "zumo", "frito", "fritura", "rebozado", "empanado",
        "brioche", "hojaldre", "caramelo", "sirope", "flan", "natillas",
        "bizcocho", "galleta"
    )

    private val TERMINOS_URICO = listOf(
        "marisco", "mariscos", "gamba", "gambas", "langostino", "mejillon",
        "almeja", "calamar", "pulpo", "vieira", "bogavante", "langosta",
        "higado", "viscera", "rinon", "molleja", "anchoa", "sardina",
        "boqueron", "cerveza", "vino", "vermut", "cava", "champan", "alcohol"
    )

    private val TERMINOS_COLESTEROL = listOf(
        "frito", "fritura", "rebozado", "empanado", "mantequilla", "nata",
        "queso", "embutido", "chorizo", "salchicha", "bacon", "panceta",
        "mayonesa", "bechamel", "hojaldre", "manteca", "crema"
    )

    private val TERMINOS_HIPERTENSION = listOf(
        "embutido", "jamon", "chorizo", "salchicha", "bacon", "panceta",
        "bacalao", "salazon", "ahumado", "soja", "salsa", "sal", "anchoa",
        "aceituna", "encurtido", "caldo"
    )

    private val TERMINOS_FRITURA = listOf(
        "frito", "frita", "fritos", "fritas", "fritura", "rebozado",
        "rebozada", "empanado", "empanada", "croqueta", "croquetas",
        "tempura", "crujiente"
    )

    fun analizar(
        texto: String,
        url: String,
        fuente: MenuSource,
        truncado: Boolean,
        perfil: UserProfileEntity?
    ): MenuAnalysis {
        val lineas = limpiarLineas(texto)

        val platos = mutableListOf<MenuDish>()
        var seccion: String? = null

        for (linea in lineas) {
            if (esSeccion(linea)) {
                seccion = linea.trim().trimEnd(':').take(40)
                continue
            }
            if (esLineaIgnorada(linea)) continue
            if (linea.length > MAX_LINEA) continue
            if (!tieneLetras(linea)) continue

            val alertas = alertasDe(linea, perfil)
            platos.add(MenuDish(name = linea, section = seccion, alerts = alertas))
            if (platos.size >= MAX_PLATOS) break
        }

        val notas = mutableListOf<String>()
        if (perfil == null || perfilSinRestricciones(perfil)) {
            notas.add("No tienes alergias ni restricciones configuradas: solo se muestran avisos generales de elaboración.")
        }
        if (truncado || platos.size >= MAX_PLATOS) {
            notas.add("La carta era muy larga y se analizaron solo los primeros platos.")
        }

        return MenuAnalysis(
            url = url,
            domain = dominio(url),
            source = fuente,
            dishes = platos,
            truncated = truncado || platos.size >= MAX_PLATOS,
            notes = notas
        )
    }

    private fun limpiarLineas(texto: String): List<String> {
        val resultado = LinkedHashSet<String>()
        for (bruta in texto.lines()) {
            var linea = bruta.replace('\u00A0', ' ').trim()
            if (linea.isEmpty()) continue
            linea = quitarPrecio(linea)
            linea = quitarVineta(linea).trim()
            if (linea.length < 3) continue
            if (linea.contains("http://") || linea.contains("https://")) continue
            if (linea.count { it.isDigit() } > linea.length / 2) continue
            resultado.add(linea)
        }
        return resultado.toList()
    }

    private fun quitarVineta(linea: String): String =
        linea.replace(Regex("""^[-•·*–—]\s*"""), "")
            .replace(Regex("""^\d{1,2}[.)]\s+"""), "")

    private fun quitarPrecio(linea: String): String =
        linea.replace(
            Regex(
                """\s*(?:[.·]{2,}\s*)?\d{1,4}(?:[.,]\d{1,2})?\s*(?:€|eur|euros?)\s*$""",
                RegexOption.IGNORE_CASE
            ),
            ""
        )

    private fun esSeccion(linea: String): Boolean {
        val norm = AllergenData.normalize(linea).trim().trimEnd(':')
        if (norm in SECCIONES) return true
        return linea.endsWith(":") && linea.length <= 40
    }

    private fun esLineaIgnorada(linea: String): Boolean {
        val norm = AllergenData.normalize(linea)
        if (norm in LINEAS_IGNORADAS) return true
        if (norm.startsWith("reservas") || norm.startsWith("telefono")) return true
        return CONTACTO.containsMatchIn(linea)
    }

    private fun tieneLetras(linea: String): Boolean = linea.any { it.isLetter() }

    private fun perfilSinRestricciones(perfil: UserProfileEntity): Boolean =
        perfil.selectedAllergenIds.isEmpty() &&
            perfil.bannedIngredients.isEmpty() &&
            perfil.bannedAdditiveCodes.isEmpty() &&
            perfil.conditions.all { it == MedicalCondition.NINGUNO } &&
            perfil.customConditions.isEmpty()

    private fun alertasDe(plato: String, perfil: UserProfileEntity?): List<MenuAlert> {
        val norm = AllergenData.normalize(plato)
        val alertas = mutableListOf<MenuAlert>()

        if (perfil == null) {
            agregarAvisoFritura(norm, alertas)
            return alertas
        }

        // Alergenos: palabras de etiqueta + terminos culinarios de la carta.
        for (id in perfil.selectedAllergenIds) {
            val alergeno = AllergenData.all.firstOrNull { it.id == id } ?: continue
            val porPalabra = AllergenData.findAllergensInText(plato, listOf(id)).isNotEmpty()
            val porPlato = TERMINOS_ALERGENOS[id].orEmpty().any { contiene(norm, it) }
            if (porPalabra || porPlato) {
                alertas.add(
                    MenuAlert(
                        level = MenuAlertLevel.DANGER,
                        title = "Alérgeno: ${alergeno.name}",
                        detail = "La carta sugiere ${alergeno.name.lowercase()} en «$plato». Confírmalo con el restaurante."
                    )
                )
            }
        }

        for (prohibido in perfil.bannedIngredients) {
            if (prohibido.isBlank()) continue
            if (contiene(norm, AllergenData.normalize(prohibido))) {
                alertas.add(
                    MenuAlert(
                        level = MenuAlertLevel.DANGER,
                        title = "Ingrediente prohibido: $prohibido",
                        detail = "La carta menciona «$prohibido» en este plato."
                    )
                )
            }
        }

        for (codigo in perfil.bannedAdditiveCodes) {
            if (ENumberMatcher.contiene(plato, codigo)) {
                alertas.add(
                    MenuAlert(
                        level = MenuAlertLevel.DANGER,
                        title = "Aditivo: $codigo",
                        detail = "El plato incluye un aditivo que tienes marcado como prohibido."
                    )
                )
            }
        }

        val condiciones = perfil.conditions
        if (condiciones.any { it == MedicalCondition.DIABETES_TIPO_1 || it == MedicalCondition.DIABETES_TIPO_2 } &&
            TERMINOS_DIABETES.any { contiene(norm, it) }
        ) {
            alertas.add(
                MenuAlert(
                    MenuAlertLevel.WARNING,
                    "Aviso para diabetes",
                    "Ingredientes o elaboraciones que suelen elevar los azúcares o cargar de hidratos."
                )
            )
        }

        if (condiciones.any { it == MedicalCondition.GOTA || it == MedicalCondition.HIPERURICEMIA } &&
            TERMINOS_URICO.any { contiene(norm, it) }
        ) {
            alertas.add(
                MenuAlert(
                    MenuAlertLevel.WARNING,
                    "Aviso para ácido úrico",
                    "Marisco, pescado azul, vísceras o alcohol: conviene moderar la ración."
                )
            )
        }

        if (condiciones.any { it == MedicalCondition.HIPERTENSION } &&
            TERMINOS_HIPERTENSION.any { contiene(norm, it) }
        ) {
            alertas.add(
                MenuAlert(
                    MenuAlertLevel.WARNING,
                    "Aviso para hipertensión",
                    "Embutidos, salazones, salsas o aperitivos salados: contenido alto en sal."
                )
            )
        }

        val tieneColesterol = perfil.customConditions.any {
            AllergenData.normalize(it).contains("colesterol")
        }
        if (tieneColesterol && TERMINOS_COLESTEROL.any { contiene(norm, it) }) {
            alertas.add(
                MenuAlert(
                    MenuAlertLevel.WARNING,
                    "Aviso para colesterol",
                    "Fritura, mantequilla, nata, queso o embutido: mejor moderar la cantidad."
                )
            )
        }

        agregarAvisoFritura(norm, alertas)

        return alertas
            .distinctBy { it.title }
            .sortedBy { if (it.level == MenuAlertLevel.DANGER) 0 else 1 }
            .take(6)
    }

    private fun agregarAvisoFritura(norm: String, alertas: MutableList<MenuAlert>) {
        if (alertas.any { it.title == "Elaboración frita o rebozada" }) return
        if (TERMINOS_FRITURA.any { contiene(norm, it) }) {
            alertas.add(
                MenuAlert(
                    MenuAlertLevel.WARNING,
                    "Elaboración frita o rebozada",
                    "La fritura y el rebozado suelen aumentar la grasa y las calorías del plato."
                )
            )
        }
    }

    /**
     * Coincidencia por palabra completa en terminos cortos: evita que "sal"
     * marque "salmón" o "ensalada", y que "pan" marque "panceta".
     */
    private fun contiene(textoNormalizado: String, termino: String): Boolean {
        if (termino.length > 4) return textoNormalizado.contains(termino)
        val patron = Regex("""(^|[^a-z0-9])${Regex.escape(termino)}([^a-z0-9]|$)""")
        return patron.containsMatchIn(textoNormalizado)
    }

    private fun dominio(url: String): String = runCatching {
        URI(url).host?.removePrefix("www.")
    }.getOrNull()?.takeIf { it.isNotBlank() } ?: url
}
