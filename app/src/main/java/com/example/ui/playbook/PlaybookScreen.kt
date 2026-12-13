package com.example.ui.playbook

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.CrimsonBearish
import com.example.ui.theme.CyanLiquidity
import com.example.ui.theme.EmeraldBullish
import com.example.ui.theme.EmeraldDim
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.GoldLight
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.max
import kotlin.math.min

private data class PlaybookGuideStep(
    val id: Int,
    val title: String,
    val badge: String,
    val summary: String
)

private val HighProbabilitySteps = listOf(
    PlaybookGuideStep(
        id = 1,
        title = "1. Higher-Timeframe Bias (4H / 1H)",
        badge = "STRUCTURE",
        summary = "Confirm order flow on 4H & 1H first. Mark Higher Highs / Higher Lows for longs (or LH/LL for shorts) and align with the EMA 50/200 trend fan."
    ),
    PlaybookGuideStep(
        id = 2,
        title = "2. Session Timing (London / NY Killzone)",
        badge = "TIMING",
        summary = "Trade when institutional liquidity enters: London Open (07:00–10:00 UTC) or New York Open (12:30–15:30 UTC). Avoid low-volume chop."
    ),
    PlaybookGuideStep(
        id = 3,
        title = "3. Key Level / Liquidity Sweep",
        badge = "LIQUIDITY",
        summary = "Wait patiently for price to raid resting stops above Asian High or below Asian Low, trapping breakout traders before reversing."
    ),
    PlaybookGuideStep(
        id = 4,
        title = "4. Confirmation Candle (MSS + FVG)",
        badge = "TRIGGER",
        summary = "Require a decisive 15m displacement candle breaking internal structure (Market Structure Shift) leaving a Fair Value Gap & Sunny Pulse flip."
    ),
    PlaybookGuideStep(
        id = 5,
        title = "5. Risk-to-Reward (Minimum 1:2.5 RR)",
        badge = "ASYMMETRY",
        summary = "Cap trade risk at 0.5%–1.0% via Trady's Position Calculator. Never enter unless clean room exists to reach at least 2.5R."
    ),
    PlaybookGuideStep(
        id = 6,
        title = "6. Execution & Trade Management",
        badge = "DISCIPLINE",
        summary = "Place SL structurally beyond the sweep wick. Scale 50% off at TP1 (1:2 RR), move SL to breakeven, and let the runner target opposing session liquidity."
    )
)

private val LsmpPhaseDescriptions = listOf(
    "Tap \"Play L-SMP Replay\" or pick any step (1–4) to watch an institutional 15-minute setup unfold bar-by-bar.",
    "STEP 1 — Mark Asian Session High & Low: Price compresses inside an overnight liquidity box. Retail stops accumulate just outside both boundaries.",
    "STEP 2 — Killzone Liquidity Sweep (Stop Hunt): At London/NY Open, a sharp wick raids below Asian Low, triggering retail stop-losses before snapping back inside.",
    "STEP 3 — 15m MSS + FVG + Sunny Pulse Flip: Institutional displacement breaks local structure upward, leaving a Fair Value Gap while Sunny Pulse flips Emerald LONG.",
    "STEP 4 — Precision Retest, Tight SL & Dual Targets: Enter on the FVG retest, SL just beyond the sweep wick, take TP1 at 1:2 RR (move SL to BE), TP2 at Asian High!"
)

