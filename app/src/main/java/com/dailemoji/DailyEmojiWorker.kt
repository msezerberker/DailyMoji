package com.dailemoji
import android.content.Context
import androidx.glance.appwidget.updateAll
import androidx.work.*
import java.util.concurrent.TimeUnit

class DailyEmojiWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val ids = androidx.glance.appwidget.GlanceAppWidgetManager(applicationContext).getGlanceIds(DailyMojiWidget::class.java)
        if (ids.isNotEmpty()) {
            WidgetPreferences.publish(applicationContext)
            DailyMojiWidget().updateAll(applicationContext)
        }
        DailyNotification.sendIfDue(applicationContext)
        return Result.success()
    }
    companion object {
        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<DailyEmojiWorker>(15, TimeUnit.MINUTES).build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork("daily-moji-refresh", ExistingPeriodicWorkPolicy.UPDATE, request)
        }
    }
}
