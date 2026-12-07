package com.nutricontrol.app.data

data class Allergen(
    val id: String,
    val name: String,
    val keywords: List<String>
)

object AllergenData {

    val all: List<Allergen> = listOf(
        Allergen("gluten", "Gluten", listOf("gluten", "trigo", "cebada", "centeno", "avena", "wheat", "barley", "rye", "oat")),
        Allergen("crustaceans", "Crustáceos", listOf("crustáceos", "camarón", "langostino", "cangrejo", "crustaceans", "shrimp")),
        Allergen("eggs", "Huevos", listOf("huevo", "huevos", "egg", "eggs", "albumina", "clara")),
        Allergen("fish", "Pescado", listOf("pescado", "bacalao", "atún", "sardina", "fish", "cod", "tuna")),
        Allergen("peanuts", "Cacahuetes", listOf("cacahuete", "cacahuetes", "maní", "peanut", "peanuts")),
        Allergen("soybeans", "Soja", listOf("soja", "soya", "soy", "lecitina de soja")),
        Allergen("milk", "Leche", listOf("leche", "lactosa", "caseína", "suero", "milk", "lactose", "casein", "whey")),
        Allergen("nuts", "Frutos secos", listOf("nuez", "nueces", "almendra", "avellana", "pistacho", "nuez de brasil", "cashew", "almond", "hazelnut", "pecan", "walnut")),
        Allergen("celery", "Apio", listOf("apio", "celery")),
        Allergen("mustard", "Mostaza", listOf("mostaza", "mustard")),
        Allergen("sesame", "Sésamo", listOf("sésamo", "sesamo", "ajonjolí", "sesame")),
        Allergen("sulphites", "Sulfitos", listOf("sulfito", "sulfitos", "dióxido de azufre", "sulfite", "sulphite", "sulfur dioxide")),
        Allergen("lupins", "Altramuz", listOf("altramuz", "altramuces", "lupin", "lupins")),
        Allergen("molluscs", "Moluscos", listOf("molusco", "moluscos", "mejillón", "calamar", "caracol", "mollusc", "mussel", "squid"))
    )

    fun findAllergensInText(text: String?, restrictedIds: List<String>): List<Allergen> {
        if (text.isNullOrBlank() || restrictedIds.isEmpty()) return emptyList()
        val normalized = normalize(text)
        val result = mutableListOf<Allergen>()
        for (id in restrictedIds) {
            val allergen = all.firstOrNull { it.id == id } ?: continue
            if (allergen.keywords.any { kw -> normalized.contains(normalize(kw)) }) {
                result.add(allergen)
            }
        }
        return result
    }

    fun normalize(input: String): String =
        input.lowercase()
            .replace('á', 'a').replace('é', 'e').replace('í', 'i')
            .replace('ó', 'o').replace('ú', 'u').replace('ü', 'u')
            .replace('ñ', 'n')
}