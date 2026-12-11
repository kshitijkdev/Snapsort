package dev.kshitijk.snapsort.scanner

import android.content.Context
import android.database.ContentObserver
import android.net.Uri
import android.os.Handler
import android.os.Looper
import dev.kshitijk.snapsort.repository.ScreenshotRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MediaStoreObserver(
    private val context: Context,
    private val repository: ScreenshotRepository,
    private val scope: CoroutineScope
) : ContentObserver(Handler(Looper.getMainLooper())) {

    override fun onChange(selfChange: Boolean, uri: Uri?) {
        super.onChange(selfChange, uri)
        scope.launch(Dispatchers.IO) {
            try {
                repository.performScanAndProcess()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }
}
