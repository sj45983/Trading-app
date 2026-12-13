package com.example.ui.indicator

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AiOutcomePrediction
import com.example.data.BacktestReport
import com.example.data.Candle
import com.example.data.IndicatorLabInputs
import com.example.data.MarketBias
import com.example.data.QuantitativeOutcomeProjection
import com.example.data.Timeframe
import com.example.data.TradingAsset
import com.example.ui.TerminalUiState
import com.example.ui.theme.AmberNeutral
import com.example.ui.theme.CrimsonBearish
import com.example.ui.theme.CrimsonDim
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

@Composable
fun IndicatorLabScreen(
    uiState: TerminalUiState,
    onSelectAsset: (TradingAsset) -> Unit,
    onSelectTimeframe: (Timeframe) -> Unit,
    onToggleSyncLive: (Boolean) -> Unit,
    onUpdateInputs: (Boolean, (IndicatorLabInputs) -> IndicatorLabInputs) -> Unit,
    onApplyPreset: (String) -> Unit,
    onPredictWithAi: (String) -> Unit,
    onDismissAiError: () -> Unit,
    modifier: Modifier = Modifier
) {
    var scenarioNote by rememberSaveable { mutableStateOf("") }
    val inputs = uiState.labInputs
    val projection = uiState.labProjection
    val backtest = uiState.labBacktest

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianVoid),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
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
                                imageVector = Icons.Rounded.Insights,
                                contentDescription = null,
                                tint = GoldPrimary
                            )
                        }
                    }
                    Column {
                        Text(
                            text = "INTERACTIVE INDICATOR LAB",
                            style = MaterialTheme.typography.headlineSmall,
                            color = GoldLight,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Set Indicator Outputs • Backtest & Predict Real Outcome",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
            }
        }

        // 2. Quick Asset & Timeframe Strip
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(TradingAsset.entries) { asset ->
                        val selected = asset == uiState.selectedAsset
                        Surface(
                            onClick = { onSelectAsset(asset) },
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) GoldContainer else ObsidianSurface,
                            border = BorderStroke(1.dp, if (selected) GoldPrimary else ObsidianBorder),
                            modifier = Modifier.testTag("lab_asset_${asset.name.lowercase()}")
                        ) {
                            Text(
                                text = asset.symbol,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) GoldLight else TextSecondary,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(Timeframe.entries) { tf ->
                        val selected = tf == uiState.selectedTimeframe
                        Surface(
                            onClick = { onSelectTimeframe(tf) },
                            shape = RoundedCornerShape(8.dp),
                            color = if (selected) GoldPrimary else ObsidianSurface,
                            border = BorderStroke(1.dp, if (selected) GoldPrimary else ObsidianBorder)
                        ) {
                            Text(
                                text = tf.label,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) ObsidianVoid else TextSecondary,
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }

        // 3. Live Probabilistic 12-Bar Outcome Forecast Fan Chart
        if (projection != null) {
            item {
                OutcomeForecastCard(
                    asset = uiState.selectedAsset,
                    candles = uiState.candles,
                    projection = projection,
                    aiPrediction = uiState.labAiPrediction
                )
            }
        }

        // 4. Live Sync Toggle + Interactive Indicator Outputs Setter
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = ObsidianSurface,
                border = BorderStroke(1.dp, ObsidianBorder)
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
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = if (uiState.labSyncWithLiveChart) Icons.Rounded.Sync else Icons.Rounded.Tune,
                                contentDescription = null,
                                tint = if (uiState.labSyncWithLiveChart) EmeraldBullish else GoldPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Column {
                                Text(
                                    text = if (uiState.labSyncWithLiveChart) "SYNCED TO LIVE OUTPUTS" else "CUSTOM INDICATOR OUTPUTS",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (uiState.labSyncWithLiveChart) EmeraldBullish else GoldLight,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Drag any slider below to simulate exact outputs & predict outcome",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextMuted
                                )
                            }
                        }
                        Switch(
                            checked = uiState.labSyncWithLiveChart,
                            onCheckedChange = onToggleSyncLive,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = ObsidianVoid,
                                checkedTrackColor = EmeraldBullish,
                                uncheckedThumbColor = ObsidianVoid,
                                uncheckedTrackColor = GoldPrimary
                            ),
                            modifier = Modifier.testTag("lab_sync_live_switch")
                        )
                    }

                    // Scenario Quick-Test Chips
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            ScenarioChip("Oversold Sweep") { onApplyPreset("oversold_sweep") }
                        }
                        item {
                            ScenarioChip("Bull Breakout") { onApplyPreset("bull_breakout") }
                        }
                        item {
                            ScenarioChip("Overbought Top") { onApplyPreset("overbought_top") }
                        }
                    }

                    // 6 Core Real Indicator Output Sliders
                    IndicatorOutputSlider(
                        label = "RSI (14) Output",
                        valueText = "%.1f".format(inputs.rsi14),
                        hint = when {
                            inputs.rsi14 <= inputs.rsiOversoldLevel -> "Oversold Reversal Zone"
                            inputs.rsi14 >= inputs.rsiOverboughtLevel -> "Overbought Exhaustion"
                            else -> "Neutral / Trend"
                        },
                        value = inputs.rsi14.toFloat(),
                        range = 5f..95f,
                        accent = when {
                            inputs.rsi14 <= inputs.rsiOversoldLevel -> EmeraldBullish
                            inputs.rsi14 >= inputs.rsiOverboughtLevel -> CrimsonBearish
                            else -> GoldLight
                        },
                        testTag = "slider_rsi14",
                        onValueChange = { v -> onUpdateInputs(false) { it.copy(rsi14 = v.toDouble()) } }
                    )

                    IndicatorOutputSlider(
                        label = "MACD Histogram Impulse",
                        valueText = "%+.2f".format(inputs.macdHistogramNorm),
                        hint = if (inputs.macdHistogramNorm >= 0) "Bullish Momentum" else "Bearish Momentum",
                        value = inputs.macdHistogramNorm.toFloat(),
                        range = -1f..1f,
                        accent = if (inputs.macdHistogramNorm >= 0) EmeraldBullish else CrimsonBearish,
                        testTag = "slider_macd",
                        onValueChange = { v -> onUpdateInputs(false) { it.copy(macdHistogramNorm = v.toDouble()) } }
                    )

                    IndicatorOutputSlider(
                        label = "EMA (20/50/200) Trend Fan",
                        valueText = "%+.2f".format(inputs.emaTrendScore),
                        hint = when {
                            inputs.emaTrendScore > 0.35 -> "Bullish Stacked Fan"
                            inputs.emaTrendScore < -0.35 -> "Bearish Stacked Fan"
                            else -> "Flat / Choppy"
                        },
                        value = inputs.emaTrendScore.toFloat(),
                        range = -1f..1f,
                        accent = if (inputs.emaTrendScore >= 0) CyanLiquidity else CrimsonBearish,
                        testTag = "slider_ema_trend",
                        onValueChange = { v -> onUpdateInputs(false) { it.copy(emaTrendScore = v.toDouble()) } }
                    )

                    IndicatorOutputSlider(
                        label = "VWAP Deviation (%)",
                        valueText = "%+.2f%%".format(inputs.vwapDeviationPct),
                        hint = if (inputs.vwapDeviationPct >= 0) "Trading Above VWAP" else "Discount Below VWAP",
                        value = inputs.vwapDeviationPct.toFloat(),
                        range = -2f..2f,
                        accent = GoldPrimary,
                        testTag = "slider_vwap",
                        onValueChange = { v -> onUpdateInputs(false) { it.copy(vwapDeviationPct = v.toDouble()) } }
                    )

                    IndicatorOutputSlider(
                        label = "Volume Surge Ratio",
                        valueText = "%.2fx".format(inputs.volumeSurgeRatio),
                        hint = if (inputs.volumeSurgeRatio >= 1.5) "Institutional Spike" else "Normal Flow",
                        value = inputs.volumeSurgeRatio.toFloat(),
                        range = 0.4f..3.5f,
                        accent = CyanLiquidity,
                        testTag = "slider_volume_surge",
                        onValueChange = { v -> onUpdateInputs(false) { it.copy(volumeSurgeRatio = v.toDouble()) } }
                    )

                    IndicatorOutputSlider(
                        label = "Order-Book Bid Imbalance",
                        valueText = "${inputs.bidImbalancePct.toInt()}% Bids",
                        hint = if (inputs.bidImbalancePct >= 55) "Buyer Wall Dominant" else if (inputs.bidImbalancePct <= 45) "Seller Wall Dominant" else "Balanced Book",
                        value = inputs.bidImbalancePct.toFloat(),
                        range = 15f..85f,
                        accent = if (inputs.bidImbalancePct >= 50) EmeraldBullish else CrimsonBearish,
                        testTag = "slider_bid_imbalance",
                        onValueChange = { v -> onUpdateInputs(false) { it.copy(bidImbalancePct = v.toDouble()) } }
                    )

                    // Backtest Rule Thresholds
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ObsidianSurfaceElevated,
                        border = BorderStroke(1.dp, ObsidianBorder)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "BACKTEST TRIGGER THRESHOLDS",
                                style = MaterialTheme.typography.labelSmall,
                                color = GoldPrimary
                            )
                            IndicatorOutputSlider(
                                label = "RSI Oversold / Overbought Band",
                                valueText = "${inputs.rsiOversoldLevel.toInt()} / ${inputs.rsiOverboughtLevel.toInt()}",
                                hint = "Triggers historical long/short signals",
                                value = inputs.rsiOversoldLevel.toFloat(),
                                range = 20f..42f,
                                accent = GoldLight,
                                testTag = "slider_rsi_threshold",
                                onValueChange = { v ->
                                    val low = v.toDouble()
                                    val high = (100.0 - low).coerceIn(58.0, 80.0)
                                    onUpdateInputs(true) { it.copy(rsiOversoldLevel = low, rsiOverboughtLevel = high) }
                                }
                            )
                            IndicatorOutputSlider(
                                label = "Target Risk-to-Reward (R:R)",
                                valueText = "1 : ${"%.1f".format(inputs.targetRrRatio)}",
                                hint = "Applied to walk-forward backtest & target",
                                value = inputs.targetRrRatio.toFloat(),
                                range = 1.5f..4.5f,
                                accent = EmeraldBullish,
                                testTag = "slider_target_rr",
                                onValueChange = { v ->
                                    onUpdateInputs(true) { it.copy(targetRrRatio = v.toDouble()) }
                                }
                            )
                        }
                    }
                }
            }
        }

        // 5. Real Gemini AI Outcome Predictor Card
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = ObsidianSurface,
                border = BorderStroke(1.2.dp, GoldPrimary.copy(alpha = 0.55f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(20.dp))
                        Column {
                            Text(
                                text = "GEMINI AI OUTCOME PREDICTOR",
                                style = MaterialTheme.typography.titleSmall,
                                color = GoldLight,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Feeds your exact indicator outputs + 200-bar backtest into Gemini",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }

                    OutlinedTextField(
                        value = scenarioNote,
                        onValueChange = { scenarioNote = it },
                        placeholder = {
                            Text(
                                text = "Optional context (e.g. Pre-CPI NY Open session)…",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = GoldPrimary,
                            unfocusedBorderColor = ObsidianBorder,
                            focusedContainerColor = ObsidianVoid,
                            unfocusedContainerColor = ObsidianVoid,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("lab_ai_scenario_input")
                    )

                    Button(
                        onClick = { onPredictWithAi(scenarioNote) },
                        enabled = !uiState.isPredictingOutcome,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = GoldPrimary,
                            contentColor = ObsidianVoid
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("lab_predict_ai_button")
                    ) {
                        if (uiState.isPredictingOutcome) {
                            CircularProgressIndicator(
                                color = ObsidianVoid,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("Predicting Outcome from Outputs…", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        } else {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Predict Real Outcome with Gemini AI", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        }
                    }

                    uiState.labAiError?.let { err ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = CrimsonDim,
                            border = BorderStroke(1.dp, CrimsonBearish)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = CrimsonBearish)
                                    Text(err, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                                }
                                IconButton(onClick = onDismissAiError) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Dismiss", tint = GoldLight)
                                }
                            }
                        }
                    }

                    uiState.labAiPrediction?.let { aiPred ->
                        AiOutcomeResultBox(asset = uiState.selectedAsset, prediction = aiPred)
                    }
                }
            }
        }

        // 6. Real 200-Bar Walk-Forward Backtest Scorecard
        if (backtest != null) {
            item {
                WalkForwardBacktestCard(
                    asset = uiState.selectedAsset,
                    timeframe = uiState.selectedTimeframe,
                    report = backtest
                )
            }
        }

        item { Spacer(modifier = Modifier.height(14.dp)) }
    }
}

