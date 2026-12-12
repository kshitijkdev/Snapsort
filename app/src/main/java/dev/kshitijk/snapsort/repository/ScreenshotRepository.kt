package dev.kshitijk.snapsort.repository

import android.content.Context
import android.net.Uri
import dev.kshitijk.snapsort.classifier.ScreenshotClassifier
import dev.kshitijk.snapsort.data.ProcessingState
import dev.kshitijk.snapsort.data.ScreenshotDao
import dev.kshitijk.snapsort.data.ScreenshotEntity
import dev.kshitijk.snapsort.scanner.ScreenshotDetector
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.withContext

class ScreenshotRepository(
    private val dao: ScreenshotDao,
    private val context: Context
) {
    val allScreenshots: Flow<List<ScreenshotEntity>> = dao.getAllScreenshots()
    val needsReviewCount: Flow<Int> = dao.getNeedsReviewCount()
    val totalCount: Flow<Int> = dao.getTotalCount()

    fun getScreenshotsByCategory(category: String): Flow<List<ScreenshotEntity>> {
        return dao.getScreenshotsByCategory(category)
    }

    fun getCategoryCount(category: String): Flow<Int> {
        return dao.getCountByCategory(category)
    }

    fun searchScreenshots(query: String): Flow<List<ScreenshotEntity>> {
        return dao.searchScreenshots(query)
    }

    fun getNeedsReviewScreenshots(): Flow<List<ScreenshotEntity>> {
        return dao.getScreenshotsByProcessingState(ProcessingState.NEEDS_REVIEW)
    }

    suspend fun performScanAndProcess(): Int = withContext(Dispatchers.IO) {
        val detected = ScreenshotDetector.scanMediaStoreForScreenshots(context)
        val existingMediaStoreIds = dao.getAllMediaStoreIds().toSet()

        val newScreenshots = detected.filter { it.mediaStoreId !in existingMediaStoreIds }
        if (newScreenshots.isNotEmpty()) {
            dao.insertScreenshots(newScreenshots)
        }

        processPending()
        return@withContext newScreenshots.size
    }

    suspend fun processPending() = withContext(Dispatchers.IO) {
        while (true) {
            val batch = dao.outdated(ScreenshotClassifier.VERSION)
            if (batch.isEmpty()) break
            for (item in batch) {
                val result = ScreenshotClassifier.classifyText(item.ocrText)
                dao.refreshClassification(item.id, result.category, result.tags.joinToString(","),
                    result.processingState, ScreenshotClassifier.VERSION)
            }
        }
        val pendingFlow = dao.getScreenshotsByProcessingState(ProcessingState.PENDING)
        val pendingList = pendingFlow.firstOrNull() ?: emptyList()

        for (item in pendingList) {
            val uri = Uri.parse(item.contentUriString)
            val result = ScreenshotClassifier.processImage(context, uri)

            val updated = item.copy(
                category = if (item.isManualOverride) item.category else result.category,
                tags = result.tags.joinToString(","),
                ocrText = result.extractedText,
                processingState = if (item.isManualOverride) ProcessingState.COMPLETED else result.processingState,
                classifierVersion = ScreenshotClassifier.VERSION,
                dateProcessed = System.currentTimeMillis()
            )
            dao.updateScreenshot(updated)
        }
    }

    suspend fun updateCategoryManual(id: Long, category: String) = withContext(Dispatchers.IO) {
        dao.updateCategoryManual(id, category)
    }

    suspend fun clearIndex() = withContext(Dispatchers.IO) {
        dao.deleteAll()
    }

    suspend fun verifyAccessibleOriginals() = withContext(Dispatchers.IO) {
        val list = dao.getAllScreenshots().firstOrNull() ?: emptyList()

        for (item in list) {
            try {
                val uri = Uri.parse(item.contentUriString)
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    stream.close()
                }
            } catch (e: Exception) {
                if (item.processingState != ProcessingState.ORIGINAL_DELETED && item.processingState != ProcessingState.INACCESSIBLE) {
                    dao.updateProcessingState(item.id, ProcessingState.INACCESSIBLE)
                }
            }
        }
    }
}