@Composable
fun PlaybookScreen(
    completedSteps: Set<Int>,
    lsmpReplayStep: Int,
    isReplayAutoPlaying: Boolean,
    onToggleStep: (Int) -> Unit,
    onSelectReplayStep: (Int) -> Unit,
    onStartReplay: () -> Unit,
    modifier: Modifier = Modifier
) {
    val progress = completedSteps.size / HighProbabilitySteps.size.toFloat()

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianVoid),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = GoldContainer,
                    border = BorderStroke(1.dp, GoldPrimary.copy(0.6f)),
                    modifier = Modifier.size(42.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.School,
                            contentDescription = null,
                            tint = GoldPrimary
                        )
                    }
                }
                Column {
                    Text(
                        text = "PLAYBOOK & STRATEGY LAB",
                        style = MaterialTheme.typography.headlineSmall,
                        color = GoldLight,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Proprietary L-SMP Protocol & High-Probability Blueprint",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }
        }

        // Proprietary Strategy Module: L-SMP Interactive Chart Replay Simulator
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = ObsidianSurface,
                border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.5f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "PROPRIETARY PROTOCOL",
                                style = MaterialTheme.typography.labelSmall,
                                color = EmeraldBullish
                            )
                            Text(
                                text = stringResource(R.string.lsmp_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                        }
                    }

                    // Interactive Animated L-SMP Replay Canvas
                    LsmpReplayChartCanvas(
                        step = lsmpReplayStep,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(225.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(ObsidianVoid)
                            .testTag("lsmp_replay_canvas")
                    )

                    // Active Phase Explanation Box
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ObsidianSurfaceElevated,
                        border = BorderStroke(1.dp, ObsidianBorder)
                    ) {
                        Text(
                            text = LsmpPhaseDescriptions[lsmpReplayStep.coerceIn(0, 4)],
                            style = MaterialTheme.typography.bodySmall,
                            color = TextPrimary,
                            modifier = Modifier.padding(12.dp)
                        )
                    }

                    // Step Chips (1..4)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("1. Asian Box", "2. Sweep", "3. MSS+FVG", "4. Entry/TP").forEachIndexed { idx, label ->
                            val stepNum = idx + 1
                            val active = lsmpReplayStep == stepNum
                            Surface(
                                onClick = { onSelectReplayStep(stepNum) },
                                shape = RoundedCornerShape(10.dp),
                                color = if (active) GoldContainer else ObsidianSurfaceElevated,
                                border = BorderStroke(1.dp, if (active) GoldPrimary else ObsidianBorder),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("lsmp_step_$stepNum")
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (active) GoldLight else TextSecondary,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    modifier = Modifier.padding(vertical = 10.dp),
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                )
                            }
                        }
                    }

                    // Play / Reset Replay Buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onStartReplay,
                            enabled = !isReplayAutoPlaying,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EmeraldBullish,
                                contentColor = ObsidianVoid
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("lsmp_play_replay_button")
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isReplayAutoPlaying) "Replaying Setup…" else "Play L-SMP Replay",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        OutlinedButton(
                            onClick = { onSelectReplayStep(0) },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, ObsidianBorder),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("lsmp_reset_button")
                        ) {
                            Icon(Icons.Rounded.Replay, contentDescription = "Reset Replay", tint = TextSecondary)
                        }
                    }
                }
            }
        }

        // 6-Step Interactive Guide Header + Progress
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = ObsidianSurface,
                border = BorderStroke(1.dp, ObsidianBorder)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "HOW TO TAKE A HIGH-PROBABILITY TRADE",
                            style = MaterialTheme.typography.labelMedium,
                            color = GoldPrimary
                        )
                        Text(
                            text = "${completedSteps.size}/${HighProbabilitySteps.size} READY",
                            style = MaterialTheme.typography.labelMedium,
                            color = EmeraldBullish,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    LinearProgressIndicator(
                        progress = { progress },
                        color = EmeraldBullish,
                        trackColor = ObsidianSurfaceElevated,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(4.dp))
                    )
                }
            }
        }

        // Interactive Checklist Cards
        items(HighProbabilitySteps, key = { it.id }) { guideStep ->
            val checked = completedSteps.contains(guideStep.id)
            Surface(
                onClick = { onToggleStep(guideStep.id) },
                shape = RoundedCornerShape(16.dp),
                color = if (checked) EmeraldDim.copy(alpha = 0.42f) else ObsidianSurface,
                border = BorderStroke(
                    1.dp,
                    if (checked) EmeraldBullish.copy(alpha = 0.6f) else ObsidianBorder
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("playbook_step_${guideStep.id}")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = if (checked) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                        contentDescription = if (checked) "Completed" else "Not completed",
                        tint = if (checked) EmeraldBullish else TextMuted,
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .size(24.dp)
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = guideStep.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = if (checked) EmeraldBullish else TextPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = guideStep.badge,
                                style = MaterialTheme.typography.labelSmall,
                                color = GoldPrimary
                            )
                        }
                        Text(
                            text = guideStep.summary,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

private data class SimCandle(val o: Float, val h: Float, val l: Float, val c: Float)

// Crafted textbook 15m L-SMP bullish sequence (normalized 0f..1f price coordinates)
private val LsmpTextbookCandles = listOf(
    // Asian Range (indices 0..6) — tight range between 0.36 and 0.62
    SimCandle(0.46f, 0.56f, 0.42f, 0.53f),
    SimCandle(0.53f, 0.61f, 0.47f, 0.49f),
    SimCandle(0.49f, 0.58f, 0.40f, 0.43f),
    SimCandle(0.43f, 0.52f, 0.37f, 0.50f),
    SimCandle(0.50f, 0.62f, 0.48f, 0.58f),
    SimCandle(0.58f, 0.61f, 0.44f, 0.46f),
    SimCandle(0.46f, 0.50f, 0.38f, 0.41f),
    // Killzone Stop Hunt / Sweep below Asian Low 0.36 (indices 7..8)
    SimCandle(0.41f, 0.43f, 0.24f, 0.34f),
    SimCandle(0.34f, 0.44f, 0.20f, 0.42f), // Sweep wick down to 0.20, closes back inside!
    // 15m MSS + FVG Displacement (indices 9..11)
    SimCandle(0.42f, 0.56f, 0.40f, 0.55f),
    SimCandle(0.55f, 0.70f, 0.53f, 0.68f), // Breaks local structure -> leaves FVG (0.44..0.53)
    SimCandle(0.68f, 0.71f, 0.58f, 0.60f),
    // Retest into FVG & Expansion to TP1 (1:2) & TP2 (Asian High+) (indices 12..16)
    SimCandle(0.60f, 0.62f, 0.49f, 0.57f), // Retest entry inside FVG
    SimCandle(0.57f, 0.72f, 0.56f, 0.70f),
    SimCandle(0.70f, 0.80f, 0.67f, 0.78f), // Hits TP1 (1:2 RR)
    SimCandle(0.78f, 0.88f, 0.75f, 0.86f),
    SimCandle(0.86f, 0.94f, 0.83f, 0.92f)  // Sweeps TP2 Opposing Liquidity!
)

@Composable
private fun LsmpReplayChartCanvas(
    step: Int,
    modifier: Modifier = Modifier
) {
    val textMeasurer = rememberTextMeasurer()
    val visibleEnd = when (step) {
        0 -> 7
        1 -> 7
        2 -> 9
        3 -> 12
        else -> LsmpTextbookCandles.size
    }

    Canvas(modifier = modifier.padding(10.dp)) {
        val w = size.width
        val h = size.height
        val totalSlots = LsmpTextbookCandles.size
        val stepX = w / totalSlots.toFloat()
        val bodyW = (stepX * 0.58f).coerceIn(5f, 16f)

        fun yFor(normPrice: Float): Float = h * (1f - normPrice)

        // Step 1+: Asian Session High/Low Box (indices 0..6)
        if (step >= 1) {
            val boxTop = yFor(0.62f)
            val boxBot = yFor(0.36f)
            drawRect(
                color = CyanLiquidity.copy(alpha = 0.10f),
                topLeft = Offset(0f, boxTop),
                size = Size(stepX * 7f, boxBot - boxTop)
            )
            drawLine(
                color = CyanLiquidity.copy(alpha = 0.75f),
                start = Offset(0f, boxTop),
                end = Offset(w, boxTop),
                strokeWidth = 1.4f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(7f, 5f))
            )
            drawLine(
                color = CyanLiquidity.copy(alpha = 0.75f),
                start = Offset(0f, boxBot),
                end = Offset(w, boxBot),
                strokeWidth = 1.4f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(7f, 5f))
            )
            drawText(
                textMeasurer = textMeasurer,
                text = "ASIAN HIGH (TP2)",
                topLeft = Offset(4f, boxTop - 14.dp.toPx()),
                style = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 8.sp, color = CyanLiquidity, fontWeight = FontWeight.Bold)
            )
            drawText(
                textMeasurer = textMeasurer,
                text = "ASIAN LOW",
                topLeft = Offset(4f, boxBot + 2.dp.toPx()),
                style = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 8.sp, color = CyanLiquidity)
            )
        }

        // Step 3+: Fair Value Gap (FVG) Zone + MSS Line
        if (step >= 3) {
            val fvgTop = yFor(0.54f)
            val fvgBot = yFor(0.45f)
            drawRect(
                color = GoldPrimary.copy(alpha = 0.22f),
                topLeft = Offset(stepX * 9f, fvgTop),
                size = Size(w - stepX * 9f, fvgBot - fvgTop)
            )
            drawText(
                textMeasurer = textMeasurer,
                text = "15m FVG + SUNNY PULSE LONG",
                topLeft = Offset(stepX * 9.2f, fvgTop + 1.dp.toPx()),
                style = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 8.sp, color = GoldLight, fontWeight = FontWeight.Bold)
            )
        }

        // Step 4: SL Beyond Sweep Wick + TP1 (1:2 RR) + TP2
        if (step >= 4) {
            val slY = yFor(0.18f)
            val tp1Y = yFor(0.78f)
            drawLine(
                color = CrimsonBearish,
                start = Offset(stepX * 8f, slY),
                end = Offset(w, slY),
                strokeWidth = 1.6f
            )
            drawText(
                textMeasurer = textMeasurer,
                text = "SL BEYOND SWEEP WICK",
                topLeft = Offset(stepX * 8.2f, slY - 13.dp.toPx()),
                style = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 8.sp, color = CrimsonBearish, fontWeight = FontWeight.Bold)
            )
            drawLine(
                color = EmeraldBullish,
                start = Offset(stepX * 12f, tp1Y),
                end = Offset(w, tp1Y),
                strokeWidth = 1.6f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 4f))
            )
            drawText(
                textMeasurer = textMeasurer,
                text = "TP1 1:2 RR (MOVE SL -> BE)",
                topLeft = Offset(stepX * 9.5f, tp1Y - 13.dp.toPx()),
                style = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 8.sp, color = EmeraldBullish, fontWeight = FontWeight.Bold)
            )
        }

        // Draw revealed candles
        for (i in 0 until visibleEnd) {
            val c = LsmpTextbookCandles[i]
            val x = (i + 0.5f) * stepX
            val bull = c.c >= c.o
            val color = if (bull) EmeraldBullish else CrimsonBearish
            drawLine(
                color = color,
                start = Offset(x, yFor(c.h)),
                end = Offset(x, yFor(c.l)),
                strokeWidth = 1.8f
            )
            val top = yFor(max(c.o, c.c))
            val bot = yFor(min(c.o, c.c))
            drawRect(
                color = color,
                topLeft = Offset(x - bodyW / 2f, top),
                size = Size(bodyW, max(3f, bot - top))
            )
        }

        // Step 2+: Sweep Circle Marker on Index 8
        if (step >= 2) {
            val sx = 8.5f * stepX
            val sy = yFor(0.20f)
            drawCircle(color = GoldPrimary, radius = 6.dp.toPx(), center = Offset(sx, sy), style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.dp.toPx()))
            drawText(
                textMeasurer = textMeasurer,
                text = "SWEEP!",
                topLeft = Offset(sx - 16.dp.toPx(), sy + 6.dp.toPx()),
                style = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 8.sp, color = GoldPrimary, fontWeight = FontWeight.Bold)
            )
        }

        // Step 4: Entry Pill on Retest Candle (Index 12)
        if (step >= 4) {
            val ex = 12.5f * stepX
            val ey = yFor(0.49f)
            drawRoundRect(
                color = EmeraldBullish,
                topLeft = Offset(ex - 20.dp.toPx(), ey + 4.dp.toPx()),
                size = Size(40.dp.toPx(), 14.dp.toPx()),
                cornerRadius = CornerRadius(6f, 6f)
            )
            drawText(
                textMeasurer = textMeasurer,
                text = "ENTRY",
                topLeft = Offset(ex - 14.dp.toPx(), ey + 5.5.dp.toPx()),
                style = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 8.sp, color = ObsidianVoid, fontWeight = FontWeight.Bold)
            )
        }
    }
}