@Composable
private fun OutcomeForecastCard(
    asset: TradingAsset,
    candles: List<Candle>,
    projection: QuantitativeOutcomeProjection,
    aiPrediction: AiOutcomePrediction?
) {
    val activeBias = aiPrediction?.predictedDirection ?: projection.predictedBias
    val bullPct = aiPrediction?.bullishProb ?: projection.bullishProb
    val neutPct = aiPrediction?.neutralProb ?: projection.neutralProb
    val bearPct = aiPrediction?.bearishProb ?: projection.bearishProb
    val targetPrice = aiPrediction?.projectedTarget ?: projection.projectedTarget
    val invalidPrice = aiPrediction?.invalidationPrice ?: projection.invalidationPrice

    val biasColor = when (activeBias) {
        MarketBias.BULLISH -> EmeraldBullish
        MarketBias.BEARISH -> CrimsonBearish
        MarketBias.CONSOLIDATION -> AmberNeutral
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = ObsidianSurface,
        border = BorderStroke(1.dp, biasColor.copy(alpha = 0.5f))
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
                Column {
                    Text(
                        text = if (aiPrediction != null) "LIVE + GEMINI OUTCOME FORECAST" else "REAL-TIME QUANTITATIVE FORECAST",
                        style = MaterialTheme.typography.labelSmall,
                        color = GoldPrimary
                    )
                    Text(
                        text = "${activeBias.label} • Score ${"%+d".format(projection.compositeScore)}/100",
                        style = MaterialTheme.typography.titleMedium,
                        color = biasColor,
                        fontWeight = FontWeight.Bold
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "${if (projection.expectedMovePips >= 0) "+" else ""}${"%.1f".format(projection.expectedMovePips)} pips",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = biasColor
                    )
                    Text(
                        text = "12-Bar Expected Move",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                }
            }

            // 12-Bar Forecast Fan Canvas
            OutcomeForecastCanvas(
                asset = asset,
                recentCandles = candles.takeLast(18),
                projection = projection,
                targetOverride = targetPrice,
                invalidationOverride = invalidPrice,
                biasColor = biasColor,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(ObsidianVoid)
                    .testTag("outcome_forecast_canvas")
            )

            // 3-Way Probability Distribution Bar (Bull / Neutral / Bear)
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("BULL $bullPct%", style = MaterialTheme.typography.labelSmall, color = EmeraldBullish, fontWeight = FontWeight.Bold)
                    Text("RANGE $neutPct%", style = MaterialTheme.typography.labelSmall, color = AmberNeutral)
                    Text("BEAR $bearPct%", style = MaterialTheme.typography.labelSmall, color = CrimsonBearish, fontWeight = FontWeight.Bold)
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(9.dp)
                        .clip(RoundedCornerShape(5.dp))
                ) {
                    Box(modifier = Modifier.weight(bullPct.coerceAtLeast(1).toFloat()).fillMaxSize().background(EmeraldBullish))
                    Box(modifier = Modifier.weight(neutPct.coerceAtLeast(1).toFloat()).fillMaxSize().background(AmberNeutral))
                    Box(modifier = Modifier.weight(bearPct.coerceAtLeast(1).toFloat()).fillMaxSize().background(CrimsonBearish))
                }
            }

            // Projected Target & Invalidation Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("PROJECTED TARGET", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    Text(
                        text = asset.formatPrice(targetPrice),
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = EmeraldBullish
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("INVALIDATION LEVEL", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    Text(
                        text = asset.formatPrice(invalidPrice),
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = CrimsonBearish
                    )
                }
            }
        }
    }
}

