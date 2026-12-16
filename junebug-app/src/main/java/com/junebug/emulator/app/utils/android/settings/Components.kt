package com.junebug.emulator.app.utils.android.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alorma.compose.settings.storage.base.SettingValueState
import com.junebug.emulator.R
import kotlin.math.roundToInt

@Composable
fun JunebugSettingsPage(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 4.dp, end = 4.dp, top = 16.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        content()
    }
}

@Composable
fun JunebugSettingsSwitch(
    enabled: Boolean = true,
    state: SettingValueState<Boolean>,
    icon: @Composable (() -> Unit)? = null,
    title: @Composable () -> Unit,
    subtitle: @Composable (() -> Unit)? = null,
    verticalPadding: Dp = 14.dp,
    onCheckedChange: (Boolean) -> Unit = {},
) {
    val toggle: () -> Unit = {
        if (enabled) {
            state.value = !state.value
            onCheckedChange(state.value)
        }
    }

    JunebugSettingsRow(
        enabled = enabled,
        onClick = toggle,
        showDivider = true,
        verticalPadding = verticalPadding,
    ) {
        if (icon != null) {
            icon()
            Spacer(modifier = Modifier.size(12.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            ProvideTextStyle(settingsTitleStyle(enabled)) { title() }
            if (subtitle != null) {
                ProvideTextStyle(settingsSubtitleStyle(enabled)) { subtitle() }
            }
        }
        Switch(
            checked = state.value,
            onCheckedChange = { toggle() },
            enabled = enabled,
            modifier = Modifier.graphicsLayer(scaleX = 0.82f, scaleY = 0.82f),
            colors =
                SwitchDefaults.colors(
                    checkedThumbColor = Color(0xFF182235),
                    checkedTrackColor = Color(0xFFDEF67C),
                    checkedBorderColor = Color(0xFFDEF67C),
                    uncheckedThumbColor = Color(0xFF7F8DA3),
                    uncheckedTrackColor = Color(0xFF182235),
                    uncheckedBorderColor = Color(0xFF52617A),
                ),
        )
    }
}

@Composable
fun JunebugSettingsMenuLink(
    enabled: Boolean = true,
    icon: (@Composable () -> Unit)? = null,
    title: @Composable () -> Unit,
    subtitle: (@Composable () -> Unit)? = null,
    action: (@Composable () -> Unit)? = null,
    trailingValue: (@Composable () -> Unit)? = null,
    onClick: () -> Unit,
) {
    JunebugSettingsRow(
        enabled = enabled,
        onClick = onClick,
        showDivider = true,
    ) {
        if (icon != null) {
            icon()
            Spacer(modifier = Modifier.size(12.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            ProvideTextStyle(settingsTitleStyle(enabled)) { title() }
            if (subtitle != null) {
                ProvideTextStyle(settingsSubtitleStyle(enabled)) { subtitle() }
            }
        }
        when {
            action != null -> action()
            trailingValue != null -> {
                ProvideTextStyle(settingsValueStyle()) { trailingValue() }
                Spacer(modifier = Modifier.size(8.dp))
                Icon(
                    painter = painterResource(R.drawable.arrow_right_reference),
                    contentDescription = null,
                    tint = Color(0xFFAFB9CA),
                    modifier = Modifier.size(12.dp),
                )
            }
            else ->
                Icon(
                    painter = painterResource(R.drawable.arrow_right_reference),
                    contentDescription = null,
                    tint = Color(0xFFAFB9CA),
                    modifier = Modifier.size(12.dp),
                )
        }
    }
}

@Composable
fun JunebugSettingsGroup(
    modifier: Modifier = Modifier,
    title: @Composable (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface {
        Column(
            modifier = modifier.fillMaxWidth(),
        ) {
            if (title != null) {
                SettingsGroupTitleSmall(title)
            }
            content()
        }
    }
}

@Composable
fun JunebugCardSettingsGroup(
    modifier: Modifier = Modifier,
    title: @Composable (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface {
        Column(
            modifier =
                modifier
                    .fillMaxWidth()
                    .padding(start = 8.dp, end = 8.dp),
        ) {
            OutlinedCard(
                shape = RoundedCornerShape(16.dp),
                colors =
                    CardDefaults.outlinedCardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
                if (title != null) {
                    SettingsGroupTitleSmall(title)
                }
                content()
            }
        }
    }
}

@Composable
private fun JunebugSettingsRow(
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null,
    showDivider: Boolean = false,
    verticalPadding: Dp = 14.dp,
    content: @Composable RowScope.() -> Unit,
) {
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .then(
                    if (onClick != null) {
                        Modifier.clickable(enabled = enabled, onClick = onClick)
                    } else {
                        Modifier
                    },
                ).then(
                    if (showDivider) {
                        Modifier.drawBehind {
                            drawLine(
                                color = Color(0xFF34425B),
                                start = Offset(0f, size.height),
                                end = Offset(size.width, size.height),
                                strokeWidth = 1.dp.toPx(),
                            )
                        }
                    } else {
                        Modifier
                    },
                ).padding(horizontal = 14.dp, vertical = verticalPadding),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

@Composable
private fun settingsTitleStyle(enabled: Boolean = true) =
    MaterialTheme.typography.bodyMedium.copy(
        color = Color(0xFFF4F6FA).copy(alpha = if (enabled) 1f else 0.45f),
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.Medium,
    )

@Composable
private fun settingsSubtitleStyle(enabled: Boolean = true) =
    MaterialTheme.typography.bodySmall.copy(
        color = Color(0xFFAFB9CA).copy(alpha = if (enabled) 1f else 0.45f),
        fontSize = 12.sp,
        lineHeight = 16.sp,
    )

@Composable
private fun settingsValueStyle() =
    MaterialTheme.typography.bodySmall.copy(
        color = Color(0xFFAFB9CA),
        fontSize = 12.sp,
        lineHeight = 16.sp,
    )

@Composable
fun JunebugSettingsSlider(
    modifier: Modifier = Modifier,
    state: SettingValueState<Int>,
    steps: Int,
    enabled: Boolean,
    valueRange: ClosedFloatingPointRange<Float>,
    title: @Composable () -> Unit,
    subtitle: @Composable () -> Unit = { },
) {
    JunebugSettingsRow(
        modifier = modifier,
        enabled = enabled,
        showDivider = true,
        verticalPadding = 10.dp,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            ProvideTextStyle(settingsTitleStyle(enabled)) { title() }
            ProvideTextStyle(settingsSubtitleStyle(enabled)) { subtitle() }
            val updateValue: (Float, Float) -> Unit = { position, width ->
                if (enabled && width > 0f) {
                    val fraction = (position / width).coerceIn(0f, 1f)
                    state.value =
                        (valueRange.start + fraction * (valueRange.endInclusive - valueRange.start))
                            .roundToInt()
                }
            }
            Canvas(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(32.dp)
                        .padding(top = 1.dp)
                        .semantics {
                            progressBarRangeInfo =
                                ProgressBarRangeInfo(state.value.toFloat(), valueRange, steps)
                            setProgress { requested ->
                                if (!enabled) {
                                    false
                                } else {
                                    state.value = requested.roundToInt()
                                    true
                                }
                            }
                        }.pointerInput(valueRange, enabled) {
                            detectTapGestures { updateValue(it.x, size.width.toFloat()) }
                        }.pointerInput(valueRange, enabled) {
                            detectDragGestures(
                                onDragStart = { updateValue(it.x, size.width.toFloat()) },
                            ) { change, _ ->
                                change.consume()
                                updateValue(change.position.x, size.width.toFloat())
                            }
                        },
            ) {
                val centerY = size.height / 2f
                val startX = 6.dp.toPx()
                val endX = size.width - 6.dp.toPx()
                drawLine(
                    color = Color(0xFF4F5F77),
                    start = Offset(startX, centerY),
                    end = Offset(endX, centerY),
                    strokeWidth = 4.dp.toPx(),
                    cap = StrokeCap.Round,
                )
                val intervalCount = steps + 1
                for (index in 0..intervalCount) {
                    val markerX = startX + (endX - startX) * index / intervalCount
                    drawCircle(
                        color = Color(0xFF79869A),
                        radius = 2.dp.toPx(),
                        center = Offset(markerX, centerY),
                    )
                }
                val fraction =
                    ((state.value - valueRange.start) / (valueRange.endInclusive - valueRange.start))
                        .coerceIn(0f, 1f)
                drawCircle(
                    color = Color(0xFF79869A),
                    radius = 6.dp.toPx(),
                    center = Offset(startX + (endX - startX) * fraction, centerY),
                )
            }
        }
    }
}

@Composable
private fun SettingsGroupTitleSmall(title: @Composable () -> Unit) {
    Box(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 11.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        val primary = MaterialTheme.colorScheme.primary
        val titleStyle =
            MaterialTheme.typography.labelLarge.copy(
                color = primary,
                fontSize = 10.sp,
                lineHeight = 12.sp,
                letterSpacing = 1.1.sp,
            )
        ProvideTextStyle(value = titleStyle) { title() }
    }
}
