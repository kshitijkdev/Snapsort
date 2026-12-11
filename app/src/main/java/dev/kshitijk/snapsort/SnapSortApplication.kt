package dev.kshitijk.snapsort

import android.app.Application
import dev.kshitijk.snapsort.data.AppDatabase
import dev.kshitijk.snapsort.repository.ScreenshotRepository

class SnapSortApplication : Application() {
    val database: AppDatabase by lazy { AppDatabase.getDatabase(this) }
    val repository: ScreenshotRepository by lazy { ScreenshotRepository(database.screenshotDao(), this) }

    override fun onCreate() {
        super.onCreate()
        instance = this
    }

    companion object {
        lateinit var instance: SnapSortApplication
            private set
    }
}
