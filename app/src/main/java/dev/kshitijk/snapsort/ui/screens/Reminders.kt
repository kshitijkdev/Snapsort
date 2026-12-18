package dev.kshitijk.snapsort.ui.screens

import android.Manifest
import android.app.*
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.work.*
import dev.kshitijk.snapsort.MainActivity
import dev.kshitijk.snapsort.SnapSortApplication
import dev.kshitijk.snapsort.data.ScreenshotEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.ZoneId
import java.util.concurrent.TimeUnit

class ReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val id = inputData.getLong("id", 0)
        val dao = SnapSortApplication.instance.database.screenshotDao()
        val item = dao.getScreenshotById(id) ?: return@withContext Result.success()
        if (item.reminder != inputData.getLong("time", -1)) return@withContext Result.success()
        val context = applicationContext
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(NotificationChannel("reminders", "Screenshot reminders",
            NotificationManager.IMPORTANCE_DEFAULT))
        val open = Intent(context, MainActivity::class.java).putExtra("reminder", id)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        val tap = PendingIntent.getActivity(context, id.toInt(), open,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        if (manager.areNotificationsEnabled()) {
            try {
                manager.notify(id.toInt(), Notification.Builder(context, "reminders")
                    .setContentTitle("SnapSort reminder").setContentText("Tap to revisit your screenshot")
                    .setSmallIcon(android.R.drawable.ic_popup_reminder).setContentIntent(tap)
                    .setAutoCancel(true).build())
            } catch (_: SecurityException) { return@withContext Result.failure() }
        }
        dao.clearReminder(id, item.reminder)
        Result.success()
    }
}

@Composable
internal fun ReminderButton(item: ScreenshotEntity, suggested: LocalDate?) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val manager = WorkManager.getInstance(context)
    val key = "reminder-${item.id}"
    fun save(time: Long) {
        scope.launch {
            withContext(Dispatchers.IO) {
                SnapSortApplication.instance.database.screenshotDao().remind(item.id, time)
                if (time == 0L) manager.cancelUniqueWork(key) else {
                    val task = OneTimeWorkRequestBuilder<ReminderWorker>()
                        .addTag("snap-reminders")
                        .setInitialDelay((time - System.currentTimeMillis()).coerceAtLeast(0), TimeUnit.MILLISECONDS)
                        .setInputData(workDataOf("id" to item.id, "time" to time)).build()
                    manager.enqueueUniqueWork(key, ExistingWorkPolicy.REPLACE, task)
                }
            }
        }
    }
    fun choose() {
        if (!context.getSystemService(NotificationManager::class.java).areNotificationsEnabled()) {
            Toast.makeText(context, "Enable notifications in Android settings first.", Toast.LENGTH_LONG).show()
            return
        }
        val today = LocalDate.now()
        val day = suggested?.takeIf { it >= today } ?: today.plusDays(1)
        DatePickerDialog(context, { _, y, m, d ->
            TimePickerDialog(context, { _, hour, minute ->
                val time = LocalDate.of(y, m + 1, d).atTime(hour, minute).atZone(ZoneId.systemDefault())
                    .toInstant().toEpochMilli()
                if (time > System.currentTimeMillis()) save(time)
                else Toast.makeText(context, "Choose a future time.", Toast.LENGTH_SHORT).show()
            }, 9, 0, android.text.format.DateFormat.is24HourFormat(context)).show()
        }, day.year, day.monthValue - 1, day.dayOfMonth).apply {
            datePicker.minDate = System.currentTimeMillis()
        }.show()
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        if (it) choose() else Toast.makeText(context, "Notification permission required.", Toast.LENGTH_SHORT).show()
    }
    TextButton({
        if (item.reminder != 0L) save(0L)
        else if (Build.VERSION.SDK_INT >= 33 && context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED)
            permission.launch(Manifest.permission.POST_NOTIFICATIONS)
        else choose()
    }) { Text(if (item.reminder == 0L) "Remind me" else "Cancel reminder") }
}
