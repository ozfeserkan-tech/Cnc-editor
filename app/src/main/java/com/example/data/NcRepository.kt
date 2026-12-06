package com.example.data

import com.example.nc.ControllerDialect
import com.example.nc.MachineType
import com.example.nc.SamplePrograms
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow

class NcRepository(
    private val dao: NcProgramDao,
) {
    fun observePrograms(): Flow<List<NcProgramEntity>> = dao.observeAll()

    suspend fun seedSamplesIfEmpty() {
        try {
            if (dao.count() == 0) {
                val baseTime = System.currentTimeMillis()
                SamplePrograms.templates.reversed().forEachIndexed { index, tpl ->
                    dao.upsert(
                        NcProgramEntity(
                            name = tpl.name,
                            code = tpl.code,
                            machineType = tpl.machineType.name,
                            dialect = tpl.dialect.name,
                            latheDiameterMode = tpl.latheDiameterMode,
                            updatedAt = baseTime + index,
                        )
                    )
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
        }
    }

    suspend fun saveProgram(
        id: Long,
        name: String,
        code: String,
        machineType: MachineType,
        dialect: ControllerDialect,
        latheDiameterMode: Boolean,
    ): Long {
        val safeName = name.trim().ifEmpty { "Adsız Program.nc" }
        return dao.upsert(
            NcProgramEntity(
                id = id,
                name = safeName,
                code = code,
                machineType = machineType.name,
                dialect = dialect.name,
                latheDiameterMode = latheDiameterMode,
                updatedAt = System.currentTimeMillis(),
            )
        )
    }

    suspend fun deleteProgram(id: Long) {
        dao.deleteById(id)
    }
}