@Composable
private fun OutcomeForecastCanvas(
    asset: TradingAsset,
    recentCandles: List<Candle>,
    projection: QuantitativeOutcomeProjection,
    targetOverride: Double,
    invalidationOverride: Double,
    biasColor: Color,
    modifier: Modifier = Modifier
) {
    val textMeasurer = rememberTextMeasurer()

    Canvas(modifier = modifier.padding(10.dp)) {
        if (recentCandles.isEmpty() || projection.forecastPath.isEmpty()) return@Canvas

        val w = size.width
        val h = size.height
        val histCount = recentCandles.size
        val futCount = projection.forecastPath.size - 1
        val totalSlots = (histCount + futCount).coerceAtLeast(1)
        val stepX = w / totalSlots.toFloat()

        var minP = min(
            recentCandles.minOf { it.low },
            projection.forecastPath.minOf { it.lowerBand }
        )
        var maxP = max(
            recentCandles.maxOf { it.high },
            projection.forecastPath.maxOf { it.upperBand }
        )
        minP = min(minP, min(targetOverride, invalidationOverride))
        maxP = max(maxP, max(targetOverride, invalidationOverride))
        val span = (maxP - minP).coerceAtLeast(asset.pipSize * 6)
        val pad = span * 0.08
        val pLow = minP - pad
        val pHigh = maxP + pad
        val pSpan = (pHigh - pLow).coerceAtLeast(1e-6)

        fun yFor(price: Double): Float = (((pHigh - price) / pSpan).toFloat() * h).coerceIn(4f, h - 4f)

        val splitX = (histCount - 0.5f) * stepX
        // Vertical NOW divider
        drawLine(
            color = GoldPrimary.copy(alpha = 0.55f),
            start = Offset(splitX, 0f),
            end = Offset(splitX, h),
            strokeWidth = 1.4f,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 5f))
        )

        // Draw recent historical candles
        val candleW = (stepX * 0.55f).coerceIn(3f, 10f)
        recentCandles.forEachIndexed { idx, c ->
            val x = (idx + 0.5f) * stepX
            val color = if (c.isBullish) EmeraldBullish.copy(alpha = 0.72f) else CrimsonBearish.copy(alpha = 0.72f)
            drawLine(color, Offset(x, yFor(c.high)), Offset(x, yFor(c.low)), strokeWidth = 1.4f)
            val top = min(yFor(c.open), yFor(c.close))
            val bodyH = max(2f, kotlin.math.abs(yFor(c.close) - yFor(c.open)))
            drawRect(color, Offset(x - candleW / 2f, top), androidx.compose.ui.geometry.Size(candleW, bodyH))
        }

        // Draw Forecast Probability Cone (Upper..Lower Volatility Envelope)
        val conePath = Path()
        val medianPath = Path()
        projection.forecastPath.forEachIndexed { idx, pt ->
            val x = splitX + idx * stepX
            val yMed = yFor(pt.medianPrice)
            val yUp = yFor(pt.upperBand)
            if (idx == 0) {
                conePath.moveTo(x, yUp)
                medianPath.moveTo(x, yMed)
            } else {
                conePath.lineTo(x, yUp)
                medianPath.lineTo(x, yMed)
            }
        }
        for (idx in projection.forecastPath.lastIndex downTo 0) {
            val pt = projection.forecastPath[idx]
            val x = splitX + idx * stepX
            conePath.lineTo(x, yFor(pt.lowerBand))
        }
        conePath.close()

        drawPath(
            path = conePath,
            brush = Brush.horizontalGradient(
                colors = listOf(biasColor.copy(alpha = 0.28f), biasColor.copy(alpha = 0.08f)),
                startX = splitX,
                endX = w
            )
        )
        drawPath(medianPath, color = biasColor, style = Stroke(width = 2.8f))

        // Target & Invalidation Lines across Forecast Zone
        val yTarget = yFor(targetOverride)
        val yInv = yFor(invalidationOverride)
        drawLine(
            color = EmeraldBullish.copy(alpha = 0.75f),
            start = Offset(splitX, yTarget),
            end = Offset(w, yTarget),
            strokeWidth = 1.3f,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 4f))
        )
        drawLine(
            color = CrimsonBearish.copy(alpha = 0.75f),
            start = Offset(splitX, yInv),
            end = Offset(w, yInv),
            strokeWidth = 1.3f,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 4f))
        )

        drawText(
            textMeasurer = textMeasurer,
            text = "NOW",
            topLeft = Offset((splitX - 12.dp.toPx()).coerceAtLeast(2f), 2f),
            style = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 8.sp, color = GoldLight, fontWeight = FontWeight.Bold)
        )
        drawText(
            textMeasurer = textMeasurer,
            text = "TP ${asset.formatPrice(targetOverride)}",
            topLeft = Offset(splitX + 6.dp.toPx(), (yTarget - 12.dp.toPx()).coerceIn(2f, h - 14.dp.toPx())),
            style = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 8.sp, color = EmeraldBullish, fontWeight = FontWeight.Bold)
        )
        drawText(
            textMeasurer = textMeasurer,
            text = "INV ${asset.formatPrice(invalidationOverride)}",
            topLeft = Offset(splitX + 6.dp.toPx(), (yInv + 2.dp.toPx()).coerceIn(2f, h - 14.dp.toPx())),
            style = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 8.sp, color = CrimsonBearish, fontWeight = FontWeight.Bold)
        )
    }
}

