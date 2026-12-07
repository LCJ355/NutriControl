package com.nutricontrol.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class ActivityLevel { SEDENTARIO, MODERADO, ACTIVO, MUY_ACTIVO }

enum class MedicalCondition { DIABETES_TIPO_1, DIABETES_TIPO_2, GOTA, HIPERURICEMIA, HIPERTENSION, NINGUNO }

@Entity(tableName = "user_profile")
data class UserProfileEntity(
    @PrimaryKey val id: Int = 1,
    val name: String = "",
    val weight: Double = 70.0,
    val height: Double = 170.0,
    val activityLevel: ActivityLevel = ActivityLevel.MODERADO,
    val conditions: List<MedicalCondition> = listOf(MedicalCondition.NINGUNO),
    val customConditions: List<String> = emptyList(),
    val targetGlucoseCarbs: Double = 45.0,
    val targetGlucoseSugars: Double = 15.0,
    val targetUricAcidMg: Int = 400,
    val selectedAllergenIds: List<String> = emptyList(),
    val bannedAdditiveCodes: List<String> = emptyList(),
    val bannedIngredients: List<String> = emptyList(),
    val enabledNutrientLimits: List<String> = emptyList()
)
