package com.nutricontrol.app.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "purine_foods",
    indices = [Index("nameEs"), Index("category")]
)
data class PurineFoodEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nameEs: String,
    val nameEn: String,
    val purineMg: Int,
    val category: String,
    val isAlcohol: Boolean = false
)