@Composable
private fun AiOutcomeResultBox(
    asset: TradingAsset,
    prediction: AiOutcomePrediction
) {
    val accent = when (prediction.predictedDirection) {
        MarketBias.BULLISH -> EmeraldBullish
        MarketBias.BEARISH -> CrimsonBearish
        MarketBias.CONSOLIDATION -> AmberNeutral
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = ObsidianSurfaceElevated,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.6f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "GEMINI VERDICT: ${prediction.predictedDirection.label}",
                    style = MaterialTheme.typography.labelLarge,
                    color = accent,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = prediction.horizonLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = CyanLiquidity
                )
            }

            Text(
                text = prediction.summary,
                style = MaterialTheme.typography.bodySmall,
                color = TextPrimary
            )

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("KEY INDICATOR DRIVERS", style = MaterialTheme.typography.labelSmall, color = GoldPrimary)
                prediction.keyDrivers.forEach { driver ->
                    Text("• $driver", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("AI TARGET: ${asset.formatPrice(prediction.projectedTarget)}", style = MaterialTheme.typography.labelSmall, color = EmeraldBullish, fontWeight = FontWeight.Bold)
                Text("INVALID: ${asset.formatPrice(prediction.invalidationPrice)}", style = MaterialTheme.typography.labelSmall, color = CrimsonBearish, fontWeight = FontWeight.Bold)
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = GoldContainer,
                border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.35f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(16.dp))
                    Text(prediction.riskWarning, style = MaterialTheme.typography.bodySmall, color = GoldLight)
                }
            }
        }
    }
}

