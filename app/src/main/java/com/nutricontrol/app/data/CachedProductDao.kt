package com.nutricontrol.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface CachedProductDao {

    @Query("SELECT * FROM cached_products WHERE barcode = :barcode")
    suspend fun getByBarcode(barcode: String): CachedProductEntity?

    @Query("SELECT * FROM cached_products")
    suspend fun getAll(): List<CachedProductEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(product: CachedProductEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(products: List<CachedProductEntity>)

    @Query("DELETE FROM cached_products WHERE timestamp < :threshold")
    suspend fun deleteOlderThan(threshold: Long)

    @Query("DELETE FROM cached_products")
    suspend fun deleteAll()
}