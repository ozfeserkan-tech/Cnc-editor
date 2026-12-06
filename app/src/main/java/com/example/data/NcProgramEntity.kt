package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "nc_programs")
data class NcProgramEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val code: String,
    val machineType: String,
    val dialect: String,
    val latheDiameterMode: Boolean,
    val updatedAt: Long = System.currentTimeMillis(),
)
