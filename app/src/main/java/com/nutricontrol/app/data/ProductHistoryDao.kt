package com.nutricontrol.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query

@Dao
interface ProductHistoryDao {
    @Query("SELECT * FROM product_history ORDER BY scanDate DESC")
    suspend fun getAll(): List<ProductHistoryEntity>

    @Query("SELECT * FROM product_history ORDER BY scanDate DESC LIMIT :n")
    suspend fun getLast(n: Int): List<ProductHistoryEntity>

    @Insert
    suspend fun insert(product: ProductHistoryEntity): Long

    @Insert
    suspend fun insertAll(products: List<ProductHistoryEntity>)

    @Query("DELETE FROM product_history WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM product_history")
    suspend fun deleteAll()
}
