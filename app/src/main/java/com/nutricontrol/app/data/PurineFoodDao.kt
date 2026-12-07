package com.nutricontrol.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface PurineFoodDao {
    @Query("SELECT * FROM purine_foods WHERE nameEs LIKE '%' || :query || '%' OR nameEn LIKE '%' || :query || '%'")
    suspend fun searchByName(query: String): List<PurineFoodEntity>

    @Query("SELECT * FROM purine_foods WHERE category = :category")
    suspend fun getByCategory(category: String): List<PurineFoodEntity>

    @Query("SELECT * FROM purine_foods")
    suspend fun getAll(): List<PurineFoodEntity>

    @Query("SELECT COUNT(*) FROM purine_foods")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(foods: List<PurineFoodEntity>)
}
