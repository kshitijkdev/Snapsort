package dev.kshitijk.snapsort.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

object Categories {
    const val MEDICAL = "Medical"
    const val SHOPPING = "Shopping"
    const val FOOD = "Food"
    const val EDUCATION = "Education"
    const val FINANCE = "Finance"
    const val TRAVEL = "Travel"
    const val OTHER = "Other"

    val ALL = listOf(MEDICAL, SHOPPING, FOOD, EDUCATION, FINANCE, TRAVEL, OTHER)
}

object ProcessingState {
    const val PENDING = "PENDING"
    const val PROCESSING = "PROCESSING"
    const val COMPLETED = "COMPLETED"
    const val NEEDS_REVIEW = "NEEDS_REVIEW"
    const val FAILED = "FAILED"
    const val ORIGINAL_DELETED = "ORIGINAL_DELETED"
    const val INACCESSIBLE = "INACCESSIBLE"
}

@Entity(
    tableName = "screenshots",
    indices = [
        Index(value = ["mediaStoreId"], unique = true),
        Index(value = ["category"]),
        Index(value = ["processingState"]),
        Index(value = ["dateTaken"])
    ]
)
data class ScreenshotEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val mediaStoreId: Long,
    val contentUriString: String,
    val displayName: String,
    val relativePath: String?,
    val dateTaken: Long,
    val dateAdded: Long,
    val width: Int,
    val height: Int,
    val size: Long,
    val mimeType: String,
    val isScreenshot: Boolean,
    val category: String = Categories.OTHER,
    val tags: String = "",
    val ocrText: String = "",
    val processingState: String = ProcessingState.PENDING,
    val classifierVersion: Int = 1,
    val isManualOverride: Boolean = false,
    val dateProcessed: Long = 0,
    @androidx.room.ColumnInfo(defaultValue = "0") val favorite: Boolean = false,
    @androidx.room.ColumnInfo(defaultValue = "''") val note: String = "",
    @androidx.room.ColumnInfo(defaultValue = "''") val labels: String = "",
    @androidx.room.ColumnInfo(defaultValue = "''") val qr: String = "",
    @androidx.room.ColumnInfo(defaultValue = "''") val digest: String = "",
    @androidx.room.ColumnInfo(defaultValue = "''") val signature: String = "",
    @androidx.room.ColumnInfo(defaultValue = "''") val collections: String = "",
    @androidx.room.ColumnInfo(defaultValue = "0") val reminder: Long = 0
)
