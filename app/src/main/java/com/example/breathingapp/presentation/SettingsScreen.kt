package com.example.breathingapp.presentation

import android.Manifest
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.OutlinedButton
import androidx.wear.compose.material3.Text
import com.example.breathingapp.R
import com.example.breathingapp.heartrate.BreathingPrompt
import com.example.breathingapp.heartrate.HeartRateMonitorService
import com.example.breathingapp.heartrate.HeartRateSettings
import com.example.breathingapp.heartrate.NotificationSettings

/** All app settings on one page: the heart-rate alert and how its notification behaves. */
@Composable
fun SettingsScreen(onBack: () -> Unit) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val heartRate = remember { HeartRateSettings(context) }
    val notifications = remember { NotificationSettings(context) }
    var alertOn by remember { mutableStateOf(heartRate.enabled) }
    var threshold by remember { mutableIntStateOf(heartRate.thresholdBpm) }
    var vibrate by remember { mutableStateOf(notifications.vibrate) }
    var sound by remember { mutableStateOf(notifications.sound) }
    var haptics by remember { mutableStateOf(notifications.sessionHaptics) }
    var sessionSounds by remember { mutableStateOf(notifications.sessionSounds) }

    fun turnAlertOn() {
        heartRate.enabled = true
        alertOn = true
        HeartRateMonitorService.start(context)
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted -> if (granted) turnAlertOn() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(top = 32.dp, bottom = 32.dp, start = ScreenSidePadding, end = ScreenSidePadding),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(stringResource(R.string.settings_title), style = MaterialTheme.typography.titleMedium)

        SectionHeader(R.string.settings_heart_rate)
        ToggleButton(R.string.hr_alert, alertOn) {
            when {
                alertOn -> {
                    heartRate.enabled = false
                    alertOn = false
                    HeartRateMonitorService.stop(context)
                }

                HeartRateMonitorService.hasPermission(context) -> turnAlertOn()
                else -> permissionLauncher.launch(Manifest.permission.BODY_SENSORS)
            }
        }
        Text(
            text = stringResource(R.string.hr_threshold, threshold),
            style = MaterialTheme.typography.titleSmall,
        )
        // Round minus and plus buttons with centred icons.
        Row(
            horizontalArrangement = Arrangement.spacedBy(24.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RoundIconButton(
                iconRes = R.drawable.ic_remove,
                onClick = {
                    threshold -= HeartRateSettings.STEP
                    heartRate.thresholdBpm = threshold
                },
                enabled = threshold - HeartRateSettings.STEP >= HeartRateSettings.MIN_THRESHOLD,
            )
            RoundIconButton(
                iconRes = R.drawable.ic_add,
                onClick = {
                    threshold += HeartRateSettings.STEP
                    heartRate.thresholdBpm = threshold
                },
                enabled = threshold + HeartRateSettings.STEP <= HeartRateSettings.MAX_THRESHOLD,
            )
        }

        SectionHeader(R.string.settings_notifications)
        ToggleButton(R.string.settings_vibration, vibrate) {
            vibrate = !vibrate
            notifications.vibrate = vibrate
        }
        ToggleButton(R.string.settings_sound, sound) {
            sound = !sound
            notifications.sound = sound
        }
        Button(
            onClick = { BreathingPrompt.show(context, bpm = null) },
            modifier = Modifier.fillMaxWidth(),
        ) { Text(stringResource(R.string.hr_test)) }

        SectionHeader(R.string.settings_session)
        ToggleButton(R.string.settings_haptics, haptics) {
            haptics = !haptics
            notifications.sessionHaptics = haptics
        }
        ToggleButton(R.string.settings_session_sounds, sessionSounds) {
            sessionSounds = !sessionSounds
            notifications.sessionSounds = sessionSounds
        }

        Text(
            text = stringResource(R.string.hr_info),
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(top = 4.dp),
        )
    }
}

@Composable
private fun SectionHeader(labelRes: Int) {
    Text(
        text = stringResource(labelRes),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.secondary,
        modifier = Modifier.padding(top = 8.dp),
    )
}

@Composable
private fun ToggleButton(labelRes: Int, checked: Boolean, onToggle: () -> Unit) {
    val label: @Composable RowScope.() -> Unit = { Text(stringResource(labelRes), maxLines = 1) }
    val secondary: @Composable RowScope.() -> Unit = {
        Text(stringResource(if (checked) R.string.hr_state_on else R.string.hr_state_off))
    }
    // Filled when on, outlined when off.
    if (checked) {
        Button(
            onClick = onToggle,
            modifier = Modifier.fillMaxWidth(),
            label = label,
            secondaryLabel = secondary,
        )
    } else {
        OutlinedButton(
            onClick = onToggle,
            modifier = Modifier.fillMaxWidth(),
            label = label,
            secondaryLabel = secondary,
        )
    }
}
