package com.example.ui.terminal

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.BearCandleSwatches
import com.example.ui.theme.BullCandleSwatches
import com.example.ui.theme.CandleColorPreset
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TerminalAccentPreset
import com.example.ui.theme.TerminalAppearanceConfig
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

@Composable
fun TerminalSettingsDialog(
    appearance: TerminalAppearanceConfig,
    soundAndHapticsEnabled: Boolean,
    onUpdateAppearance: ((TerminalAppearanceConfig) -> TerminalAppearanceConfig) -> Unit,
    onToggleSoundAndHaptics: () -> Unit,
    onResetAppearance: () -> Unit,
    onDismiss: () -> Unit
) {
    val accent = appearance.accentColor
    val accentLight = appearance.accentLight
    val accentContainer = appearance.accentContainer

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = ObsidianSurface,
            border = BorderStroke(1.2.dp, accent.copy(alpha = 0.55f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 24.dp)
                .testTag("terminal_settings_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(accentContainer)
                                .border(1.dp, accent.copy(alpha = 0.5f), RoundedCornerShape(11.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Palette,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "Chart & Theme Settings",
                                style = MaterialTheme.typography.titleMedium,
                                color = accentLight,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Customize candlesticks & terminal accent",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_settings_dialog_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close Settings",
                            tint = TextSecondary
                        )
                    }
                }

                // Live Mini Candlestick & Accent Preview
                CandlestickPreviewBanner(appearance = appearance)

                // 1. Terminal Theme Accents
                Text(
                    text = "TERMINAL THEME ACCENT",
                    style = MaterialTheme.typography.labelSmall,
                    color = accent,
                    letterSpacing = 1.2.sp
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(TerminalAccentPreset.entries) { preset ->
                        val selected = appearance.accentPreset == preset
                        Surface(
                            onClick = {
                                onUpdateAppearance { it.copy(accentPreset = preset) }
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) preset.container else ObsidianSurfaceElevated,
                            border = BorderStroke(
                                width = if (selected) 1.6.dp else 1.dp,
                                color = if (selected) preset.primary else ObsidianBorder
                            ),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("accent_preset_${preset.name.lowercase()}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clip(CircleShape)
                                        .background(preset.primary),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (selected) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = ObsidianVoid,
                                            modifier = Modifier.size(12.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = preset.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) preset.light else TextPrimary,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = ObsidianBorder.copy(alpha = 0.6f))

                // 2. Quick Candlestick Color Presets
                Text(
                    text = "CANDLESTICK COLOR PRESETS",
                    style = MaterialTheme.typography.labelSmall,
                    color = accent,
                    letterSpacing = 1.2.sp
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(CandleColorPreset.entries) { preset ->
                        val selected = appearance.bullCandleArgb == preset.bullArgb &&
                            appearance.bearCandleArgb == preset.bearArgb
                        FilterChip(
                            selected = selected,
                            onClick = {
                                onUpdateAppearance {
                                    it.copy(
                                        bullCandleArgb = preset.bullArgb,
                                        bearCandleArgb = preset.bearArgb
                                    )
                                }
                            },
                            label = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(Color(preset.bullArgb))
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(Color(preset.bearArgb))
                                    )
                                    Text(preset.label, style = MaterialTheme.typography.labelSmall)
                                }
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = accentContainer,
                                selectedLabelColor = accentLight
                            ),
                            modifier = Modifier.testTag("candle_preset_${preset.name.lowercase()}")
                        )
                    }
                }

                // 3. Individual Bullish & Bearish Swatch Pickers
                SwatchPickerRow(
                    title = "BULLISH CANDLE COLOR",
                    swatches = BullCandleSwatches,
                    selectedArgb = appearance.bullCandleArgb,
                    testTagPrefix = "bull_swatch",
                    onSelect = { argb ->
                        onUpdateAppearance { it.copy(bullCandleArgb = argb) }
                    }
                )

                SwatchPickerRow(
                    title = "BEARISH CANDLE COLOR",
                    swatches = BearCandleSwatches,
                    selectedArgb = appearance.bearCandleArgb,
                    testTagPrefix = "bear_swatch",
                    onSelect = { argb ->
                        onUpdateAppearance { it.copy(bearCandleArgb = argb) }
                    }
                )

                HorizontalDivider(color = ObsidianBorder.copy(alpha = 0.6f))

                // 4. Display & Feedback Switches
                SettingToggleRow(
                    title = "Hollow Bullish Candles",
                    subtitle = "TradingView-style outlined up-candles",
                    checked = appearance.hollowBullCandles,
                    accent = accent,
                    tag = "toggle_hollow_bull_candles",
                    onCheckedChange = { checked ->
                        onUpdateAppearance { it.copy(hollowBullCandles = checked) }
                    }
                )

                SettingToggleRow(
                    title = "Show Chart Gridlines",
                    subtitle = "Horizontal price level guide lines",
                    checked = appearance.showChartGrid,
                    accent = accent,
                    tag = "toggle_chart_gridlines",
                    onCheckedChange = { checked ->
                        onUpdateAppearance { it.copy(showChartGrid = checked) }
                    }
                )

                SettingToggleRow(
                    title = "Tactile Haptics & Sound FX",
                    subtitle = "3D card chimes & trade execution feedback",
                    checked = soundAndHapticsEnabled,
                    accent = accent,
                    tag = "toggle_settings_sound_haptics",
                    onCheckedChange = { onToggleSoundAndHaptics() }
                )

                // Footer Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onResetAppearance,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, ObsidianBorder),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = TextSecondary),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("reset_appearance_button")
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Reset")
                    }

                    Button(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accent,
                            contentColor = ObsidianVoid
                        ),
                        modifier = Modifier
                            .weight(1.3f)
                            .height(48.dp)
                            .testTag("settings_done_button")
                    ) {
                        Text("Apply & Done", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun CandlestickPreviewBanner(appearance: TerminalAppearanceConfig) {
    // 10 sample normalized OHLC bars (open, high, low, close in 0..1)
    val previewBars = listOf(
        floatArrayOf(0.32f, 0.48f, 0.25f, 0.44f),
        floatArrayOf(0.44f, 0.56f, 0.39f, 0.52f),
        floatArrayOf(0.52f, 0.58f, 0.41f, 0.45f),
        floatArrayOf(0.45f, 0.51f, 0.35f, 0.38f),
        floatArrayOf(0.38f, 0.54f, 0.34f, 0.51f),
        floatArrayOf(0.51f, 0.69f, 0.48f, 0.65f),
        floatArrayOf(0.65f, 0.72f, 0.56f, 0.59f),
        floatArrayOf(0.59f, 0.77f, 0.57f, 0.74f),
        floatArrayOf(0.74f, 0.85f, 0.68f, 0.81f),
        floatArrayOf(0.81f, 0.90f, 0.76f, 0.87f)
    )

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = ObsidianVoid,
        border = BorderStroke(1.dp, appearance.accentColor.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "LIVE PREVIEW • ${appearance.accentPreset.label.uppercase()}",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = appearance.accentLight
                )
                Text(
                    text = if (appearance.hollowBullCandles) "HOLLOW BULL" else "SOLID FILL",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 10.sp,
                    color = TextMuted
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(92.dp)
            ) {
                val w = size.width
                val h = size.height
                if (appearance.showChartGrid) {
                    for (g in 1..3) {
                        val y = h * (g / 4f)
                        drawLine(
                            color = ObsidianBorder.copy(alpha = 0.55f),
                            start = Offset(0f, y),
                            end = Offset(w, y),
                            strokeWidth = 1f
                        )
                    }
                }

                val step = w / previewBars.size
                val candleW = (step * 0.52f).coerceIn(6f, 18f)
                val vwapPath = Path()

                previewBars.forEachIndexed { idx, bar ->
                    val x = (idx + 0.5f) * step
                    val yOpen = h * (1f - bar[0])
                    val yHigh = h * (1f - bar[1])
                    val yLow = h * (1f - bar[2])
                    val yClose = h * (1f - bar[3])
                    val isBull = bar[3] >= bar[0]
                    val color = if (isBull) appearance.bullColor else appearance.bearColor

                    drawLine(
                        color = color,
                        start = Offset(x, yHigh),
                        end = Offset(x, yLow),
                        strokeWidth = 2f
                    )
                    val top = min(yOpen, yClose)
                    val bodyH = max(4f, abs(yClose - yOpen))
                    if (isBull && appearance.hollowBullCandles) {
                        drawRect(
                            color = ObsidianVoid,
                            topLeft = Offset(x - candleW / 2f, top),
                            size = Size(candleW, bodyH)
                        )
                        drawRect(
                            color = color,
                            topLeft = Offset(x - candleW / 2f, top),
                            size = Size(candleW, bodyH),
                            style = Stroke(width = 2f)
                        )
                    } else {
                        drawRect(
                            color = color,
                            topLeft = Offset(x - candleW / 2f, top),
                            size = Size(candleW, bodyH)
                        )
                    }

                    val vwapY = h * (1f - (0.30f + idx * 0.055f))
                    if (idx == 0) vwapPath.moveTo(x, vwapY) else vwapPath.lineTo(x, vwapY)
                }

                // Accent VWAP curve
                drawPath(
                    path = vwapPath,
                    color = appearance.accentColor,
                    style = Stroke(
                        width = 2.2f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 6f))
                    )
                )

                // Accent spot dot
                drawRoundRect(
                    color = appearance.bullColor,
                    topLeft = Offset(w - 42.dp.toPx(), h * 0.10f),
                    size = Size(40.dp.toPx(), 14.dp.toPx()),
                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                )
            }
        }
    }
}

@Composable
private fun SwatchPickerRow(
    title: String,
    swatches: List<Pair<String, Long>>,
    selectedArgb: Long,
    testTagPrefix: String,
    onSelect: (Long) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary,
            letterSpacing = 1.sp
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            swatches.forEach { (name, argb) ->
                val selected = selectedArgb == argb
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable { onSelect(argb) }
                        .testTag("${testTagPrefix}_${name.lowercase()}"),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(if (selected) 36.dp else 30.dp)
                            .clip(CircleShape)
                            .background(Color(argb))
                            .border(
                                width = if (selected) 2.5.dp else 1.dp,
                                color = if (selected) TextPrimary else ObsidianBorder,
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (selected) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "$name selected",
                                tint = ObsidianVoid,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    accent: Color,
    tag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                color = TextPrimary,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = TextMuted
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = ObsidianVoid,
                checkedTrackColor = accent
            ),
            modifier = Modifier.testTag(tag)
        )
    }
}
