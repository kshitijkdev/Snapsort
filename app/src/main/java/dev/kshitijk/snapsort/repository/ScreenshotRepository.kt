package dev.kshitijk.snapsort.repository

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.sync.withLock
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

    private val processing = kotlinx.coroutines.sync.Mutex()

    suspend fun processPending() = withContext(Dispatchers.IO) {
        processing.withLock {
            while (true) {
                val batch = dao.pending(ScreenshotClassifier.VERSION)
                if (batch.isEmpty()) break
                for (item in batch) {
                    val result = ScreenshotClassifier.processImage(context, Uri.parse(item.contentUriString))
                    dao.finishScan(item.id, result.category, result.tags.joinToString(","),
                        result.extractedText, ScreenshotClassifier.VERSION, System.currentTimeMillis(),
                        result.processingState, result.labels, result.qr, result.digest, result.signature)
                }
            }
        }
    }

    suspend fun saveNote(id: Long, note: String) = withContext(Dispatchers.IO) { dao.saveNote(id, note) }

    suspend fun editSelection(ids: List<Long>, favorite: Boolean?, category: String?) =
        withContext(Dispatchers.IO) { dao.editSelection(ids, favorite, category) }

    suspend fun clearIndex() = withContext(Dispatchers.IO) {
        dao.deleteAll()
        context.getSharedPreferences("rules", Context.MODE_PRIVATE).edit().clear().apply()
        androidx.work.WorkManager.getInstance(context).cancelAllWorkByTag("snap-reminders")
        context.getSystemService(android.app.NotificationManager::class.java).cancelAll()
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
