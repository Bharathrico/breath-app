package com.example.breathingapp.presentation

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.IconButton
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.OutlinedButton
import androidx.wear.compose.material3.Text
import com.example.breathingapp.R

/** Left and right margin on the list and editor, so content clears the round screen edge. */
internal val ScreenSidePadding = 32.dp

// These screens are plain scrolling columns on purpose: Wear's transforming/scaling lists
// animate every item while scrolling, which is too heavy for older watches.

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PresetListScreen(
    presets: List<Preset>,
    onSelect: (Preset) -> Unit,
    onDelete: (Preset) -> Unit,
    onAdd: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(top = 32.dp, bottom = 32.dp, start = ScreenSidePadding, end = ScreenSidePadding),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(stringResource(R.string.app_name), style = MaterialTheme.typography.titleMedium)
        presets.forEach { preset ->
            Button(
                onClick = { onSelect(preset) },
                onLongClick = if (preset.builtIn) null else ({ onDelete(preset) }),
                modifier = Modifier.fillMaxWidth(),
                icon = {
                    // Play icon in a light blue-tinted circle.
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .background(MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.22f), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_play),
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                },
                // Long names scroll sideways instead of being cut off.
                label = { Text(preset.name, maxLines = 1, modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE)) },
                secondaryLabel = { Text(preset.pattern) },
            )
        }
        OutlinedButton(
            onClick = onAdd,
            modifier = Modifier.fillMaxWidth(),
            icon = {
                Icon(
                    painter = painterResource(R.drawable.ic_add),
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(20.dp),
                )
            },
            label = { Text(stringResource(R.string.add_preset), maxLines = 1) },
        )
        // Settings: a white gear centred in a round blue button.
        Button(
            onClick = onOpenSettings,
            modifier = Modifier.padding(top = 4.dp).size(48.dp),
            shape = CircleShape,
            contentPadding = PaddingValues(0.dp),
        ) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Icon(
                    painter = painterResource(R.drawable.ic_settings),
                    contentDescription = stringResource(R.string.settings_title),
                    tint = Color.White,
                    modifier = Modifier.size(24.dp),
                )
            }
        }
        Text(
            text = stringResource(R.string.delete_hint),
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(top = 4.dp),
        )
    }
}

/** One setting of a preset, edited on its own screen. */
private class Field(
    val labelRes: Int,
    val formatRes: Int,
    val range: IntRange,
    val initial: Int,
)

private val EditorFields = listOf(
    Field(R.string.inhale, R.string.seconds_format, 1..20, 4),
    Field(R.string.exhale, R.string.seconds_format, 1..20, 4),
    Field(R.string.hold, R.string.seconds_format, 0..20, 0),
)

@Composable
fun PresetEditorScreen(
    defaultName: String,
    onSave: (Preset) -> Unit,
    onCancel: () -> Unit,
) {
    var step by rememberSaveable { mutableIntStateOf(0) }
    val values = rememberSaveable(saver = IntListSaver) {
        mutableStateListOf(*EditorFields.map { it.initial }.toTypedArray())
    }

    // Back goes to the previous setting, and leaves the editor from the first one.
    BackHandler { if (step == 0) onCancel() else step-- }

    // Each setting fades in as the previous one fades out.
    AnimatedContent(
        targetState = step,
        transitionSpec = { fadeIn(tween(250)) togetherWith fadeOut(tween(250)) },
        label = "editor step",
    ) { s ->
    val field = EditorFields[s]
    val value = values[s]
    val isLast = s == EditorFields.lastIndex

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(top = 28.dp, bottom = 28.dp, start = ScreenSidePadding, end = ScreenSidePadding),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        StepDots(current = s, count = EditorFields.size)
        Text(stringResource(field.labelRes), style = MaterialTheme.typography.titleMedium)
        RoundStepper(
            valueText = stringResource(field.formatRes, value),
            onMinus = { values[s] = value - 1 },
            onPlus = { values[s] = value + 1 },
            minusEnabled = value > field.range.first,
            plusEnabled = value < field.range.last,
            modifier = Modifier.padding(top = 8.dp, bottom = 12.dp),
        )
        Button(
            onClick = {
                if (isLast) {
                    onSave(
                        Preset(
                            id = System.currentTimeMillis().toString(),
                            name = defaultName,
                            inhale = values[0],
                            exhale = values[1],
                            // The single hold is used after both the inhale and the exhale.
                            holdIn = values[2],
                            holdOut = values[2],
                        ),
                    )
                } else {
                    step++
                }
            },
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
        ) {
            Text(
                text = stringResource(if (isLast) R.string.save else R.string.next),
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
            )
        }
    }
    }
}

/** One dot per setting; the current one is filled and the others are dim. */
@Composable
private fun StepDots(current: Int, count: Int) {
    val active = MaterialTheme.colorScheme.secondary
    val inactive = MaterialTheme.colorScheme.outlineVariant
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.padding(top = 12.dp, bottom = 10.dp),
    ) {
        repeat(count) { i ->
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .background(if (i == current) active else inactive, CircleShape),
            )
        }
    }
}

/** The value between a round minus button and a round plus button. */
@Composable
internal fun RoundStepper(
    valueText: String,
    onMinus: () -> Unit,
    onPlus: () -> Unit,
    minusEnabled: Boolean,
    plusEnabled: Boolean,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RoundIconButton(R.drawable.ic_remove, onMinus, minusEnabled)
        Text(text = valueText, style = MaterialTheme.typography.titleLarge, maxLines = 1)
        RoundIconButton(R.drawable.ic_add, onPlus, plusEnabled)
    }
}

/** A round filled button with its icon centred. */
@Composable
internal fun RoundIconButton(iconRes: Int, onClick: () -> Unit, enabled: Boolean) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.size(52.dp),
        shape = CircleShape,
        contentPadding = PaddingValues(0.dp),
    ) { CenteredIcon(iconRes) }
}

/** An icon centred in a button, both horizontally and vertically. */
@Composable
private fun CenteredIcon(res: Int) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Icon(painter = painterResource(res), contentDescription = null, modifier = Modifier.size(24.dp))
    }
}

private val IntListSaver = listSaver<SnapshotStateList<Int>, Int>(
    save = { it.toList() },
    restore = { it.toMutableStateList() },
)
