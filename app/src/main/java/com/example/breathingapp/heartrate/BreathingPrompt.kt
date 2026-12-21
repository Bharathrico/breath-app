package com.example.breathingapp.heartrate

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Icon
import com.example.breathingapp.R
import com.example.breathingapp.presentation.MainActivity
import com.example.breathingapp.presentation.PresetStore

/** The "time to breathe?" notification. Tapping it starts the last-used preset. */
object BreathingPrompt {
    const val CHANNEL_MONITOR = "heart_rate_monitor"
    private const val LEGACY_CHANNEL_PROMPT = "breathing_prompt"
    private const val PROMPT_ID = 2001

    /**
     * Android fixes a channel's sound and vibration once it is created, so there is one
     * channel per vibration/sound combination and the settings choose which one to use.
     */
    private fun promptChannelId(settings: NotificationSettings) =
        "breathing_prompt_v${if (settings.vibrate) 1 else 0}_s${if (settings.sound) 1 else 0}"

    fun createChannels(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.deleteNotificationChannel(LEGACY_CHANNEL_PROMPT)
        val settings = NotificationSettings(context)
        manager.createNotificationChannel(
            NotificationChannel(
                promptChannelId(settings),
                context.getString(R.string.channel_prompt),
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                enableVibration(settings.vibrate)
                if (settings.vibrate) vibrationPattern = longArrayOf(0, 250, 150, 250)
                if (!settings.sound) setSound(null, null)
            },
        )
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_MONITOR,
                context.getString(R.string.channel_monitor),
                NotificationManager.IMPORTANCE_LOW,
            ),
        )
    }

    /**
     * Opens the app from a notification. When [startSession] is true it starts [presetId],
     * or the last-used preset if none is given.
     */
    fun openAppIntent(
        context: Context,
        startSession: Boolean,
        requestCode: Int,
        presetId: String? = null,
    ): PendingIntent {
        val intent = Intent(context, MainActivity::class.java)
        if (startSession) {
            intent.putExtra(MainActivity.EXTRA_PRESET_ID, presetId ?: PresetStore(context).lastUsedId)
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }

    /** Shows the prompt. [bpm] is null for the test alert. */
    fun show(context: Context, bpm: Int?) {
        createChannels(context)
        // The test alert always opens the 4-7-8 session; real alerts open the last-used preset.
        val start = openAppIntent(
            context,
            startSession = true,
            requestCode = 1,
            presetId = if (bpm == null) "478" else null,
        )
        val text = if (bpm != null) {
            context.getString(R.string.prompt_text_bpm, bpm)
        } else {
            context.getString(R.string.prompt_text_test)
        }
        val notification = Notification.Builder(context, promptChannelId(NotificationSettings(context)))
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(context.getString(R.string.prompt_title))
            .setContentText(text)
            .setCategory(Notification.CATEGORY_REMINDER)
            .setContentIntent(start)
            .setAutoCancel(true)
            .addAction(
                Notification.Action.Builder(
                    Icon.createWithResource(context, R.drawable.ic_launcher_foreground),
                    context.getString(R.string.prompt_action),
                    start,
                ).build(),
            )
            .build()
        context.getSystemService(NotificationManager::class.java).notify(PROMPT_ID, notification)
    }
}
