package dev.kshitijk.snapsort.scanner

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import dev.kshitijk.snapsort.data.Categories
import dev.kshitijk.snapsort.data.ProcessingState
import dev.kshitijk.snapsort.data.ScreenshotEntity

object ScreenshotDetector {

    fun isScreenshot(displayName: String, relativePath: String?, dataPath: String?): Boolean {
        val lowerName = displayName.lowercase()
        val lowerRelPath = relativePath?.lowercase() ?: ""
        val lowerDataPath = dataPath?.lowercase() ?: ""

        // Check path / directory for screenshot indicators
        val pathMatches = lowerRelPath.contains("screenshot") ||
                lowerRelPath.contains("screen_capture") ||
                lowerRelPath.contains("screencap") ||
                lowerDataPath.contains("screenshot") ||
                lowerDataPath.contains("screen_capture") ||
                lowerDataPath.contains("screencap")

        // Check file display name patterns
        val nameMatches = lowerName.startsWith("screenshot") ||
                lowerName.startsWith("screen_") ||
                lowerName.contains("screenshot") ||
                lowerName.startsWith("scrnshot") ||
                lowerName.matches(Regex("""^\d{8}_\d{6}.*""")) || // 20261211_234500 format common in Samsung/Android
                lowerName.matches(Regex("""^screenshot_\d+.*"""))

        // Exclude common non-screenshot folders unless explicitly in a Screenshot subfolder
        val isCamera = (lowerDataPath.contains("dcim/camera") || lowerRelPath.contains("dcim/camera")) && !pathMatches
        val isDownload = (lowerDataPath.contains("download") || lowerRelPath.contains("download")) && !pathMatches

        if (isCamera || isDownload) {
            return false
        }

        return pathMatches || nameMatches
    }

    fun scanMediaStoreForScreenshots(context: Context, sinceDateAddedSeconds: Long = 0): List<ScreenshotEntity> {
        val screenshots = mutableListOf<ScreenshotEntity>()
        val projection = arrayOf(
            MediaStore.Images.Media._ID,
            MediaStore.Images.Media.DISPLAY_NAME,
            MediaStore.Images.Media.DATE_TAKEN,
            MediaStore.Images.Media.DATE_ADDED,
            MediaStore.Images.Media.WIDTH,
            MediaStore.Images.Media.HEIGHT,
            MediaStore.Images.Media.SIZE,
            MediaStore.Images.Media.MIME_TYPE,
            MediaStore.Images.Media.DATA
        ).let {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                it + MediaStore.Images.Media.RELATIVE_PATH
            } else {
                it
            }
        }

        val selection = if (sinceDateAddedSeconds > 0) {
            "${MediaStore.Images.Media.DATE_ADDED} > ?"
        } else {
            null
        }

        val selectionArgs = if (sinceDateAddedSeconds > 0) {
            arrayOf(sinceDateAddedSeconds.toString())
        } else {
            null
        }

        val sortOrder = "${MediaStore.Images.Media.DATE_TAKEN} DESC"

        try {
            context.contentResolver.query(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                projection,
                selection,
                selectionArgs,
                sortOrder
            )?.use { cursor ->
                val idColumn = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
                val nameColumn = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DISPLAY_NAME)
                val dateTakenColumn = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_TAKEN)
                val dateAddedColumn = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_ADDED)
                val widthColumn = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.WIDTH)
                val heightColumn = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.HEIGHT)
                val sizeColumn = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.SIZE)
                val mimeTypeColumn = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.MIME_TYPE)
                val dataColumn = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATA)
                val relativePathColumn = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    cursor.getColumnIndex(MediaStore.Images.Media.RELATIVE_PATH)
                } else {
                    -1
                }

                while (cursor.moveToNext()) {
                    val mediaStoreId = cursor.getLong(idColumn)
                    val displayName = cursor.getString(nameColumn) ?: "Screenshot"
                    val dateAdded = cursor.getLong(dateAddedColumn)
                    val dateTaken = cursor.getLong(dateTakenColumn).takeIf { it > 0 }
                        ?: dateAdded.takeIf { it > 0 }?.times(1000) ?: System.currentTimeMillis()
                    val width = cursor.getInt(widthColumn)
                    val height = cursor.getInt(heightColumn)
                    val size = cursor.getLong(sizeColumn)
                    val mimeType = cursor.getString(mimeTypeColumn) ?: "image/png"
                    val dataPath = cursor.getString(dataColumn)
                    val relativePath = if (relativePathColumn != -1) cursor.getString(relativePathColumn) else null

                    if (isScreenshot(displayName, relativePath, dataPath)) {
                        val contentUri: Uri = ContentUris.withAppendedId(
                            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                            mediaStoreId
                        )
                        screenshots.add(
                            ScreenshotEntity(
                                mediaStoreId = mediaStoreId,
                                contentUriString = contentUri.toString(),
                                displayName = displayName,
                                relativePath = relativePath,
                                dateTaken = dateTaken,
                                dateAdded = dateAdded,
                                width = width,
                                height = height,
                                size = size,
                                mimeType = mimeType,
                                isScreenshot = true,
                                category = Categories.OTHER,
                                processingState = ProcessingState.PENDING
                            )
                        )
                    }
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        return screenshots
    }
}
