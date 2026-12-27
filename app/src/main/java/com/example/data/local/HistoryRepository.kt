package com.example.data.local

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File

class HistoryRepository(
    private val dao: UpscaleHistoryDao
) {
    val historyFlow: Flow<List<UpscaleHistoryEntity>> = dao.observeAll()

    suspend fun recordResult(item: UpscaleHistoryEntity): Long = dao.insert(item)

    suspend fun deleteItem(item: UpscaleHistoryEntity) {
        dao.deleteById(item.id)
        withContext(Dispatchers.IO) {
            runCatching { File(item.outputPath).takeIf { it.exists() }?.delete() }
            runCatching { File(item.originalCopyPath).takeIf { it.exists() }?.delete() }
        }
    }

    suspend fun clearAll(currentItems: List<UpscaleHistoryEntity>) {
        dao.deleteAll()
        withContext(Dispatchers.IO) {
            currentItems.forEach { item ->
                runCatching { File(item.outputPath).takeIf { it.exists() }?.delete() }
                runCatching { File(item.originalCopyPath).takeIf { it.exists() }?.delete() }
            }
        }
    }
}
