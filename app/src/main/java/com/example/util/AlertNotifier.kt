package com.example.util

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.RingtoneManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

object AlertNotifier {
    const val CHANNEL_ORDERS = "dream_city_orders_v2"
    const val CHANNEL_MESSAGES = "dream_city_messages_v2"

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        val audioAttrs = AudioAttributes.Builder()
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
            .build()

        val ordersChannel = NotificationChannel(
            CHANNEL_ORDERS,
            "تنبيهات الطلبات",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "إشعارات صوتية عند وصول طلب جديد أو تحديث حالة التوصيل"
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 220, 110, 260)
            setSound(soundUri, audioAttrs)
        }

        val messagesChannel = NotificationChannel(
            CHANNEL_MESSAGES,
            "رسائل المحاسب والسائق",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "إشعارات الرسائل المباشرة بين الزبون والمحاسب والسائق"
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 140, 80, 140)
            setSound(soundUri, audioAttrs)
        }

        nm.createNotificationChannel(ordersChannel)
        nm.createNotificationChannel(messagesChannel)
    }

    @SuppressLint("MissingPermission")
    fun playSoundAndVibrate(context: Context, urgent: Boolean = true) {
        // Sound via Ringtone with ToneGenerator fallback
        runCatching {
            val uri = RingtoneManager.getDefaultUri(
                if (urgent) RingtoneManager.TYPE_NOTIFICATION else RingtoneManager.TYPE_NOTIFICATION
            )
            val ringtone = RingtoneManager.getRingtone(context.applicationContext, uri)
            if (ringtone != null) {
                ringtone.play()
            } else {
                playFallbackTone(urgent)
            }
        }.onFailure {
            playFallbackTone(urgent)
        }

        // Haptic vibration
        runCatching {
            val pattern = if (urgent) longArrayOf(0, 240, 100, 260) else longArrayOf(0, 130, 80, 130)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator?.vibrate(VibrationEffect.createWaveform(pattern, -1))
            } else {
                @Suppress("DEPRECATION")
                val v = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    v?.vibrate(VibrationEffect.createWaveform(pattern, -1))
                } else {
                    @Suppress("DEPRECATION")
                    v?.vibrate(if (urgent) 300 else 150)
                }
            }
        }
    }

    private fun playFallbackTone(urgent: Boolean) {
        CoroutineScope(Dispatchers.IO).launch {
            runCatching {
                val tg = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 90)
                tg.startTone(if (urgent) ToneGenerator.TONE_PROP_BEEP2 else ToneGenerator.TONE_PROP_ACK, 240)
                delay(320)
                tg.release()
            }
        }
    }

    @SuppressLint("MissingPermission")
    fun postNotification(
        context: Context,
        notificationId: Int,
        title: String,
        body: String,
        isMessage: Boolean = false,
        openStaffApp: Boolean = false,
        openAdminApp: Boolean = false,
        soundEnabled: Boolean = true
    ) {
        ensureChannels(context)
        if (soundEnabled) {
            playSoundAndVibrate(context, urgent = !isMessage)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val intent = (context.packageManager.getLaunchIntentForPackage(context.packageName)
            ?: resolveActivityIntent(
                context,
                when {
                    openAdminApp -> "com.example.AdminActivity"
                    openStaffApp -> "com.example.StaffActivity"
                    else -> "com.example.MainActivity"
                }
            )
            ?: Intent()).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pi = PendingIntent.getActivity(
            context,
            notificationId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val smallIcon = if (context.applicationInfo.icon != 0) {
            context.applicationInfo.icon
        } else {
            R.mipmap.ic_launcher
        }

        val notification = NotificationCompat.Builder(
            context,
            if (isMessage) CHANNEL_MESSAGES else CHANNEL_ORDERS
        )
            .setSmallIcon(smallIcon)
            .setColor(0xFFF2A93B.toInt())
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
        }
    }

    private fun resolveActivityIntent(context: Context, className: String): Intent? {
        return runCatching {
            val clazz = Class.forName(className)
            Intent(context, clazz)
        }.getOrNull()
    }
}
