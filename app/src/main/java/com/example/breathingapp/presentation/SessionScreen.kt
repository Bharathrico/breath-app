package com.example.breathingapp.presentation

import android.media.AudioAttributes
import android.media.SoundPool
import java.util.concurrent.atomic.AtomicInteger
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.compose.ui.platform.LocalContext
import com.example.breathingapp.heartrate.NotificationSettings
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.LinearEasing
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.util.lerp
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
import com.example.breathingapp.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull

/** Circle size when fully exhaled, as a fraction of its inhaled size. */
private const val MIN_SCALE = 0.5f

private fun Phase.labelRes() = when (this) {
    Phase.Inhale -> R.string.inhale
    Phase.Exhale -> R.string.exhale
    Phase.HoldIn, Phase.HoldOut -> R.string.hold
}

/** One long pulse to breathe in, two short ones to breathe out. Holds stay quiet. */
private fun buzz(vibrator: Vibrator?, phase: Phase) {
    val effect = when (phase) {
        Phase.Inhale -> VibrationEffect.createOneShot(250, VibrationEffect.DEFAULT_AMPLITUDE)
        Phase.Exhale -> VibrationEffect.createWaveform(longArrayOf(0, 100, 100, 100), -1)
        else -> return
    }
    vibrator?.vibrate(effect)
}

@Composable
fun SessionScreen(preset: Preset, onExit: () -> Unit) {
    BackHandler(onBack = onExit)

    // 0f = fully exhaled, 1f = fully inhaled.
    val progress = remember { Animatable(0f) }
    var phase by remember { mutableStateOf(Phase.Inhale) }

    val context = LocalContext.current
    val vibrator = remember { context.getSystemService(Vibrator::class.java) }
    val haptics = remember { NotificationSettings(context).sessionHaptics }
    val sounds = remember { NotificationSettings(context).sessionSounds }

    // Slide whistle up to breathe in, down to breathe out.
    val soundPool = remember {
        SoundPool.Builder()
            .setMaxStreams(1)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build(),
            )
            .build()
    }
    // Loading is asynchronous: playing before it finishes is silently dropped.
    val loaded = remember { AtomicInteger(0) }
    remember { soundPool.setOnLoadCompleteListener { _, _, status -> if (status == 0) loaded.incrementAndGet() } }
    val whistleUp = remember { soundPool.load(context, R.raw.whistle_up, 1) }
    val whistleDown = remember { soundPool.load(context, R.raw.whistle_down, 1) }
    DisposableEffect(soundPool) { onDispose { soundPool.release() } }

    // 0f..1f = how far the dot is around the ring; one lap per breathing cycle.
    val orbit = remember { Animatable(0f) }

    LaunchedEffect(preset) {
        if (sounds) withTimeoutOrNull(2_000) { while (loaded.get() < 2) delay(20) }
        val cycleSeconds = preset.steps.sumOf { it.second }.coerceAtLeast(1)
        while (true) {
            var elapsed = 0
            for ((step, seconds) in preset.steps) {
                phase = step
                if (haptics) buzz(vibrator, step)
                if (sounds) {
                    when (step) {
                        Phase.Inhale -> soundPool.play(whistleUp, 1f, 1f, 1, 0, 1f)
                        Phase.Exhale -> soundPool.play(whistleDown, 1f, 1f, 1, 0, 1f)
                        else -> Unit
                    }
                }
                val from = elapsed / cycleSeconds.toFloat()
                val to = (elapsed + seconds) / cycleSeconds.toFloat()
                elapsed += seconds
                orbit.snapTo(from)
                val duration = seconds * 1_000
                coroutineScope {
                    launch { orbit.animateTo(to, tween(duration, easing = LinearEasing)) }
                    when (step) {
                        Phase.Inhale -> progress.animateTo(1f, tween(duration, easing = FastOutSlowInEasing))
                        Phase.Exhale -> progress.animateTo(0f, tween(duration, easing = FastOutSlowInEasing))
                        Phase.HoldIn, Phase.HoldOut -> delay(duration.toLong())
                    }
                }
            }
        }
    }

    // Keep the display on only while a session is running.
    val view = LocalView.current
    DisposableEffect(view) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }

    val ringColor = Color(0xFF3F5FA8)
    val dotColor = Color(0xFFA8D4FF)
    Box(
        modifier = Modifier.fillMaxSize().clickable(onClick = onExit),
        contentAlignment = Alignment.Center,
    ) {
        // Everything is drawn in one pass that only reads the animation values while drawing,
        // so animating costs no recomposition or layout. The ring grows on inhale, shrinks on
        // exhale, and the dot travels once around it per breathing cycle.
        Box(
            modifier = Modifier
                .fillMaxWidth(0.8f)
                .aspectRatio(1f)
                .drawBehind {
                    val stroke = 5.dp.toPx()
                    val dotRadius = 7.dp.toPx()
                    val radius = size.minDimension / 2f * lerp(MIN_SCALE, 1f, progress.value) - stroke / 2f
                    drawCircle(ringColor, radius, center, style = Stroke(stroke))
                    val angle = (-90f + orbit.value * 360f) * (PI.toFloat() / 180f)
                    drawCircle(
                        dotColor,
                        dotRadius,
                        Offset(center.x + radius * cos(angle), center.y + radius * sin(angle)),
                    )
                },
        )
        Text(stringResource(phase.labelRes()), style = MaterialTheme.typography.titleLarge)
    }
}