@Composable
private fun WalkForwardBacktestCard(
    asset: TradingAsset,
    timeframe: Timeframe,
    report: BacktestReport
) {
    val netPositive = report.netReturnPct >= 0
    val curveColor = if (netPositive) EmeraldBullish else CrimsonBearish

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = ObsidianSurface,
        border = BorderStroke(1.dp, ObsidianBorder)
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
                Column {
                    Text("REAL WALK-FORWARD BACKTEST", style = MaterialTheme.typography.labelMedium, color = GoldPrimary)
                    Text("${report.sampleBars} historical ${timeframe.label} bars on ${asset.symbol}", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                }
                Text(
                    text = "${if (netPositive) "+" else ""}${"%.1f".format(report.netReturnPct)}%",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = curveColor
                )
            }

            // Equity Curve Sparkline Canvas
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(84.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(ObsidianVoid)
                    .padding(10.dp)
            ) {
                val pts = report.equityCurve
                if (pts.size < 2) return@Canvas
                val minEq = pts.minOrNull() ?: 95.0
                val maxEq = pts.maxOrNull() ?: 105.0
                val span = (maxEq - minEq).coerceAtLeast(0.5)
                val stepX = size.width / (pts.size - 1).toFloat()

                val linePath = Path()
                val fillPath = Path()
                pts.forEachIndexed { idx, eq ->
                    val x = idx * stepX
                    val y = size.height * (1f - ((eq - minEq) / span).toFloat())
                    if (idx == 0) {
                        linePath.moveTo(x, y)
                        fillPath.moveTo(x, size.height)
                        fillPath.lineTo(x, y)
                    } else {
                        linePath.lineTo(x, y)
                        fillPath.lineTo(x, y)
                    }
                    if (idx == pts.lastIndex) {
                        fillPath.lineTo(x, size.height)
                        fillPath.close()
                    }
                }
                drawPath(
                    fillPath,
                    brush = Brush.verticalGradient(listOf(curveColor.copy(alpha = 0.28f), Color.Transparent))
                )
                drawPath(linePath, color = curveColor, style = Stroke(width = 2.4f))
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                BacktestStat("TRADES", "${report.totalTrades}", TextPrimary)
                BacktestStat("WIN RATE", "${"%.1f".format(report.winRatePct)}%", EmeraldBullish)
                BacktestStat("PROFIT FACTOR", "%.2f".format(report.profitFactor), GoldLight)
                BacktestStat("EXPECTANCY", "${"%+.2f".format(report.expectancyR)}R", CyanLiquidity)
                BacktestStat("MAX DD", "-${"%.1f".format(report.maxDrawdownPct)}%", CrimsonBearish)
            }
        }
    }
}

@Composable
private fun BacktestStat(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextMuted)
        Text(
            text = value,
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = color
        )
    }
}

@Composable
private fun ScenarioChip(label: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = GoldContainer,
        border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.45f))
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = GoldLight,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
        )
    }
}

@Composable
private fun IndicatorOutputSlider(
    label: String,
    valueText: String,
    hint: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    accent: Color,
    testTag: String,
    onValueChange: (Float) -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Column {
                Text(label, style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                Text(hint, style = MaterialTheme.typography.labelSmall, color = TextMuted)
            }
            Text(
                text = valueText,
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = accent
            )
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = accent,
                activeTrackColor = accent,
                inactiveTrackColor = ObsidianSurfaceElevated
            ),
            modifier = Modifier.testTag(testTag)
        )
    }
}
