package com.example.breathingapp.heartrate

import android.content.Context

/** User choices for the high-heart-rate prompt, saved on the watch. */
class HeartRateSettings(context: Context) {
    private val prefs = context.applicationContext
        .getSharedPreferences("heart_rate", Context.MODE_PRIVATE)

    var enabled: Boolean
        get() = prefs.getBoolean(KEY_ENABLED, false)
        set(value) = prefs.edit().putBoolean(KEY_ENABLED, value).apply()

    /** Average resting-sample heart rate (bpm) at or above which we prompt. */
    var thresholdBpm: Int
        get() = prefs.getInt(KEY_THRESHOLD, DEFAULT_THRESHOLD)
        set(value) = prefs.edit().putInt(KEY_THRESHOLD, value.coerceIn(MIN_THRESHOLD, MAX_THRESHOLD)).apply()

    /** Wall-clock time of the last prompt, used to avoid nagging. */
    var lastPromptAt: Long
        get() = prefs.getLong(KEY_LAST_PROMPT, 0L)
        set(value) = prefs.edit().putLong(KEY_LAST_PROMPT, value).apply()

    companion object {
        const val DEFAULT_THRESHOLD = 100
        const val MIN_THRESHOLD = 60
        const val MAX_THRESHOLD = 180
        const val STEP = 5

        private const val KEY_ENABLED = "enabled"
        private const val KEY_THRESHOLD = "threshold"
        private const val KEY_LAST_PROMPT = "last_prompt"
    }
}
