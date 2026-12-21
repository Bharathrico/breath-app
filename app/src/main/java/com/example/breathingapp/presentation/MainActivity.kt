package com.example.breathingapp.presentation

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.wear.compose.material3.AppScaffold
import androidx.wear.compose.ui.tooling.preview.WearPreviewDevices
import com.example.breathingapp.R
import com.example.breathingapp.complication.QuickStartComplicationService
import com.example.breathingapp.heartrate.HeartRateMonitorService
import com.example.breathingapp.heartrate.HeartRateSettings
import com.example.breathingapp.presentation.theme.BreathingappTheme
import com.example.breathingapp.tile.BreathingTileService

private const val SCREEN_LIST = "list"
private const val SCREEN_SETTINGS = "settings"
private const val SCREEN_EDIT = "edit"
private const val SCREEN_SESSION_PREFIX = "session:"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Make sure monitoring is running if it is on (it stops when the app is updated).
        if (HeartRateSettings(this).enabled && HeartRateMonitorService.hasPermission(this)) {
            HeartRateMonitorService.start(this)
        }
        // Keep the watch-face complication's pattern text current (e.g. after an app update).
        QuickStartComplicationService.requestUpdate(this)
        // Opened from the complication or the heart-rate prompt: jump straight into a session.
        val startPresetId = intent.getStringExtra(EXTRA_PRESET_ID)
        setContent { WearApp(startPresetId) }
    }

    companion object {
        const val EXTRA_PRESET_ID = "preset_id"
    }
}

@Composable
fun WearApp(startPresetId: String? = null) {
    BreathingappTheme {
        AppScaffold {
            val context = LocalContext.current
            val store = remember { PresetStore(context) }
            var custom by remember { mutableStateOf(store.load()) }
            var screen by rememberSaveable {
                mutableStateOf(startPresetId?.let { SCREEN_SESSION_PREFIX + it } ?: SCREEN_LIST)
            }

            val allPresets = BuiltInPresets + custom
            val sessionPreset = screen
                .takeIf { it.startsWith(SCREEN_SESSION_PREFIX) }
                ?.removePrefix(SCREEN_SESSION_PREFIX)
                ?.let { id -> allPresets.firstOrNull { it.id == id } }

            when {
                sessionPreset != null -> SessionScreen(
                    preset = sessionPreset,
                    onExit = { screen = SCREEN_LIST },
                )

                screen == SCREEN_EDIT -> PresetEditorScreen(
                    // Lowest "Custom N" not in use, so deleting a preset frees its number again.
                    defaultName = stringResource(
                        R.string.custom_name,
                        generateSequence(1) { it + 1 }.first { n ->
                            custom.none { it.name == stringResource(R.string.custom_name, n) }
                        },
                    ),
                    onSave = { preset ->
                        custom = custom + preset
                        store.save(custom)
                        BreathingTileService.requestUpdate(context)
                        screen = SCREEN_LIST
                    },
                    onCancel = { screen = SCREEN_LIST },
                )

                screen == SCREEN_SETTINGS -> SettingsScreen(
                    onBack = { screen = SCREEN_LIST },
                )

                else -> PresetListScreen(
                    presets = allPresets,
                    onSelect = {
                        store.lastUsedId = it.id
                        QuickStartComplicationService.requestUpdate(context)
                        screen = SCREEN_SESSION_PREFIX + it.id
                    },
                    onDelete = { preset ->
                        custom = custom - preset
                        store.save(custom)
                        BreathingTileService.requestUpdate(context)
                    },
                    onAdd = { screen = SCREEN_EDIT },
                    onOpenSettings = { screen = SCREEN_SETTINGS },
                )
            }
        }
    }
}

@WearPreviewDevices
@Composable
private fun DefaultPreview() {
    WearApp()
}
