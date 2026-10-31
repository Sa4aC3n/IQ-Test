package com.example.util

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R

object DailyNotificationHelper {

    const val CHANNEL_ID = "daily_challenge_reminder_channel"
    const val CHANNEL_NAME = "تذكير التحدي اليومي"
    const val NOTIFICATION_ID = 2026
    const val EXTRA_OPEN_DAILY_CHALLENGE = "extra_open_daily_challenge"

    fun getNotificationSoundUri(context: Context): Uri {
        return Uri.parse("${ContentResolver.SCHEME_ANDROID_RESOURCE}://${context.packageName}/${R.raw.daily_challenge_reminder}")
    }

    fun createNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val soundUri = getNotificationSoundUri(context)
            val audioAttributes = AudioAttributes.Builder()
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                .build()

            val channel = NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "إشعارات تذكيرية يومية لتحدي الذكاء مع النغمة المميزة"
                enableLights(true)
                enableVibration(true)
                setSound(soundUri, audioAttributes)
            }

            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }

    fun showDailyReminderNotification(context: Context) {
        createNotificationChannel(context)

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_DAILY_CHALLENGE, true)
        }

        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val soundUri = getNotificationSoundUri(context)

        val encouragingMessages = listOf(
            "عقلك بانتظارك! 🧠 حل تحدي اليوم في دقيقتين فقط وحافظ على سلسلة أيامك المتواصلة 🔥",
            "لا تفوّت نقاط اليوم! ⭐ أسئلة جديدة وممتعة بانتظارك لتنشيط ذكائك ورفع مستواك 🚀",
            "دقائق قليلة من التفكير تصنع فارقاً كبيراً! 💡 ابدأ تحدي اليوم واكسب 100 نقطة إضافية 🏆",
            "سلسلة انتصاراتك في خطر! 🔥 افتح التطبيق الآن وأكمل تحدي اليوم بذكاء وسرعة ✨"
        )
        val selectedMessage = encouragingMessages.random()

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("🎯 حان وقت تحدي اليوم الذكي!")
            .setContentText(selectedMessage)
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText("$selectedMessage\n\nاضغط هنا لبدء التحدي مباشرة!")
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .setSound(soundUri)
            .setVibrate(longArrayOf(0, 200, 100, 300))
            .addAction(
                R.drawable.ic_launcher_foreground,
                "ابدأ التحدي الآن ✨",
                pendingIntent
            )
            .build()

        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.notify(NOTIFICATION_ID, notification)
    }

    fun playPreviewSound(context: Context) {
        try {
            val mediaPlayer: MediaPlayer? = MediaPlayer.create(context, R.raw.daily_challenge_reminder)
            mediaPlayer?.setOnCompletionListener { mp: MediaPlayer ->
                try {
                    mp.release()
                } catch (_: Exception) { }
            }
            mediaPlayer?.start()
        } catch (_: Exception) { }
    }
}
