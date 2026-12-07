package com.nutricontrol.app.engine

data class GlucoseAnalysis(
    val label: String,
    val reason: String,
    val carbs: Double?,
    val sugars: Double?,
    val fiber: Double?,
    val score: Int
)

data class MatchedFood(
    val nameEs: String,
    val purineMg: Int,
    val category: String,
    val confidence: Float,
    val isAlcohol: Boolean
)

data class PurineAnalysis(
    val label: String,
    val reason: String,
    val matchedFoods: List<MatchedFood>,
    val estimatedPurines: Int?
)

data class FullAnalysis(
    val glucose: GlucoseAnalysis,
    val uricAcid: PurineAnalysis,
    val restrictions: RestrictionAnalysis,
    val recommendation: Recommendation,
    val overallLabel: String,
    val overallReason: String,
    val scannedWith: String,
    val timestamp: Long
)
