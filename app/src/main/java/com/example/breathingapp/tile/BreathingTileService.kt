package com.example.breathingapp.tile

import android.content.Context
import androidx.wear.protolayout.ActionBuilders
import androidx.wear.protolayout.ColorBuilders.argb
import androidx.wear.protolayout.DimensionBuilders.dp
import androidx.wear.protolayout.DimensionBuilders.expand
import androidx.wear.protolayout.DimensionBuilders.sp
import androidx.wear.protolayout.LayoutElementBuilders
import androidx.wear.protolayout.LayoutElementBuilders.LayoutElement
import androidx.wear.protolayout.ModifiersBuilders
import androidx.wear.protolayout.ResourceBuilders
import androidx.wear.protolayout.TimelineBuilders
import androidx.wear.tiles.RequestBuilders
import androidx.wear.tiles.TileBuilders
import androidx.wear.tiles.TileService
import com.example.breathingapp.presentation.BuiltInPresets
import com.example.breathingapp.presentation.MainActivity
import com.example.breathingapp.presentation.Preset
import com.example.breathingapp.presentation.PresetStore
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture

private const val RESOURCES_VERSION = "1"
private const val MAX_BUTTONS = 3

private const val COLOR_BUTTON = 0xFF2F6F62.toInt()
private const val COLOR_TEXT = 0xFFFFFFFF.toInt()
private const val COLOR_SUBTEXT = 0xFFCFE6E0.toInt()

/** A tile with quick-start buttons that open a breathing session directly. */
class BreathingTileService : TileService() {

    override fun onTileRequest(
        requestParams: RequestBuilders.TileRequest,
    ): ListenableFuture<TileBuilders.Tile> {
        val presets = (BuiltInPresets + PresetStore(this).load()).take(MAX_BUTTONS)
        val tile = TileBuilders.Tile.Builder()
            .setResourcesVersion(RESOURCES_VERSION)
            .setTileTimeline(TimelineBuilders.Timeline.fromLayoutElement(layout(presets)))
            .build()
        return Futures.immediateFuture(tile)
    }

    override fun onTileResourcesRequest(
        requestParams: RequestBuilders.ResourcesRequest,
    ): ListenableFuture<ResourceBuilders.Resources> =
        Futures.immediateFuture(
            ResourceBuilders.Resources.Builder().setVersion(RESOURCES_VERSION).build(),
        )

    private fun layout(presets: List<Preset>): LayoutElement {
        val column = LayoutElementBuilders.Column.Builder()
            .setWidth(expand())
            .setHorizontalAlignment(LayoutElementBuilders.HORIZONTAL_ALIGN_CENTER)
        presets.forEachIndexed { index, preset ->
            if (index > 0) {
                column.addContent(LayoutElementBuilders.Spacer.Builder().setHeight(dp(6f)).build())
            }
            column.addContent(presetButton(preset))
        }
        return LayoutElementBuilders.Box.Builder()
            .setWidth(expand())
            .setHeight(expand())
            .setHorizontalAlignment(LayoutElementBuilders.HORIZONTAL_ALIGN_CENTER)
            .setVerticalAlignment(LayoutElementBuilders.VERTICAL_ALIGN_CENTER)
            .addContent(column.build())
            .build()
    }

    private fun presetButton(preset: Preset): LayoutElement {
        val clickable = ModifiersBuilders.Clickable.Builder()
            .setId(preset.id)
            .setOnClick(launchSession(preset.id))
            .build()
        val modifiers = ModifiersBuilders.Modifiers.Builder()
            .setClickable(clickable)
            .setBackground(
                ModifiersBuilders.Background.Builder()
                    .setColor(argb(COLOR_BUTTON))
                    .setCorner(ModifiersBuilders.Corner.Builder().setRadius(dp(24f)).build())
                    .build(),
            )
            .build()
        val label = LayoutElementBuilders.Column.Builder()
            .setHorizontalAlignment(LayoutElementBuilders.HORIZONTAL_ALIGN_CENTER)
            .addContent(text(preset.name, size = 14f, color = COLOR_TEXT, bold = true))
            .addContent(text(preset.pattern, size = 10f, color = COLOR_SUBTEXT))
            .build()
        return LayoutElementBuilders.Box.Builder()
            .setWidth(dp(150f))
            .setHeight(dp(48f))
            .setHorizontalAlignment(LayoutElementBuilders.HORIZONTAL_ALIGN_CENTER)
            .setVerticalAlignment(LayoutElementBuilders.VERTICAL_ALIGN_CENTER)
            .setModifiers(modifiers)
            .addContent(label)
            .build()
    }

    private fun text(value: String, size: Float, color: Int, bold: Boolean = false): LayoutElement {
        val style = LayoutElementBuilders.FontStyle.Builder()
            .setSize(sp(size))
            .setColor(argb(color))
        if (bold) style.setWeight(LayoutElementBuilders.FONT_WEIGHT_BOLD)
        return LayoutElementBuilders.Text.Builder()
            .setText(value)
            .setMaxLines(1)
            .setFontStyle(style.build())
            .build()
    }

    private fun launchSession(presetId: String): ActionBuilders.Action =
        ActionBuilders.LaunchAction.Builder()
            .setAndroidActivity(
                ActionBuilders.AndroidActivity.Builder()
                    .setPackageName(packageName)
                    .setClassName(MainActivity::class.java.name)
                    .addKeyToExtraMapping(
                        MainActivity.EXTRA_PRESET_ID,
                        ActionBuilders.AndroidStringExtra.Builder().setValue(presetId).build(),
                    )
                    .build(),
            )
            .build()

    companion object {
        /** Asks the system to rebuild the tile, e.g. after the preset list changed. */
        fun requestUpdate(context: Context) {
            getUpdater(context).requestUpdate(BreathingTileService::class.java)
        }
    }
}
