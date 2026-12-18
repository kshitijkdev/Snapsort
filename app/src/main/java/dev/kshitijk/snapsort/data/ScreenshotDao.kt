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

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    fun insertScreenshots(screenshots: List<ScreenshotEntity>): List<Long>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    fun insertScreenshot(screenshot: ScreenshotEntity): Long

    @Query("""SELECT * FROM screenshots WHERE processingState='PENDING'
        OR (classifierVersion < :version AND processingState IN ('COMPLETED','NEEDS_REVIEW','FAILED'))
        ORDER BY dateTaken DESC LIMIT 16""")
    fun pending(version: Int): List<ScreenshotEntity>

    @Query("""UPDATE screenshots SET
        category = CASE WHEN isManualOverride OR :state='FAILED' THEN category ELSE :category END,
        tags=CASE WHEN :state='FAILED' THEN tags ELSE :tags END,
        ocrText=CASE WHEN :state='FAILED' THEN ocrText ELSE :text END,
        classifierVersion=:version, dateProcessed=:time, labels=:labels, qr=:qr, digest=:digest, signature=:signature,
        processingState=CASE WHEN isManualOverride AND :state='NEEDS_REVIEW' THEN 'COMPLETED' ELSE :state END
        WHERE id=:id""")
    fun finishScan(id: Long, category: String, tags: String, text: String, version: Int, time: Long,
        state: String, labels: String, qr: String, digest: String, signature: String)

    @Query("UPDATE screenshots SET collections=:names WHERE id=:id")
    fun setCollections(id: Long, names: String)

    @Transaction
    fun collection(ids: List<Long>, name: String, add: Boolean) {
        require(name.isNotBlank() && name.none { it.isISOControl() })
        for (id in ids) {
            val names = getScreenshotById(id)?.collections?.lines()?.filter(String::isNotBlank)?.toMutableSet() ?: continue
            if (add) names.add(name) else names.remove(name)
            setCollections(id, names.joinToString("\n"))
        }
    }

    @Query("UPDATE screenshots SET reminder=:time WHERE id=:id")
    fun remind(id: Long, time: Long)

    @Query("UPDATE screenshots SET reminder=0 WHERE id=:id AND reminder=:time")
    fun clearReminder(id: Long, time: Long)

    @Query("DELETE FROM screenshots WHERE id IN (:ids)")
    fun forget(ids: List<Long>)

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
