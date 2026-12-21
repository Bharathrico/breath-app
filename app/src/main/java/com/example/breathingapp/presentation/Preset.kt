package com.example.breathingapp.presentation

import android.content.Context

enum class Phase { Inhale, HoldIn, Exhale, HoldOut }

/** A breathing pattern. All phase lengths are in seconds. A session runs until the user ends it. */
data class Preset(
    val id: String,
    val name: String,
    val inhale: Int,
    val holdIn: Int,
    val exhale: Int,
    val holdOut: Int,
    val builtIn: Boolean = false,
) {
    /** Inhale, hold, exhale, e.g. "4-7-8". */
    val pattern: String get() = "$inhale-$holdIn-$exhale"

    /** The phases of one breath cycle, skipping holds set to 0. */
    val steps: List<Pair<Phase, Int>>
        get() = listOf(
            Phase.Inhale to inhale,
            Phase.HoldIn to holdIn,
            Phase.Exhale to exhale,
            Phase.HoldOut to holdOut,
        ).filter { it.second > 0 }
}

val BuiltInPresets = listOf(
    Preset("box", "Box breathing", 4, 4, 4, 4, builtIn = true),
    Preset("478", "4-7-8 breathing", 4, 7, 8, 0, builtIn = true),
)

/** Saves user-created presets in SharedPreferences, one per line. */
class PresetStore(context: Context) {
    private val prefs = context.applicationContext
        .getSharedPreferences("presets", Context.MODE_PRIVATE)

    fun load(): List<Preset> =
        prefs.getString(KEY_PRESETS, "").orEmpty().lineSequence().mapNotNull(::decode).toList()

    fun save(presets: List<Preset>) {
        prefs.edit().putString(KEY_PRESETS, presets.joinToString("\n", transform = ::encode)).apply()
    }

    /** The preset last started; the watch-face complication launches this one. */
    var lastUsedId: String
        get() = prefs.getString(KEY_LAST_USED, BuiltInPresets.first().id).orEmpty()
        set(value) = prefs.edit().putString(KEY_LAST_USED, value).apply()

    private fun encode(p: Preset) =
        listOf(p.id, p.name, p.inhale, p.holdIn, p.exhale, p.holdOut).joinToString("|")

    // Presets saved by older versions carry a trailing session length, which is ignored.
    private fun decode(line: String): Preset? {
        val f = line.split("|")
        if (f.size < 6) return null
        val n = f.subList(2, 6).map { it.toIntOrNull() ?: return null }
        return Preset(f[0], f[1], n[0], n[1], n[2], n[3])
    }

    private companion object {
        const val KEY_PRESETS = "custom"
        const val KEY_LAST_USED = "last_used"
    }
}
