package dev.kshitijk.snapsort.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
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

    @Query("SELECT * FROM screenshots WHERE note LIKE '%' || :query || '%' OR ocrText LIKE '%' || :query || '%' OR displayName LIKE '%' || :query || '%' OR category LIKE '%' || :query || '%' OR tags LIKE '%' || :query || '%' ORDER BY dateTaken DESC")
    fun searchScreenshots(query: String): Flow<List<ScreenshotEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    fun insertScreenshots(screenshots: List<ScreenshotEntity>): List<Long>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    fun insertScreenshot(screenshot: ScreenshotEntity): Long

    @Query("SELECT * FROM screenshots WHERE classifierVersion < :version AND isManualOverride = 0 AND processingState IN ('COMPLETED','NEEDS_REVIEW') AND ocrText != '' LIMIT 64")
    fun outdated(version: Int): List<ScreenshotEntity>

    @Query("UPDATE screenshots SET category=:category, tags=:tags, processingState=:state, classifierVersion=:version WHERE id=:id AND isManualOverride=0 AND classifierVersion < :version AND processingState IN ('COMPLETED','NEEDS_REVIEW')")
    fun refreshClassification(id: Long, category: String, tags: String, state: String, version: Int)

    @Query("""UPDATE screenshots SET
        category = CASE WHEN isManualOverride THEN category ELSE :category END,
        tags=:tags, ocrText=:text, classifierVersion=:version, dateProcessed=:time,
        processingState=CASE WHEN isManualOverride AND :state='NEEDS_REVIEW' THEN 'COMPLETED' ELSE :state END
        WHERE id=:id AND processingState='PENDING'""")
    fun finishScan(id: Long, category: String, tags: String, text: String, version: Int, time: Long, state: String)

    @Query("UPDATE screenshots SET note=:note WHERE id=:id")
    fun saveNote(id: Long, note: String)

    @Query("UPDATE screenshots SET favorite=:favorite WHERE id IN (:ids)")
    fun markFavorites(ids: List<Long>, favorite: Boolean)

    @Query("""UPDATE screenshots SET category=:category, isManualOverride=1,
        processingState=CASE WHEN processingState='NEEDS_REVIEW' THEN 'COMPLETED' ELSE processingState END
        WHERE id IN (:ids)""")
    fun categorize(ids: List<Long>, category: String)

    @Transaction
    fun editSelection(ids: List<Long>, favorite: Boolean?, category: String?) {
        require((category == null) != (favorite == null))
        ids.chunked(900).forEach { batch ->
            if (favorite != null) markFavorites(batch, favorite)
            else categorize(batch, requireNotNull(category))
        }
    }

    @Query("UPDATE screenshots SET processingState = :state WHERE id = :id")
    fun updateProcessingState(id: Long, state: String): Int

    @Query("DELETE FROM screenshots")
    fun deleteAll(): Int
}
