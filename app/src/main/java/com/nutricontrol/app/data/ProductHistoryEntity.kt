package com.nutricontrol.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "product_history")
data class ProductHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val barcode: String = "",
    val productName: String = "",
    val brand: String = "",
    val scanDate: Long = System.currentTimeMillis(),
    val ocrText: String = "",
    val scannedWith: String = "",
    val glucoseLabel: String = "",
    val glucoseCarbs: Double? = null,
    val glucoseSugars: Double? = null,
    val glucoseFiber: Double? = null,
    val glucoseReason: String = "",
    val uricAcidLabel: String = "",
    val uricAcidReason: String = "",
    val overallLabel: String = "",
    /**
     * Análisis completo serializado con Gson. Permite reabrir un escaneo antiguo
     * sin perder restricciones, recomendación ni motivos. Los registros creados
     * antes de la versión 8 no lo tienen y se muestran con el modo de respaldo.
     */
    val analysisJson: String = ""
)
