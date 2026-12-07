package com.nutricontrol.app.data

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query

/**
 * Carta de restaurante guardada desde el historial.
 *
 * El analisis completo se guarda como JSON para poder reabrir la carta sin
 * volver a descargarla. Solo se guarda si el usuario lo pide al terminar.
 */
@Entity(tableName = "menu_history")
data class MenuHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val url: String = "",
    val domain: String = "",
    val source: String = "",
    val savedAt: Long = System.currentTimeMillis(),
    val dangerCount: Int = 0,
    val warningCount: Int = 0,
    val dishesCount: Int = 0,
    val analysisJson: String = ""
)

@Dao
interface MenuHistoryDao {
    @Query("SELECT * FROM menu_history ORDER BY savedAt DESC")
    suspend fun getAll(): List<MenuHistoryEntity>

    @Insert
    suspend fun insert(item: MenuHistoryEntity)

    @Insert
    suspend fun insertAll(items: List<MenuHistoryEntity>)

    @Query("DELETE FROM menu_history WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM menu_history")
    suspend fun deleteAll()
}
