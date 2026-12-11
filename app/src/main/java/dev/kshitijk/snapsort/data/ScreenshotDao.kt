package dev.kshitijk.snapsort.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ScreenshotDao {
    @Query("SELECT * FROM screenshots ORDER BY dateTaken DESC")
    fun getAllScreenshots(): Flow<List<ScreenshotEntity>>

    @Query("SELECT * FROM screenshots WHERE category = :category ORDER BY dateTaken DESC")
    fun getScreenshotsByCategory(category: String): Flow<List<ScreenshotEntity>>

    @Query("SELECT * FROM screenshots WHERE processingState = :state ORDER BY dateTaken DESC")
    fun getScreenshotsByProcessingState(state: String): Flow<List<ScreenshotEntity>>

    @Query("SELECT * FROM screenshots WHERE id = :id LIMIT 1")
    fun getScreenshotById(id: Long): ScreenshotEntity?

    @Query("SELECT * FROM screenshots WHERE mediaStoreId = :mediaStoreId LIMIT 1")
    fun getScreenshotByMediaStoreId(mediaStoreId: Long): ScreenshotEntity?

    @Query("SELECT mediaStoreId FROM screenshots")
    fun getAllMediaStoreIds(): List<Long>

    @Query("SELECT COUNT(*) FROM screenshots WHERE category = :category")
    fun getCountByCategory(category: String): Flow<Int>

    @Query("SELECT COUNT(*) FROM screenshots")
    fun getTotalCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM screenshots WHERE processingState = 'NEEDS_REVIEW'")
    fun getNeedsReviewCount(): Flow<Int>

    @Query("SELECT * FROM screenshots WHERE ocrText LIKE '%' || :query || '%' OR displayName LIKE '%' || :query || '%' OR category LIKE '%' || :query || '%' OR tags LIKE '%' || :query || '%' ORDER BY dateTaken DESC")
    fun searchScreenshots(query: String): Flow<List<ScreenshotEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    fun insertScreenshots(screenshots: List<ScreenshotEntity>): List<Long>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    fun insertScreenshot(screenshot: ScreenshotEntity): Long

    @Update
    fun updateScreenshot(screenshot: ScreenshotEntity): Int

    @Query("UPDATE screenshots SET category = :category, isManualOverride = 1 WHERE id = :id")
    fun updateCategoryManual(id: Long, category: String): Int

    @Query("UPDATE screenshots SET processingState = :state WHERE id = :id")
    fun updateProcessingState(id: Long, state: String): Int

    @Query("DELETE FROM screenshots")
    fun deleteAll(): Int
}
