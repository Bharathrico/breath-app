package com.example.breathingapp.heartrate

import android.Manifest
import android.app.AlarmManager
import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.util.Log
import androidx.core.content.ContextCompat
import com.example.breathingapp.R
import kotlin.math.sqrt

/**
 * Wakes up every few minutes, listens to the heart-rate sensor for a short window, and shows
 * the breathing prompt if the average is high while the wearer is sitting still.
 *
 * Sampling in short windows (instead of listening all day) keeps battery use reasonable.
 */
class HeartRateMonitorService : Service(), SensorEventListener {

    private val handler = Handler(Looper.getMainLooper())
    private lateinit var settings: HeartRateSettings
    private lateinit var sensorManager: SensorManager
    private var wakeLock: PowerManager.WakeLock? = null
    private var sampling = false

    private val heartRates = mutableListOf<Float>()

    // Running mean/variance of acceleration magnitude, to tell "still" from "moving".
    private var accelCount = 0
    private var accelMean = 0.0
    private var accelM2 = 0.0

    override fun onCreate() {
        super.onCreate()
        settings = HeartRateSettings(this)
        sensorManager = getSystemService(SensorManager::class.java)
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        BreathingPrompt.createChannels(this)
        // The "health" type is taken from the manifest on newer Android versions.
        startForeground(FOREGROUND_ID, foregroundNotification())

        val hasPermission = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.BODY_SENSORS,
        ) == PackageManager.PERMISSION_GRANTED
        val heartRateSensor = sensorManager.getDefaultSensor(Sensor.TYPE_HEART_RATE)
        if (!settings.enabled || !hasPermission || heartRateSensor == null) {
            Log.w(TAG, "Not monitoring: enabled=${settings.enabled} permission=$hasPermission sensor=${heartRateSensor != null}")
            stopSelf()
            return START_NOT_STICKY
        }

        startSample(heartRateSensor)
        return START_STICKY
    }

    private fun startSample(heartRateSensor: Sensor) {
        if (sampling) return
        sampling = true
        heartRates.clear()
        accelCount = 0
        accelMean = 0.0
        accelM2 = 0.0

        wakeLock = getSystemService(PowerManager::class.java)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "breathingapp:hr-sample")
            .apply { acquire(SAMPLE_MS + 15_000L) }

        sensorManager.registerListener(this, heartRateSensor, SensorManager.SENSOR_DELAY_NORMAL)
        sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL)
        }
        handler.postDelayed(::finishSample, SAMPLE_MS)
    }

    private fun finishSample() {
        sensorManager.unregisterListener(this)
        sampling = false

        val readings = heartRates.toList()
        val average = if (readings.isNotEmpty()) readings.average() else 0.0
        val moving = accelCount > 10 && sqrt(accelM2 / accelCount) > MOVING_STD
        Log.i(TAG, "sample: n=${readings.size} avg=${"%.0f".format(average)} moving=$moving threshold=${settings.thresholdBpm}")

        val now = System.currentTimeMillis()
        val high = readings.size >= MIN_READINGS && average >= settings.thresholdBpm
        val cooledDown = now - settings.lastPromptAt >= COOLDOWN_MS
        if (high && !moving && cooledDown) {
            settings.lastPromptAt = now
            BreathingPrompt.show(this, average.toInt())
        }

        wakeLock?.takeIf { it.isHeld }?.release()
        wakeLock = null
        scheduleNextSample()
    }

    private fun scheduleNextSample() {
        val alarms = getSystemService(AlarmManager::class.java)
        alarms.setAndAllowWhileIdle(
            AlarmManager.ELAPSED_REALTIME_WAKEUP,
            SystemClock.elapsedRealtime() + INTERVAL_MS,
            samplePendingIntent(this),
        )
    }

    override fun onSensorChanged(event: SensorEvent) {
        when (event.sensor.type) {
            Sensor.TYPE_HEART_RATE -> {
                // Ignore readings the sensor itself says are unreliable (e.g. no skin contact).
                if (event.values[0] > 0f && event.accuracy > SensorManager.SENSOR_STATUS_UNRELIABLE) {
                    heartRates += event.values[0]
                }
            }

            Sensor.TYPE_ACCELEROMETER -> {
                val (x, y, z) = event.values
                val magnitude = sqrt((x * x + y * y + z * z).toDouble())
                accelCount++
                val delta = magnitude - accelMean
                accelMean += delta / accelCount
                accelM2 += delta * (magnitude - accelMean)
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        sensorManager.unregisterListener(this)
        wakeLock?.takeIf { it.isHeld }?.release()
        // Stopping the monitor also cancels the pending wake-up.
        getSystemService(AlarmManager::class.java).cancel(samplePendingIntent(this))
        super.onDestroy()
    }

    private fun foregroundNotification(): Notification =
        Notification.Builder(this, BreathingPrompt.CHANNEL_MONITOR)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(getString(R.string.monitor_title))
            .setContentIntent(BreathingPrompt.openAppIntent(this, startSession = false, requestCode = 0))
            .setOngoing(true)
            .build()

    companion object {
        private const val TAG = "HeartRateMonitor"
        private const val FOREGROUND_ID = 2000

        /** How long to listen each time, how often, and how long to wait between prompts. */
        private const val SAMPLE_MS = 30_000L
        private const val INTERVAL_MS = 5 * 60_000L
        private const val COOLDOWN_MS = 30 * 60_000L

        private const val MIN_READINGS = 3
        private const val MOVING_STD = 1.5 // m/s²; sitting still is well below this

        private fun serviceIntent(context: Context) = Intent(context, HeartRateMonitorService::class.java)

        private fun samplePendingIntent(context: Context): PendingIntent =
            PendingIntent.getForegroundService(
                context,
                0,
                serviceIntent(context),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )

        fun hasPermission(context: Context): Boolean =
            ContextCompat.checkSelfPermission(context, Manifest.permission.BODY_SENSORS) ==
                PackageManager.PERMISSION_GRANTED

        fun start(context: Context) {
            ContextCompat.startForegroundService(context, serviceIntent(context))
        }

        fun stop(context: Context) {
            context.stopService(serviceIntent(context))
        }
    }
}
