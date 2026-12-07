package com.nutricontrol.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface PurineAliasDao {

    @Query("SELECT * FROM purine_aliases")
    suspend fun getAll(): List<PurineAliasEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(aliases: List<PurineAliasEntity>)

    @Query("SELECT COUNT(*) FROM purine_aliases")
    suspend fun count(): Int
}