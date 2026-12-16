package com.dailemoji
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import java.time.LocalDateTime

object DailyNotification {
    fun enabled(c: Context)=Preferences.prefs(c).getBoolean("notifications",false)
    fun sendIfDue(c: Context) {
        if(!enabled(c)) return
        val manager=c.getSystemService(NotificationManager::class.java)
        if(!manager.areNotificationsEnabled()) return
        if(Build.VERSION.SDK_INT>=33 && c.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)!=android.content.pm.PackageManager.PERMISSION_GRANTED) return
        val day=DailyRules.day(LocalDateTime.now(),Preferences.hour(c)).toString()
        val p=Preferences.prefs(c)
        if(p.getString("notificationDay","")==day) return
        val e=EmojiRepository.today(c)
        val english=Preferences.english(c)
        manager.createNotificationChannel(NotificationChannel("daily_emoji","DailyMoji",NotificationManager.IMPORTANCE_DEFAULT))
        val intent=PendingIntent.getActivity(c,0,Intent(c,MainActivity::class.java),PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        manager.notify(101,Notification.Builder(c,"daily_emoji").setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(e.symbol+" "+e.title(english)).setContentText(e.description(english)).setStyle(Notification.BigTextStyle().bigText(e.description(english)))
            .setContentIntent(intent).setAutoCancel(true).build())
        p.edit().putString("notificationDay",day).apply()
    }
}
