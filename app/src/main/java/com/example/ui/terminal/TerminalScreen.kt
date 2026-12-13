package com.example.ui.terminal

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.Splitscreen
import androidx.compose.material.icons.rounded.TrendingDown
import androidx.compose.material.icons.rounded.TrendingFlat
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AssetQuote
import com.example.data.ChartMode
import com.example.data.MarketBias
import com.example.data.RiskAppetite
import com.example.data.SessionFilter
import com.example.data.SignalDirection
import com.example.data.SunnyPulseConfig
import com.example.data.SunnyPulseOverlay
import com.example.data.TechnicalAnalysisSummary
import com.example.data.Timeframe
import com.example.data.TradingAsset
import com.example.ui.TerminalUiState
import com.example.ui.charts.TradingChartPanel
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
import com.example.ui.theme.TerminalAppearanceConfig
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.roundToInt

@Composable
fun TerminalScreen(
    uiState: TerminalUiState,
    onSelectAsset: (TradingAsset) -> Unit,
    onSelectTimeframe: (Timeframe) -> Unit,
    onSelectPrimaryChartMode: (ChartMode) -> Unit,
    onSelectSecondaryChartMode: (ChartMode) -> Unit,
    onToggleSplitScreen: () -> Unit,
    onToggleLiveFeed: () -> Unit,
    onToggleSoundAndHaptics: () -> Unit,
    onUpdateAppearance: ((TerminalAppearanceConfig) -> TerminalAppearanceConfig) -> Unit,
    onResetAppearance: () -> Unit,
    onToggleSunnyPulse: (Boolean) -> Unit,
    onSelectRiskAppetite: (RiskAppetite) -> Unit,
    onSelectSessionFilter: (SessionFilter) -> Unit,
    onUpdateIndicatorPeriods: (Int?, Int?, Double?, Double?) -> Unit,
    onToggleIndicatorLayer: (Boolean?, Boolean?, Boolean?, Boolean?) -> Unit,
    onCustomizeIndicatorWithAi: (String) -> Unit,
    onDismissAiIndicatorError: () -> Unit,
    onOpenBirthdayCard: () -> Unit,
    onOpenAiTrader: () -> Unit,
    onAskTradyAnalyze: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showSettingsDialog by rememberSaveable { mutableStateOf(false) }

    if (showSettingsDialog) {
        TerminalSettingsDialog(
            appearance = uiState.appearanceConfig,
            soundAndHapticsEnabled = uiState.soundAndHapticsEnabled,
            onUpdateAppearance = onUpdateAppearance,
            onToggleSoundAndHaptics = onToggleSoundAndHaptics,
            onResetAppearance = onResetAppearance,
            onDismiss = { showSettingsDialog = false }
        )
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianVoid),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Institutional Top Bar with Quick Birthday Card Revisit, Settings & Split-Screen Controls
        item {
            TerminalTopHeader(
                isLiveRunning = uiState.isLiveFeedRunning,
                splitScreenEnabled = uiState.splitScreenEnabled,
                soundAndHapticsEnabled = uiState.soundAndHapticsEnabled,
                onToggleLiveFeed = onToggleLiveFeed,
                onToggleSplitScreen = onToggleSplitScreen,
                onToggleSoundAndHaptics = onToggleSoundAndHaptics,
                onOpenSettings = { showSettingsDialog = true },
                onOpenBirthdayCard = onOpenBirthdayCard
            )
        }

        // 2. Live Multi-Asset Ticker Selector Strip
        item {
            AssetTickerStrip(
                quotes = uiState.assetQuotes,
                selectedAsset = uiState.selectedAsset,
                onSelectAsset = onSelectAsset
            )
        }

        // 3. Active Spot Price Banner + Timeframe Strip
        item {
            ActiveAssetPriceHeader(
                asset = uiState.selectedAsset,
                quote = uiState.assetQuotes.find { it.asset == uiState.selectedAsset },
                selectedTimeframe = uiState.selectedTimeframe,
                onSelectTimeframe = onSelectTimeframe
            )
        }

        // 4. Graph Mode Selector Tabs
        item {
            ChartModeTabsRow(
                selectedMode = uiState.primaryChartMode,
                onSelectMode = onSelectPrimaryChartMode
            )
        }

        // 5. Primary Chart Canvas (+ Optional Split-Screen Secondary Chart)
        item {
            TradingChartPanel(
                asset = uiState.selectedAsset,
                mode = uiState.primaryChartMode,
                candles = uiState.candles,
                heikinAshiCandles = uiState.heikinAshiCandles,
                sunnyPulse = uiState.sunnyPulse,
                sunnyPulseConfig = uiState.sunnyPulseConfig,
                sunnyPulseEnabled = uiState.sunnyPulseEnabled,
                liquidityBands = uiState.liquidityBands,
                depthTopography = uiState.depthTopography,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (uiState.splitScreenEnabled) 250.dp else 310.dp)
                    .testTag("primary_trading_chart")
            )

            if (uiState.splitScreenEnabled) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "SPLIT-SCREEN SECONDARY VIEW",
                        style = MaterialTheme.typography.labelSmall,
                        color = GoldPrimary
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(ChartMode.entries) { mode ->
                            val selected = mode == uiState.secondaryChartMode
                            Surface(
                                onClick = { onSelectSecondaryChartMode(mode) },
                                shape = RoundedCornerShape(8.dp),
                                color = if (selected) GoldContainer else ObsidianSurfaceElevated,
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) GoldPrimary else ObsidianBorder
                                )
                            ) {
                                Text(
                                    text = mode.shortLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) GoldLight else TextSecondary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                TradingChartPanel(
                    asset = uiState.selectedAsset,
                    mode = uiState.secondaryChartMode,
                    candles = uiState.candles,
                    heikinAshiCandles = uiState.heikinAshiCandles,
                    sunnyPulse = uiState.sunnyPulse,
                    sunnyPulseConfig = uiState.sunnyPulseConfig,
                    sunnyPulseEnabled = uiState.sunnyPulseEnabled,
                    liquidityBands = uiState.liquidityBands,
                    depthTopography = uiState.depthTopography,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(235.dp)
                        .testTag("secondary_trading_chart")
                )
            }
        }

        // 6. Sunny Pulse Alpha + AI Indicator Customization Studio
        item {
            SunnyPulseAiStudioCard(
                asset = uiState.selectedAsset,
                enabled = uiState.sunnyPulseEnabled,
                config = uiState.sunnyPulseConfig,
                pulse = uiState.sunnyPulse,
                isAiTuning = uiState.isAiTuningIndicator,
                aiError = uiState.aiIndicatorError,
                onToggleEnabled = onToggleSunnyPulse,
                onSelectRisk = onSelectRiskAppetite,
                onSelectSession = onSelectSessionFilter,
                onUpdatePeriods = onUpdateIndicatorPeriods,
                onToggleLayer = onToggleIndicatorLayer,
                onCustomizeWithAi = onCustomizeIndicatorWithAi,
                onDismissAiError = onDismissAiIndicatorError
            )
        }

        // 7. Automated Real-Time Technical Analyst Panel + Quick AI Trader / Trady Actions
        uiState.technicals?.let { tech ->
            item {
                TechnicalAnalystCard(
                    asset = uiState.selectedAsset,
                    technicals = tech,
                    onOpenAiTrader = onOpenAiTrader,
                    onAskTradyAnalyze = onAskTradyAnalyze
                )
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun TerminalTopHeader(
    isLiveRunning: Boolean,
    splitScreenEnabled: Boolean,
    soundAndHapticsEnabled: Boolean,
    onToggleLiveFeed: () -> Unit,
    onToggleSplitScreen: () -> Unit,
    onToggleSoundAndHaptics: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenBirthdayCard: () -> Unit
) {
    val accent = MaterialTheme.colorScheme.primary
    val accentLight = MaterialTheme.colorScheme.onPrimaryContainer
    val accentContainer = MaterialTheme.colorScheme.primaryContainer

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "SUNNYQUANT",
                    style = MaterialTheme.typography.headlineSmall,
                    color = accent,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = if (isLiveRunning) EmeraldDim else ObsidianSurfaceElevated,
                    border = BorderStroke(
                        1.dp,
                        if (isLiveRunning) EmeraldBullish.copy(0.55f) else ObsidianBorder
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(if (isLiveRunning) EmeraldBullish else TextMuted)
                        )
                        Text(
                            text = if (isLiveRunning) "LIVE" else "PAUSED",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isLiveRunning) EmeraldBullish else TextSecondary
                        )
                    }
                }
            }
            Text(
                text = "VIP Institutional Multi-Asset Terminal",
                style = MaterialTheme.typography.bodySmall,
                color = TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(0.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onOpenSettings,
                modifier = Modifier.testTag("open_terminal_settings_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Settings,
                    contentDescription = "Chart & Theme Settings",
                    tint = accent
                )
            }
            IconButton(
                onClick = onToggleSoundAndHaptics,
                modifier = Modifier.testTag("toggle_sound_haptics_button")
            ) {
                Icon(
                    imageVector = if (soundAndHapticsEnabled) Icons.Rounded.VolumeUp else Icons.Rounded.VolumeOff,
                    contentDescription = if (soundAndHapticsEnabled) "Mute Sound and Haptics" else "Enable Sound and Haptics",
                    tint = if (soundAndHapticsEnabled) EmeraldBullish else TextMuted
                )
            }
            IconButton(
                onClick = onToggleLiveFeed,
                modifier = Modifier.testTag("toggle_live_feed_button")
            ) {
                Icon(
                    imageVector = if (isLiveRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = stringResource(R.string.cd_toggle_live_feed),
                    tint = TextPrimary
                )
            }
            IconButton(
                onClick = onToggleSplitScreen,
                modifier = Modifier.testTag("toggle_split_screen_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Splitscreen,
                    contentDescription = stringResource(R.string.cd_toggle_split_screen),
                    tint = if (splitScreenEnabled) accent else TextSecondary
                )
            }
            Surface(
                onClick = onOpenBirthdayCard,
                shape = RoundedCornerShape(12.dp),
                color = accentContainer,
                border = BorderStroke(1.dp, accent.copy(alpha = 0.6f)),
                modifier = Modifier.testTag("revisit_birthday_card_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CardGiftcard,
                        contentDescription = stringResource(R.string.cd_view_birthday_card),
                        tint = accent,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Card",
                        style = MaterialTheme.typography.labelSmall,
                        color = accentLight,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun AssetTickerStrip(
    quotes: List<AssetQuote>,
    selectedAsset: TradingAsset,
    onSelectAsset: (TradingAsset) -> Unit
) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        items(quotes, key = { it.asset.name }) { quote ->
            val selected = quote.asset == selectedAsset
            val isUp = quote.changePercent >= 0
            Surface(
                onClick = { onSelectAsset(quote.asset) },
                shape = RoundedCornerShape(14.dp),
                color = if (selected) ObsidianSurfaceElevated else ObsidianSurface,
                border = BorderStroke(
                    width = if (selected) 1.4.dp else 1.dp,
                    color = if (selected) GoldPrimary else ObsidianBorder
                ),
                modifier = Modifier.testTag("asset_chip_${quote.asset.name.lowercase()}")
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = quote.asset.symbol,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) GoldLight else TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = quote.asset.category,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = quote.asset.formatPrice(quote.price),
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TextPrimary
                        )
                        Text(
                            text = "${if (isUp) "+" else ""}${"%.2f".format(quote.changePercent)}%",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isUp) EmeraldBullish else CrimsonBearish
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ActiveAssetPriceHeader(
    asset: TradingAsset,
    quote: AssetQuote?,
    selectedTimeframe: Timeframe,
    onSelectTimeframe: (Timeframe) -> Unit
) {
    val price = quote?.price ?: asset.basePrice
    val pct = quote?.changePercent ?: 0.0
    val isUp = pct >= 0

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Column {
                Text(
                    text = asset.displayName,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = asset.formatPrice(price),
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (isUp) EmeraldDim else CrimsonDim
                    ) {
                        Text(
                            text = "${if (isUp) "▲ +" else "▼ "}${"%.2f".format(pct)}%",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isUp) EmeraldBullish else CrimsonBearish,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(Timeframe.entries) { tf ->
                val selected = tf == selectedTimeframe
                Surface(
                    onClick = { onSelectTimeframe(tf) },
                    shape = RoundedCornerShape(10.dp),
                    color = if (selected) GoldPrimary else ObsidianSurface,
                    border = BorderStroke(1.dp, if (selected) GoldPrimary else ObsidianBorder),
                    modifier = Modifier.testTag("timeframe_${tf.label.lowercase()}")
                ) {
                    Text(
                        text = tf.label,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (selected) ObsidianVoid else TextSecondary,
                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ChartModeTabsRow(
    selectedMode: ChartMode,
    onSelectMode: (ChartMode) -> Unit
) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(ChartMode.entries) { mode ->
            val selected = mode == selectedMode
            FilterChip(
                selected = selected,
                onClick = { onSelectMode(mode) },
                label = {
                    Text(
                        text = mode.label,
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = ObsidianSurfaceElevated,
                    selectedLabelColor = GoldLight,
                    containerColor = ObsidianSurface,
                    labelColor = TextSecondary
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = selected,
                    borderColor = ObsidianBorder,
                    selectedBorderColor = GoldPrimary
                ),
                modifier = Modifier.testTag("chart_mode_${mode.name.lowercase()}")
            )
        }
    }
}

@Composable
private fun SunnyPulseAiStudioCard(
    asset: TradingAsset,
    enabled: Boolean,
    config: SunnyPulseConfig,
    pulse: SunnyPulseOverlay,
    isAiTuning: Boolean,
    aiError: String?,
    onToggleEnabled: (Boolean) -> Unit,
    onSelectRisk: (RiskAppetite) -> Unit,
    onSelectSession: (SessionFilter) -> Unit,
    onUpdatePeriods: (Int?, Int?, Double?, Double?) -> Unit,
    onToggleLayer: (Boolean?, Boolean?, Boolean?, Boolean?) -> Unit,
    onCustomizeWithAi: (String) -> Unit,
    onDismissAiError: () -> Unit
) {
    val latestSignal = pulse.signals.lastOrNull()
    var aiPromptText by rememberSaveable { mutableStateOf("") }
    var showAdvancedStudio by rememberSaveable { mutableStateOf(false) }

    val quickAiGoals = listOf(
        "Tight Gold Scalper" to "Optimize Sunny Pulse for fast scalping with tighter ATR stops and responsive EMA ribbon",
        "London L-SMP Sniper" to "Calibrate for high-precision London Killzone liquidity sweeps and 15m reversals",
        "Smooth Swing Trend" to "Tune for conservative swing trend riding with wider ATR stop-loss bands and fewer false signals"
    )

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = ObsidianSurface,
        border = BorderStroke(
            1.dp,
            if (enabled) GoldPrimary.copy(alpha = 0.52f) else ObsidianBorder
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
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
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = GoldContainer,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Bolt,
                                contentDescription = null,
                                tint = GoldPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Column {
                        Text(
                            text = "${stringResource(R.string.sunny_pulse_title)} • AI",
                            style = MaterialTheme.typography.titleMedium,
                            color = GoldLight
                        )
                        Text(
                            text = "${config.presetName} • EMA ${config.emaFastPeriod}/${config.emaMidPeriod} • ATR ×${"%.1f".format(config.atrMultiplier)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = CyanLiquidity
                        )
                    }
                }
                Switch(
                    checked = enabled,
                    onCheckedChange = onToggleEnabled,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = ObsidianVoid,
                        checkedTrackColor = GoldPrimary,
                        uncheckedThumbColor = TextSecondary,
                        uncheckedTrackColor = ObsidianSurfaceElevated
                    ),
                    modifier = Modifier.testTag("sunny_pulse_switch")
                )
            }

            if (enabled) {
                // AI-Integrated Indicator Customizer Bar
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ObsidianSurfaceElevated,
                    border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.35f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = GoldPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "AI INDICATOR CUSTOMIZER (GEMINI)",
                                style = MaterialTheme.typography.labelSmall,
                                color = GoldLight,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        // Quick AI Calibration Chips
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(quickAiGoals) { (label, prompt) ->
                                Surface(
                                    onClick = { if (!isAiTuning) onCustomizeWithAi(prompt) },
                                    shape = RoundedCornerShape(50),
                                    color = GoldContainer,
                                    border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.45f)),
                                    modifier = Modifier.testTag("ai_ind_preset_${label.lowercase().replace(" ", "_")}")
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = GoldLight,
                                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }

                        // Custom Goal Prompt Input + AI Tune CTA
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = aiPromptText,
                                onValueChange = { aiPromptText = it },
                                placeholder = {
                                    Text(
                                        text = "e.g. Ultra-tight NY scalp for ${asset.symbol}…",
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
                                    .weight(1f)
                                    .testTag("ai_indicator_prompt_input")
                            )
                            Button(
                                onClick = {
                                    if (aiPromptText.isNotBlank()) {
                                        onCustomizeWithAi(aiPromptText)
                                        aiPromptText = ""
                                    } else {
                                        onCustomizeWithAi("Auto-optimize Sunny Pulse parameters for current ${asset.symbol} volatility and structure")
                                    }
                                },
                                enabled = !isAiTuning,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = GoldPrimary,
                                    contentColor = ObsidianVoid
                                ),
                                contentPadding = PaddingValues(horizontal = 14.dp),
                                modifier = Modifier
                                    .height(52.dp)
                                    .testTag("ai_indicator_tune_button")
                            ) {
                                if (isAiTuning) {
                                    CircularProgressIndicator(
                                        color = ObsidianVoid,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(16.dp)
                                    )
                                } else {
                                    Text("AI Tune", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        config.aiRationale?.let { rationale ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = EmeraldDim.copy(alpha = 0.55f),
                                border = BorderStroke(1.dp, EmeraldBullish.copy(alpha = 0.45f))
                            ) {
                                Text(
                                    text = "Gemini Calibration: $rationale",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextPrimary,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }

                        aiError?.let { err ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = CrimsonDim,
                                border = BorderStroke(1.dp, CrimsonBearish)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        modifier = Modifier.weight(1f),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = CrimsonBearish, modifier = Modifier.size(16.dp))
                                        Text(err, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                                    }
                                    IconButton(onClick = onDismissAiError, modifier = Modifier.size(28.dp)) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Dismiss", tint = GoldLight, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }

                // Risk Appetite Selector
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    RiskAppetite.entries.forEach { risk ->
                        val selected = risk == config.riskAppetite
                        Surface(
                            onClick = { onSelectRisk(risk) },
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) GoldContainer else ObsidianSurfaceElevated,
                            border = BorderStroke(1.dp, if (selected) GoldPrimary else ObsidianBorder),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("risk_${risk.name.lowercase()}")
                        ) {
                            Text(
                                text = risk.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) GoldLight else TextSecondary,
                                modifier = Modifier
                                    .padding(vertical = 9.dp)
                                    .fillMaxWidth(),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                // Killzone Session Filter
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(SessionFilter.entries) { session ->
                        val selected = session == config.sessionFilter
                        Surface(
                            onClick = { onSelectSession(session) },
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) EmeraldDim else ObsidianSurfaceElevated,
                            border = BorderStroke(
                                1.dp,
                                if (selected) EmeraldBullish else ObsidianBorder
                            ),
                            modifier = Modifier.testTag("session_${session.name.lowercase()}")
                        ) {
                            Text(
                                text = session.shortLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) EmeraldBullish else TextSecondary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                    }
                }

                // Expandable Manual Parameter Studio (Sliders + Layer Toggles)
                Surface(
                    onClick = { showAdvancedStudio = !showAdvancedStudio },
                    shape = RoundedCornerShape(10.dp),
                    color = ObsidianSurfaceElevated,
                    border = BorderStroke(1.dp, ObsidianBorder),
                    modifier = Modifier.testTag("toggle_manual_indicator_studio")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.Tune, contentDescription = null, tint = CyanLiquidity, modifier = Modifier.size(16.dp))
                            Text(
                                text = "Manual Parameter Sliders & Layers",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextPrimary
                            )
                        }
                        Icon(
                            imageVector = if (showAdvancedStudio) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = null,
                            tint = TextSecondary
                        )
                    }
                }

                AnimatedVisibility(visible = showAdvancedStudio) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        // Layer visibility toggle chips
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item {
                                LayerToggleChip("VWAP", config.showVwap) { onToggleLayer(!config.showVwap, null, null, null) }
                            }
                            item {
                                LayerToggleChip("EMA Ribbon", config.showEmaRibbon) { onToggleLayer(null, !config.showEmaRibbon, null, null) }
                            }
                            item {
                                LayerToggleChip("ATR Bands", config.showAtrBands) { onToggleLayer(null, null, !config.showAtrBands, null) }
                            }
                            item {
                                LayerToggleChip("Sweeps", config.showSweepMarkers) { onToggleLayer(null, null, null, !config.showSweepMarkers) }
                            }
                        }

                        ParameterSliderRow(
                            label = "EMA Fast Period",
                            valueDisplay = "${config.emaFastPeriod}",
                            value = config.emaFastPeriod.toFloat(),
                            range = 5f..18f,
                            onValueChange = { onUpdatePeriods(it.roundToInt(), null, null, null) }
                        )
                        ParameterSliderRow(
                            label = "EMA Mid Period",
                            valueDisplay = "${config.emaMidPeriod}",
                            value = config.emaMidPeriod.toFloat(),
                            range = 15f..40f,
                            onValueChange = { onUpdatePeriods(null, it.roundToInt(), null, null) }
                        )
                        ParameterSliderRow(
                            label = "ATR Stop Multiplier",
                            valueDisplay = "${"%.2f".format(config.atrMultiplier)}x",
                            value = config.atrMultiplier.toFloat(),
                            range = 0.85f..2.8f,
                            onValueChange = { onUpdatePeriods(null, null, it.toDouble(), null) }
                        )
                        ParameterSliderRow(
                            label = "Confluence Threshold",
                            valueDisplay = "${(config.signalSensitivity * 100).roundToInt()}%",
                            value = config.signalSensitivity.toFloat(),
                            range = 0.34f..0.86f,
                            onValueChange = { onUpdatePeriods(null, null, null, it.toDouble()) }
                        )
                    }
                }

                // Latest Triggered Signal Banner
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ObsidianSurfaceElevated,
                    border = BorderStroke(1.dp, ObsidianBorder)
                ) {
                    if (latestSignal != null) {
                        val isLong = latestSignal.direction == SignalDirection.LONG
                        val accent = if (isLong) EmeraldBullish else CrimsonBearish
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "LATEST SIGNAL • ${latestSignal.direction.name}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = accent,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${pulse.signals.size} signals active",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMuted
                                )
                            }
                            Text(
                                text = latestSignal.reason,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextPrimary
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("ENTRY ${asset.formatPrice(latestSignal.price)}", style = MaterialTheme.typography.labelSmall, color = GoldLight)
                                Text("SL ${asset.formatPrice(latestSignal.stopLoss)}", style = MaterialTheme.typography.labelSmall, color = CrimsonBearish)
                                Text("TP ${asset.formatPrice(latestSignal.takeProfit)}", style = MaterialTheme.typography.labelSmall, color = EmeraldBullish)
                            }
                        }
                    } else {
                        Text(
                            text = "No confluence signal inside ${config.sessionFilter.label}. Adjust AI Tune or switch to All Sessions.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LayerToggleChip(
    label: String,
    active: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        color = if (active) CyanLiquidity.copy(alpha = 0.16f) else ObsidianVoid,
        border = BorderStroke(1.dp, if (active) CyanLiquidity else ObsidianBorder)
    ) {
        Text(
            text = if (active) "✓ $label" else label,
            style = MaterialTheme.typography.labelSmall,
            color = if (active) CyanLiquidity else TextMuted,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun ParameterSliderRow(
    label: String,
    valueDisplay: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            Text(valueDisplay, style = MaterialTheme.typography.labelMedium, color = GoldLight, fontWeight = FontWeight.Bold)
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = GoldPrimary,
                activeTrackColor = GoldPrimary,
                inactiveTrackColor = ObsidianVoid
            )
        )
    }
}

@Composable
private fun TechnicalAnalystCard(
    asset: TradingAsset,
    technicals: TechnicalAnalysisSummary,
    onOpenAiTrader: () -> Unit,
    onAskTradyAnalyze: () -> Unit
) {
    val biasColor = when (technicals.bias) {
        MarketBias.BULLISH -> EmeraldBullish
        MarketBias.BEARISH -> CrimsonBearish
        MarketBias.CONSOLIDATION -> AmberNeutral
    }
    val biasIcon = when (technicals.bias) {
        MarketBias.BULLISH -> Icons.Rounded.TrendingUp
        MarketBias.BEARISH -> Icons.Rounded.TrendingDown
        MarketBias.CONSOLIDATION -> Icons.Rounded.TrendingFlat
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = ObsidianSurface,
        border = BorderStroke(1.dp, ObsidianBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "AUTOMATED TECHNICAL ANALYST",
                        style = MaterialTheme.typography.labelMedium,
                        color = GoldPrimary
                    )
                    Text(
                        text = "Live multi-factor telemetry scan",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted
                    )
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = biasColor.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, biasColor.copy(alpha = 0.55f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = biasIcon,
                            contentDescription = null,
                            tint = biasColor,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = technicals.bias.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = biasColor,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Momentum Conviction", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    Text(
                        text = "${technicals.biasStrength}%",
                        style = MaterialTheme.typography.labelMedium,
                        color = biasColor,
                        fontWeight = FontWeight.Bold
                    )
                }
                LinearProgressIndicator(
                    progress = { technicals.biasStrength / 100f },
                    color = biasColor,
                    trackColor = ObsidianSurfaceElevated,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(4.dp))
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricTile(
                    label = "RSI (14)",
                    value = "%.1f".format(technicals.rsi14),
                    subtext = when {
                        technicals.rsi14 >= 68 -> "Overbought"
                        technicals.rsi14 <= 32 -> "Oversold"
                        else -> "Healthy Momentum"
                    },
                    valueColor = when {
                        technicals.rsi14 >= 68 -> CrimsonBearish
                        technicals.rsi14 <= 32 -> EmeraldBullish
                        else -> TextPrimary
                    },
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    label = "MACD HIST",
                    value = "${if (technicals.macdHistogram >= 0) "+" else ""}${"%.4f".format(technicals.macdHistogram)}",
                    subtext = if (technicals.macdHistogram >= 0) "Bullish Impulse" else "Bearish Impulse",
                    valueColor = if (technicals.macdHistogram >= 0) EmeraldBullish else CrimsonBearish,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricTile(
                    label = "KEY SUPPORT",
                    value = asset.formatPrice(technicals.keySupport),
                    subtext = "Demand / Bid Liquidity",
                    valueColor = EmeraldBullish,
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    label = "KEY RESISTANCE",
                    value = asset.formatPrice(technicals.keyResistance),
                    subtext = "Supply / Ask Liquidity",
                    valueColor = CrimsonBearish,
                    modifier = Modifier.weight(1f)
                )
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = ObsidianSurfaceElevated,
                border = BorderStroke(1.dp, ObsidianBorder)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("EMA ALIGNMENT", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        Text(technicals.emaAlignmentLabel, style = MaterialTheme.typography.labelSmall, color = CyanLiquidity)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("EMA20: ${asset.formatPrice(technicals.ema20)}", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                        Text("EMA50: ${asset.formatPrice(technicals.ema50)}", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                        Text("EMA200: ${asset.formatPrice(technicals.ema200)}", style = MaterialTheme.typography.labelSmall, color = GoldLight)
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "DETECTED PRICE ACTION PATTERNS",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(technicals.detectedPatterns) { pattern ->
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = GoldContainer,
                            border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.45f))
                        ) {
                            Text(
                                text = pattern,
                                style = MaterialTheme.typography.labelSmall,
                                color = GoldLight,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onAskTradyAnalyze,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = GoldPrimary,
                        contentColor = ObsidianVoid
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("ask_trady_analyze_button")
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Ask Trady", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = onOpenAiTrader,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, EmeraldBullish.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("open_ai_trader_button")
                ) {
                    Icon(Icons.Rounded.SmartToy, contentDescription = null, tint = EmeraldBullish, modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("AI Trader", style = MaterialTheme.typography.labelLarge, color = EmeraldBullish, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun MetricTile(
    label: String,
    value: String,
    subtext: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = ObsidianSurfaceElevated,
        border = BorderStroke(1.dp, ObsidianBorder)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = TextMuted)
            Text(
                text = value,
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = valueColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtext,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
