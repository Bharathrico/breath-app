package com.example.breathingapp.heartrate

import android.content.Context

/** How the "time to breathe?" prompt alerts the wearer. */
class NotificationSettings(context: Context) {
    private val prefs = context.applicationContext
        .getSharedPreferences("notifications", Context.MODE_PRIVATE)

    var vibrate: Boolean
        get() = prefs.getBoolean(KEY_VIBRATE, true)
        set(value) = prefs.edit().putBoolean(KEY_VIBRATE, value).apply()

    var sound: Boolean
        get() = prefs.getBoolean(KEY_SOUND, false)
        set(value) = prefs.edit().putBoolean(KEY_SOUND, value).apply()

    /** Haptic pulses at the start of each inhale and exhale during a session. */
    var sessionHaptics: Boolean
        get() = prefs.getBoolean(KEY_HAPTICS, true)
        set(value) = prefs.edit().putBoolean(KEY_HAPTICS, value).apply()

    /** Slide whistle at the start of each inhale and exhale during a session. */
    var sessionSounds: Boolean
        get() = prefs.getBoolean(KEY_SESSION_SOUNDS, true)
        set(value) = prefs.edit().putBoolean(KEY_SESSION_SOUNDS, value).apply()

    private companion object {
        const val KEY_SESSION_SOUNDS = "session_sounds"
        const val KEY_HAPTICS = "session_haptics"
        const val KEY_VIBRATE = "vibrate"
        const val KEY_SOUND = "sound"
    }
}
