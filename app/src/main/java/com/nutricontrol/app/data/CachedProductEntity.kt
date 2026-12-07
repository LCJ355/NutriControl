package com.nutricontrol.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "cached_products")
data class CachedProductEntity(
    @PrimaryKey val barcode: String,
    val productName: String?,
    val brands: String?,
    val nutriscoreGrade: String?,
    val ingredientsText: String?,
    val nutrimentsCsv: String,
    val imageUrl: String?,
    val categories: String?,
    val additivesCsv: String,
    /** Ultima edicion del producto en Open Food Facts, en milisegundos. */
    val lastModified: Long? = null,
    val timestamp: Long = System.currentTimeMillis()
)