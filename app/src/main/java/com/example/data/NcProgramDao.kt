package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface NcProgramDao {
    @Query("SELECT * FROM nc_programs ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<NcProgramEntity>>

    @Query("SELECT COUNT(*) FROM nc_programs")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(program: NcProgramEntity): Long

    @Query("DELETE FROM nc_programs WHERE id = :id")
    suspend fun deleteById(id: Long)
}
