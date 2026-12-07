package com.nutricontrol.app.data

data class NutrientLimit(
    val key: String,
    val name: String,
    val unit: String,
    val dailyLimit: Double,
    val warningThreshold: Double
)

object NutrientLimitData {

    val defaults: List<NutrientLimit> = listOf(
        NutrientLimit("energy", "Energía", "kcal", 2000.0, 0.8),
        NutrientLimit("fat", "Grasas", "g", 70.0, 0.8),
        NutrientLimit("saturatedFat", "Grasas saturadas", "g", 20.0, 0.8),
        NutrientLimit("transFat", "Grasas trans", "g", 2.0, 0.5),
        NutrientLimit("carbohydrates", "Hidratos de carbono", "g", 260.0, 0.8),
        NutrientLimit("sugars", "Azúcares", "g", 50.0, 0.8),
        NutrientLimit("fiber", "Fibra", "g", 25.0, -1.0),
        NutrientLimit("protein", "Proteínas", "g", 50.0, -1.0),
        NutrientLimit("salt", "Sal", "g", 5.0, 0.8),
        NutrientLimit("sodium", "Sodio", "mg", 2000.0, 0.8)
    )

    fun findByKey(key: String): NutrientLimit? =
        defaults.firstOrNull { it.key == key }

    fun enabled(keys: List<String>): List<NutrientLimit> =
        defaults.filter { it.key in keys }
}