package com.example.breathingapp.complication

import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import androidx.wear.watchface.complications.data.ComplicationData
import androidx.wear.watchface.complications.data.ComplicationType
import androidx.wear.watchface.complications.data.PlainComplicationText
import androidx.wear.watchface.complications.data.ShortTextComplicationData
import androidx.wear.watchface.complications.datasource.ComplicationDataSourceUpdateRequester
import androidx.wear.watchface.complications.datasource.ComplicationRequest
import androidx.wear.watchface.complications.datasource.SuspendingComplicationDataSourceService
import com.example.breathingapp.R
import com.example.breathingapp.presentation.BuiltInPresets
import com.example.breathingapp.presentation.MainActivity
import com.example.breathingapp.presentation.Preset
import com.example.breathingapp.presentation.PresetStore

/** A watch-face shortcut that starts the last-used breathing preset with one tap. */
class QuickStartComplicationService : SuspendingComplicationDataSourceService() {

    override fun getPreviewData(type: ComplicationType): ComplicationData? =
        if (type == ComplicationType.SHORT_TEXT) complication(BuiltInPresets.first()) else null

    override suspend fun onComplicationRequest(request: ComplicationRequest): ComplicationData? {
        if (request.complicationType != ComplicationType.SHORT_TEXT) return null
        val store = PresetStore(this)
        val preset = (BuiltInPresets + store.load()).firstOrNull { it.id == store.lastUsedId }
            ?: BuiltInPresets.first()
        return complication(preset)
    }

    private fun complication(preset: Preset): ComplicationData {
        val launch = Intent(this, MainActivity::class.java)
            .putExtra(MainActivity.EXTRA_PRESET_ID, preset.id)
        val tapAction = PendingIntent.getActivity(
            this,
            preset.id.hashCode(),
            launch,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        return ShortTextComplicationData.Builder(
            text = PlainComplicationText.Builder(getString(R.string.complication_text)).build(),
            contentDescription = PlainComplicationText.Builder(
                getString(R.string.complication_description, preset.name),
            ).build(),
        )
            .setTitle(PlainComplicationText.Builder(preset.pattern).build())
            .setTapAction(tapAction)
            .build()
    }

    companion object {
        /** Refreshes any watch face showing this complication, e.g. after a new preset is started. */
        fun requestUpdate(context: Context) {
            ComplicationDataSourceUpdateRequester
                .create(context, ComponentName(context, QuickStartComplicationService::class.java))
                .requestUpdateAll()
        }
    }
}
