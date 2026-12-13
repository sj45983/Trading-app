package com.example.ui

import android.app.Application
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.ChatTurn
import com.example.ai.TradyRepository
import com.example.data.AiOutcomePrediction
import com.example.data.AiTradeAction
import com.example.data.AiTradeDecision
import com.example.data.AssetQuote
import com.example.data.BacktestReport
import com.example.data.Candle
import com.example.data.ChartMode
import com.example.data.ClosedTradeRecord
import com.example.data.DepthTopographySurface
import com.example.data.IndicatorLabInputs
import com.example.data.LiquidityBand
import com.example.data.MarketEngine
import com.example.data.OpenTradePosition
import com.example.data.PositionSizingResult
import com.example.data.QuantitativeOutcomeProjection
import com.example.data.RiskAppetite
import com.example.data.SessionFilter
import com.example.data.SignalDirection
import com.example.data.SunnyPulseConfig
import com.example.data.SunnyPulseOverlay
import com.example.data.TechnicalAnalysisSummary
import com.example.data.Timeframe
import com.example.data.TradingAsset
import com.example.data.UserPrefsRepository
import com.example.feedback.TactileAudioEngine
import com.example.ui.card.BirthdayCardConfig
import com.example.ui.theme.TerminalAppearanceConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

private const val TAG = "TerminalViewModel"
private const val INITIAL_PAPER_BALANCE = 25_000.0

enum class AppPhase { BIRTHDAY_CARD, WARPING, TERMINAL }

enum class TerminalTab(val label: String) {
    TERMINAL("Terminal"),
    INDICATOR_LAB("Indicator"),
    AI_TRADER("AI Trader"),
    TRADY("Trady"),
    PLAYBOOK("Playbook")
}

enum class TradyToolTab(val label: String) {
    COPILOT("AI Copilot"),
    CALCULATOR("Lot Calc"),
    PSYCHOLOGY("Mind Check")
}

sealed interface TradyStreamState {
    data object Idle : TradyStreamState
    data object Loading : TradyStreamState
    data class Streaming(val partialText: String) : TradyStreamState
    data class Error(val message: String) : TradyStreamState
}

data class PsychologyAnswers(
    val followsPlaybookPlan: Boolean? = null,
    val calmNoRevengeOrFomo: Boolean? = null,
    val riskStrictlyUnderOnePercent: Boolean? = null
) {
    val answeredCount: Int
        get() = listOf(followsPlaybookPlan, calmNoRevengeOrFomo, riskStrictlyUnderOnePercent).count { it != null }

    val yesCount: Int
        get() = listOf(followsPlaybookPlan, calmNoRevengeOrFomo, riskStrictlyUnderOnePercent).count { it == true }

    val allPassed: Boolean
        get() = answeredCount == 3 && yesCount == 3
}

data class TerminalUiState(
    val phase: AppPhase = AppPhase.BIRTHDAY_CARD,
    val activeTab: TerminalTab = TerminalTab.TERMINAL,
    val tradyToolTab: TradyToolTab = TradyToolTab.COPILOT,
    val sunnyPhotoPath: String? = null,
    val birthdayCardConfig: BirthdayCardConfig = BirthdayCardConfig(),
    val selectedAsset: TradingAsset = TradingAsset.XAUUSD,
    val selectedTimeframe: Timeframe = Timeframe.M15,
    val primaryChartMode: ChartMode = ChartMode.CANDLESTICK,
    val secondaryChartMode: ChartMode = ChartMode.DEPTH_3D_TOPOGRAPHY,
    val splitScreenEnabled: Boolean = false,
    val isLiveFeedRunning: Boolean = true,
    val soundAndHapticsEnabled: Boolean = true,
    val appearanceConfig: TerminalAppearanceConfig = TerminalAppearanceConfig(),
    // Sunny Pulse Alpha + AI Indicator Studio
    val sunnyPulseEnabled: Boolean = true,
    val sunnyPulseConfig: SunnyPulseConfig = SunnyPulseConfig(),
    val isAiTuningIndicator: Boolean = false,
    val aiIndicatorError: String? = null,
    // Market Series & Derived Analytics
    val candles: List<Candle> = emptyList(),
    val heikinAshiCandles: List<Candle> = emptyList(),
    val sunnyPulse: SunnyPulseOverlay = SunnyPulseOverlay(
        emptyList(), emptyList(), emptyList(), emptyList(),
        emptyList(), emptyList(), emptySet(), emptyList(), 0.0
    ),
    val technicals: TechnicalAnalysisSummary? = null,
    val liquidityBands: List<LiquidityBand> = emptyList(),
    val depthTopography: DepthTopographySurface? = null,
    val assetQuotes: List<AssetQuote> = emptyList(),
    // Autonomous AI Trader Paper Desk
    val paperBalance: Double = INITIAL_PAPER_BALANCE,
    val openPositions: List<OpenTradePosition> = emptyList(),
    val closedTrades: List<ClosedTradeRecord> = emptyList(),
    val latestAiDecision: AiTradeDecision? = null,
    val isAiTraderScanning: Boolean = false,
    val aiTraderError: String? = null,
    val aiAutoPilotEnabled: Boolean = false,
    val aiTraderStyle: String = "L-SMP Institutional",
    val aiExecutionLog: List<String> = listOf(
        "AI Trader Engine ready • Paper Account: $25,000.00 • Max Risk: 1.0%/trade"
    ),
    // Trady AI
    val tradyMessages: List<ChatTurn> = listOf(
        ChatTurn(
            isUser = false,
            text = "Happy Birthday, Sunny! Welcome to SunnyQuant 3D. I'm Trady — connected live to your chart telemetry, AI Indicator Studio, and AI Trader desk. Tap \"Analyze Current Setup\" or ask me anything."
        )
    ),
    val tradyStreamState: TradyStreamState = TradyStreamState.Idle,
    // Position Size Calculator
    val accountBalanceInput: String = "25000",
    val riskPercentInput: Float = 1.0f,
    val stopLossPipsInput: String = "20",
    val positionSizing: PositionSizingResult = MarketEngine.calculatePositionSize(25000.0, 1.0, 20.0, TradingAsset.XAUUSD),
    // Pre-trade psychology check
    val psychologyAnswers: PsychologyAnswers = PsychologyAnswers(),
    // Playbook & L-SMP Replay
    val completedPlaybookSteps: Set<Int> = emptySet(),
    val lsmpReplayStep: Int = 0,
    val isReplayAutoPlaying: Boolean = false,
    // Separate Interactive Indicator Lab & Outcome Predictor
    val labSyncWithLiveChart: Boolean = true,
    val labInputs: IndicatorLabInputs = IndicatorLabInputs(),
    val labProjection: QuantitativeOutcomeProjection? = null,
    val labBacktest: BacktestReport? = null,
    val labAiPrediction: AiOutcomePrediction? = null,
    val isPredictingOutcome: Boolean = false,
    val labAiError: String? = null
) {
    val totalUnrealizedPnl: Double get() = openPositions.sumOf { it.unrealizedPnl }
    val totalEquity: Double get() = paperBalance + totalUnrealizedPnl
    val totalRealizedPnl: Double get() = closedTrades.sumOf { it.realizedPnl }
    val winRatePercent: Int
        get() = if (closedTrades.isEmpty()) 0
        else ((closedTrades.count { it.realizedPnl > 0 } * 100.0) / closedTrades.size).toInt()
}

class TerminalViewModel(application: Application) : AndroidViewModel(application) {

    private val prefsRepo = UserPrefsRepository(application.applicationContext)
    private val tradyRepo = TradyRepository()
    private val feedbackEngine = TactileAudioEngine(application.applicationContext)

    private val _uiState = MutableStateFlow(TerminalUiState())
    val uiState: StateFlow<TerminalUiState> = _uiState.asStateFlow()

    private val candleCache = mutableMapOf<Pair<TradingAsset, Timeframe>, List<Candle>>()
    private var tickCounter = 0
    private var autoPilotCooldownTicks = 0
    private var replayJob: Job? = null
    private var tradyJob: Job? = null
    private var aiTuneJob: Job? = null
    private var aiTraderJob: Job? = null
    private var labPredictJob: Job? = null

    init {
        initializeMarketSeries()
        observeUserPrefs()
        startLiveMarketTicker()
    }

    private fun observeUserPrefs() {
        viewModelScope.launch {
            prefsRepo.sunnyPhotoPath.collect { path ->
                _uiState.update { it.copy(sunnyPhotoPath = path) }
            }
        }
        viewModelScope.launch {
            prefsRepo.completedPlaybookSteps.collect { steps ->
                _uiState.update { it.copy(completedPlaybookSteps = steps) }
            }
        }
        viewModelScope.launch {
            prefsRepo.birthdayCardConfig.collect { config ->
                _uiState.update { it.copy(birthdayCardConfig = config) }
            }
        }
        viewModelScope.launch {
            prefsRepo.appearanceConfig.collect { appearance ->
                _uiState.update { it.copy(appearanceConfig = appearance) }
            }
        }
    }

    private fun initializeMarketSeries() {
        val state = _uiState.value
        val initialQuotes = TradingAsset.entries.map { asset ->
            val series = MarketEngine.generateInitialSeries(asset, Timeframe.M15)
            candleCache[asset to Timeframe.M15] = series
            val openRef = series.first().open
            val lastClose = series.last().close
            val pct = ((lastClose - openRef) / openRef) * 100.0
            AssetQuote(asset, lastClose, pct)
        }
        val activeCandles = candleCache[state.selectedAsset to state.selectedTimeframe]
            ?: MarketEngine.generateInitialSeries(state.selectedAsset, state.selectedTimeframe)
        updateDerivedMarketState(activeCandles, initialQuotes)
    }

    private fun startLiveMarketTicker() {
        viewModelScope.launch {
            while (isActive) {
                delay(950L)
                val state = _uiState.value
                if (!state.isLiveFeedRunning) continue
                tickCounter++

                val activeKey = state.selectedAsset to state.selectedTimeframe
                val currentActive = candleCache[activeKey]
                    ?: MarketEngine.generateInitialSeries(state.selectedAsset, state.selectedTimeframe)
                val nextActive = MarketEngine.tickMarket(
                    candles = currentActive,
                    asset = state.selectedAsset,
                    timeframe = state.selectedTimeframe,
                    tickCount = tickCounter
                )
                candleCache[activeKey] = nextActive

                val updatedQuotes = state.assetQuotes.map { quote ->
                    if (quote.asset == state.selectedAsset) {
                        val refOpen = nextActive.first().open
                        val lastC = nextActive.last().close
                        val pct = ((lastC - refOpen) / refOpen) * 100.0
                        quote.copy(price = lastC, changePercent = pct)
                    } else {
                        val jitter = (kotlin.random.Random.nextDouble() - 0.495) *
                            quote.asset.basePrice * quote.asset.volatilityFactor * 0.18
                        val nextP = quote.asset.roundToTick((quote.price + jitter).coerceAtLeast(quote.asset.pipSize * 10))
                        val pct = ((nextP - quote.asset.basePrice) / quote.asset.basePrice) * 100.0
                        quote.copy(price = nextP, changePercent = pct)
                    }
                }

                updateDerivedMarketState(nextActive, updatedQuotes)
                manageOpenPositionsOnTick(updatedQuotes)

                // Autonomous AI Auto-Pilot loop (scans every ~14 ticks when enabled and under 3 positions)
                if (_uiState.value.aiAutoPilotEnabled) {
                    autoPilotCooldownTicks--
                    if (autoPilotCooldownTicks <= 0 &&
                        !_uiState.value.isAiTraderScanning &&
                        _uiState.value.openPositions.size < 3
                    ) {
                        autoPilotCooldownTicks = 14
                        scanWithAiTrader(autoExecute = true)
                    }
                }
            }
        }
    }

    private fun manageOpenPositionsOnTick(quotes: List<AssetQuote>) {
        val state = _uiState.value
        if (state.openPositions.isEmpty()) return

        val quoteMap = quotes.associateBy { it.asset }
        val remaining = mutableListOf<OpenTradePosition>()
        val newlyClosed = mutableListOf<ClosedTradeRecord>()
        val newLogs = mutableListOf<String>()
        var balanceDelta = 0.0
        var lockedBreakeven = false

        state.openPositions.forEach { pos ->
            val livePrice = quoteMap[pos.asset]?.price ?: pos.currentPrice
            val isLong = pos.direction == SignalDirection.LONG
            var updatedPos = pos.copy(currentPrice = livePrice)

            // Auto-move SL to breakeven when TP1 is hit
            val hitTp1 = if (isLong) livePrice >= pos.takeProfit1 else livePrice <= pos.takeProfit1
            if (hitTp1 && !updatedPos.isBreakevenLocked) {
                updatedPos = updatedPos.copy(stopLoss = pos.entryPrice, isBreakevenLocked = true)
                lockedBreakeven = true
                newLogs.add("TP1 reached on ${pos.asset.symbol} (${pos.direction.name}) — AI Trader locked SL to Breakeven.")
            }

            val hitSl = if (isLong) livePrice <= updatedPos.stopLoss else livePrice >= updatedPos.stopLoss
            val hitTp2 = if (isLong) livePrice >= updatedPos.takeProfit2 else livePrice <= updatedPos.takeProfit2

            if (hitSl || hitTp2) {
                val exitPrice = if (hitTp2) updatedPos.takeProfit2 else updatedPos.stopLoss
                val finalPos = updatedPos.copy(currentPrice = exitPrice)
                val pnl = finalPos.unrealizedPnl
                val reason = when {
                    hitTp2 -> "TP2 Target Hit"
                    updatedPos.isBreakevenLocked -> "Breakeven Stop"
                    else -> "Stop-Loss Hit"
                }
                balanceDelta += pnl
                newlyClosed.add(
                    ClosedTradeRecord(
                        id = pos.id,
                        asset = pos.asset,
                        direction = pos.direction,
                        entryPrice = pos.entryPrice,
                        exitPrice = exitPrice,
                        lotSize = pos.lotSize,
                        realizedPnl = pnl,
                        exitReason = reason
                    )
                )
                newLogs.add(
                    "Closed ${pos.asset.symbol} ${pos.direction.name} ($reason): ${if (pnl >= 0) "+" else ""}$${"%.2f".format(pnl)}"
                )
            } else {
                remaining.add(updatedPos)
            }
        }

        if (newlyClosed.isNotEmpty()) {
            val netClosed = newlyClosed.sumOf { it.realizedPnl }
            if (netClosed >= 0.0) {
                feedbackEngine.playTradeProfitCelebration()
            } else {
                feedbackEngine.playTradeStopOut()
            }
        } else if (lockedBreakeven) {
            feedbackEngine.playBreakevenLock()
        }

        _uiState.update { st ->
            st.copy(
                paperBalance = st.paperBalance + balanceDelta,
                openPositions = remaining,
                closedTrades = (newlyClosed + st.closedTrades).take(30),
                aiExecutionLog = (newLogs + st.aiExecutionLog).take(16)
            )
        }
    }

    private fun updateDerivedMarketState(
        candles: List<Candle>,
        quotes: List<AssetQuote> = _uiState.value.assetQuotes
    ) {
        val st = _uiState.value
        val ha = MarketEngine.computeHeikinAshi(candles)
        val pulse = MarketEngine.computeSunnyPulse(candles, st.sunnyPulseConfig)
        val tech = MarketEngine.analyzeTechnicals(candles, st.selectedAsset)
        val bands = MarketEngine.computeLiquidityBands(candles)
        val topo = MarketEngine.generateDepthTopography(candles, st.selectedAsset)
        val spot = candles.lastOrNull()?.close ?: st.selectedAsset.basePrice

        val nextLabInputs = if (st.labSyncWithLiveChart) {
            MarketEngine.extractLiveIndicatorInputs(candles, tech, pulse, topo, st.labInputs)
        } else {
            st.labInputs
        }
        val nextProjection = MarketEngine.computeQuantitativeProjection(
            asset = st.selectedAsset,
            spotPrice = spot,
            atr14 = tech.atr14,
            inputs = nextLabInputs
        )
        val nextBacktest = st.labBacktest ?: MarketEngine.runRealIndicatorBacktest(
            asset = st.selectedAsset,
            timeframe = st.selectedTimeframe,
            inputs = nextLabInputs
        )

        _uiState.update {
            it.copy(
                candles = candles,
                heikinAshiCandles = ha,
                sunnyPulse = pulse,
                technicals = tech,
                liquidityBands = bands,
                depthTopography = topo,
                assetQuotes = quotes,
                labInputs = nextLabInputs,
                labProjection = nextProjection,
                labBacktest = nextBacktest
            )
        }
    }

    // --- Navigation & Birthday Card Flow ---

    fun unlockTerminalWithWarp() {
        if (_uiState.value.phase != AppPhase.BIRTHDAY_CARD) return
        feedbackEngine.playBirthdayUnlockCelebration()
        viewModelScope.launch {
            _uiState.update { it.copy(phase = AppPhase.WARPING) }
            delay(1050L)
            _uiState.update { it.copy(phase = AppPhase.TERMINAL) }
        }
    }

    fun openBirthdayCard() {
        feedbackEngine.playCardFlip()
        _uiState.update { it.copy(phase = AppPhase.BIRTHDAY_CARD) }
    }

    fun toggleSoundAndHaptics() {
        val next = !_uiState.value.soundAndHapticsEnabled
        feedbackEngine.enabled = next
        _uiState.update { it.copy(soundAndHapticsEnabled = next) }
        if (next) {
            feedbackEngine.playConfirmationChime()
        }
    }

    fun onCardFlipFeedback() = feedbackEngine.playCardFlip()

    fun onCardTiltTickFeedback() = feedbackEngine.playCardTiltTick()

    fun onCardConfirmationFeedback() = feedbackEngine.playConfirmationChime()

    fun selectTab(tab: TerminalTab) {
        _uiState.update { it.copy(activeTab = tab) }
    }

    fun selectTradyToolTab(tab: TradyToolTab) {
        _uiState.update { it.copy(tradyToolTab = tab) }
    }

    fun saveSunnyPhoto(uri: Uri) {
        viewModelScope.launch {
            val saved = prefsRepo.saveSunnyPhoto(uri)
            if (saved != null) {
                feedbackEngine.playConfirmationChime()
            }
        }
    }

    // --- Market & Chart Controls ---

    fun selectAsset(asset: TradingAsset) {
        val tf = _uiState.value.selectedTimeframe
        val series = candleCache.getOrPut(asset to tf) {
            MarketEngine.generateInitialSeries(asset, tf)
        }
        _uiState.update { it.copy(selectedAsset = asset, labBacktest = null, labAiPrediction = null) }
        recalcPositionSizing(asset = asset)
        updateDerivedMarketState(series)
    }

    fun selectTimeframe(timeframe: Timeframe) {
        val asset = _uiState.value.selectedAsset
        val series = candleCache.getOrPut(asset to timeframe) {
            MarketEngine.generateInitialSeries(asset, timeframe)
        }
        _uiState.update { it.copy(selectedTimeframe = timeframe, labBacktest = null, labAiPrediction = null) }
        updateDerivedMarketState(series)
    }

    fun selectPrimaryChartMode(mode: ChartMode) {
        _uiState.update { state ->
            val nextSecondary = if (mode == state.secondaryChartMode) {
                ChartMode.entries.first { it != mode }
            } else {
                state.secondaryChartMode
            }
            state.copy(primaryChartMode = mode, secondaryChartMode = nextSecondary)
        }
    }

    fun selectSecondaryChartMode(mode: ChartMode) {
        _uiState.update { it.copy(secondaryChartMode = mode) }
    }

    fun toggleSplitScreen() {
        _uiState.update { it.copy(splitScreenEnabled = !it.splitScreenEnabled) }
    }

    fun toggleLiveFeed() {
        _uiState.update { it.copy(isLiveFeedRunning = !it.isLiveFeedRunning) }
    }

    // --- Sunny Pulse Alpha & AI Indicator Studio ---

    fun toggleSunnyPulse(enabled: Boolean) {
        _uiState.update { it.copy(sunnyPulseEnabled = enabled) }
    }

    fun setRiskAppetite(risk: RiskAppetite) {
        updateSunnyPulseConfig { cfg ->
            cfg.copy(
                riskAppetite = risk,
                atrMultiplier = risk.atrMultiplier,
                signalSensitivity = risk.signalSensitivity,
                presetName = "${risk.label} Preset",
                aiRationale = null
            )
        }
    }

    fun setSessionFilter(session: SessionFilter) {
        updateSunnyPulseConfig { it.copy(sessionFilter = session) }
    }

    fun updateIndicatorPeriods(fast: Int? = null, mid: Int? = null, atrMult: Double? = null, sensitivity: Double? = null) {
        updateSunnyPulseConfig { cfg ->
            val nextFast = (fast ?: cfg.emaFastPeriod).coerceIn(5, 18)
            val nextMid = (mid ?: cfg.emaMidPeriod).coerceIn(nextFast + 2, 42)
            cfg.copy(
                emaFastPeriod = nextFast,
                emaMidPeriod = nextMid,
                atrMultiplier = (atrMult ?: cfg.atrMultiplier).coerceIn(0.8, 3.0),
                signalSensitivity = (sensitivity ?: cfg.signalSensitivity).coerceIn(0.32, 0.88),
                presetName = "Custom Manual Calibration"
            )
        }
    }

    fun toggleIndicatorLayer(
        vwap: Boolean? = null,
        ribbon: Boolean? = null,
        atrBands: Boolean? = null,
        sweeps: Boolean? = null
    ) {
        updateSunnyPulseConfig { cfg ->
            cfg.copy(
                showVwap = vwap ?: cfg.showVwap,
                showEmaRibbon = ribbon ?: cfg.showEmaRibbon,
                showAtrBands = atrBands ?: cfg.showAtrBands,
                showSweepMarkers = sweeps ?: cfg.showSweepMarkers
            )
        }
    }

    private fun updateSunnyPulseConfig(transform: (SunnyPulseConfig) -> SunnyPulseConfig) {
        val nextCfg = transform(_uiState.value.sunnyPulseConfig)
        val candles = _uiState.value.candles
        val nextPulse = if (candles.isNotEmpty()) {
            MarketEngine.computeSunnyPulse(candles, nextCfg)
        } else {
            _uiState.value.sunnyPulse
        }
        _uiState.update { it.copy(sunnyPulseConfig = nextCfg, sunnyPulse = nextPulse) }
    }

    fun customizeIndicatorWithAi(goalPrompt: String) {
        val trimmed = goalPrompt.trim()
        if (trimmed.isEmpty()) return
        val state = _uiState.value
        val tech = state.technicals ?: return
        val spot = state.candles.lastOrNull()?.close ?: state.selectedAsset.basePrice

        val contextBlock = tradyRepo.buildMarketContextBlock(
            asset = state.selectedAsset,
            timeframe = state.selectedTimeframe,
            spotPrice = spot,
            analysis = tech,
            pulse = state.sunnyPulse,
            pulseEnabled = true,
            config = state.sunnyPulseConfig
        )

        aiTuneJob?.cancel()
        aiTuneJob = viewModelScope.launch {
            _uiState.update { it.copy(isAiTuningIndicator = true, aiIndicatorError = null, sunnyPulseEnabled = true) }
            try {
                val tuned = tradyRepo.customizeIndicatorWithAi(trimmed, contextBlock)
                updateSunnyPulseConfig { cfg ->
                    cfg.copy(
                        emaFastPeriod = tuned.emaFastPeriod,
                        emaMidPeriod = tuned.emaMidPeriod,
                        emaSlowPeriod = tuned.emaSlowPeriod,
                        atrMultiplier = tuned.atrMultiplier,
                        signalSensitivity = tuned.signalSensitivity,
                        sessionFilter = tuned.recommendedSession,
                        riskAppetite = tuned.recommendedRisk,
                        presetName = tuned.presetName,
                        aiRationale = tuned.rationale
                    )
                }
                _uiState.update { it.copy(isAiTuningIndicator = false) }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI indicator tuning timed out", e)
                _uiState.update {
                    it.copy(
                        isAiTuningIndicator = false,
                        aiIndicatorError = "AI calibration timed out. Please retry."
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI indicator tuning failed", e)
                _uiState.update {
                    it.copy(
                        isAiTuningIndicator = false,
                        aiIndicatorError = e.localizedMessage ?: "Unable to tune indicator right now."
                    )
                }
            }
        }
    }

    fun dismissAiIndicatorError() {
        _uiState.update { it.copy(aiIndicatorError = null) }
    }

    // --- Autonomous AI Trader Execution Desk ---

    fun setAiTraderStyle(style: String) {
        _uiState.update { it.copy(aiTraderStyle = style) }
    }

    fun toggleAiAutoPilot(enabled: Boolean) {
        autoPilotCooldownTicks = if (enabled) 2 else 0
        _uiState.update { st ->
            val msg = if (enabled) {
                "AI Auto-Pilot ENGAGED (${st.aiTraderStyle}) — scanning ${st.selectedAsset.symbol} live."
            } else {
                "AI Auto-Pilot PAUSED — manual execution mode active."
            }
            st.copy(
                aiAutoPilotEnabled = enabled,
                aiExecutionLog = (listOf(msg) + st.aiExecutionLog).take(16)
            )
        }
    }

    fun scanWithAiTrader(autoExecute: Boolean = false) {
        val state = _uiState.value
        val tech = state.technicals ?: return
        val spot = state.candles.lastOrNull()?.close ?: state.selectedAsset.basePrice

        val contextBlock = tradyRepo.buildMarketContextBlock(
            asset = state.selectedAsset,
            timeframe = state.selectedTimeframe,
            spotPrice = spot,
            analysis = tech,
            pulse = state.sunnyPulse,
            pulseEnabled = state.sunnyPulseEnabled,
            config = state.sunnyPulseConfig
        )

        aiTraderJob?.cancel()
        aiTraderJob = viewModelScope.launch {
            _uiState.update { it.copy(isAiTraderScanning = true, aiTraderError = null) }
            try {
                val decision = tradyRepo.evaluateAiTrade(
                    asset = state.selectedAsset,
                    timeframe = state.selectedTimeframe,
                    spotPrice = spot,
                    atr14 = tech.atr14,
                    equity = state.totalEquity,
                    contextBlock = contextBlock,
                    strategyMode = state.aiTraderStyle
                )
                _uiState.update { st ->
                    val logEntry = "AI Scan ${decision.asset.symbol}: ${decision.action.name} (${decision.confidence}% conf) • ${decision.setupTag}"
                    st.copy(
                        latestAiDecision = decision,
                        isAiTraderScanning = false,
                        aiExecutionLog = (listOf(logEntry) + st.aiExecutionLog).take(16)
                    )
                }
                if (autoExecute && decision.action != AiTradeAction.HOLD && decision.confidence >= 62) {
                    executeAiDecision(decision)
                } else {
                    feedbackEngine.playConfirmationChime()
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI Trader scan timed out", e)
                _uiState.update {
                    it.copy(
                        isAiTraderScanning = false,
                        aiTraderError = "AI Trader scan timed out. Please try again."
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI Trader scan failed", e)
                _uiState.update {
                    it.copy(
                        isAiTraderScanning = false,
                        aiTraderError = e.localizedMessage ?: "AI Trader scan failed."
                    )
                }
            }
        }
    }

    fun executeAiDecision(decision: AiTradeDecision) {
        if (decision.action == AiTradeAction.HOLD) return
        val direction = if (decision.action == AiTradeAction.BUY) SignalDirection.LONG else SignalDirection.SHORT
        val spot = _uiState.value.assetQuotes.find { it.asset == decision.asset }?.price ?: decision.entryPrice
        val newPosition = OpenTradePosition(
            id = System.currentTimeMillis(),
            asset = decision.asset,
            direction = direction,
            entryPrice = spot,
            currentPrice = spot,
            stopLoss = decision.stopLoss,
            takeProfit1 = decision.takeProfit1,
            takeProfit2 = decision.takeProfit2,
            lotSize = decision.lotSize,
            setupTag = decision.setupTag
        )
        feedbackEngine.playTradeExecuted(isLong = direction == SignalDirection.LONG)
        _uiState.update { st ->
            val logEntry = "EXECUTED ${direction.name} ${decision.asset.symbol} (${"%.2f".format(decision.lotSize)} lots) @ ${decision.asset.formatPrice(spot)}"
            st.copy(
                openPositions = listOf(newPosition) + st.openPositions,
                aiExecutionLog = (listOf(logEntry) + st.aiExecutionLog).take(16)
            )
        }
    }

    fun movePositionToBreakeven(positionId: Long) {
        feedbackEngine.playBreakevenLock()
        _uiState.update { st ->
            val updated = st.openPositions.map { pos ->
                if (pos.id == positionId) pos.copy(stopLoss = pos.entryPrice, isBreakevenLocked = true) else pos
            }
            st.copy(openPositions = updated)
        }
    }

    fun closePositionManually(positionId: Long) {
        val state = _uiState.value
        val pos = state.openPositions.find { it.id == positionId } ?: return
        val pnl = pos.unrealizedPnl
        if (pnl >= 0.0) {
            feedbackEngine.playTradeProfitCelebration()
        } else {
            feedbackEngine.playTradeStopOut()
        }
        val closed = ClosedTradeRecord(
            id = pos.id,
            asset = pos.asset,
            direction = pos.direction,
            entryPrice = pos.entryPrice,
            exitPrice = pos.currentPrice,
            lotSize = pos.lotSize,
            realizedPnl = pnl,
            exitReason = "Manual Close"
        )
        _uiState.update { st ->
            val logEntry = "Closed ${pos.asset.symbol} ${pos.direction.name} manually: ${if (pnl >= 0) "+" else ""}$${"%.2f".format(pnl)}"
            st.copy(
                paperBalance = st.paperBalance + pnl,
                openPositions = st.openPositions.filterNot { it.id == positionId },
                closedTrades = (listOf(closed) + st.closedTrades).take(30),
                aiExecutionLog = (listOf(logEntry) + st.aiExecutionLog).take(16)
            )
        }
    }

    fun resetPaperPortfolio() {
        _uiState.update { st ->
            st.copy(
                paperBalance = INITIAL_PAPER_BALANCE,
                openPositions = emptyList(),
                closedTrades = emptyList(),
                latestAiDecision = null,
                aiAutoPilotEnabled = false,
                aiExecutionLog = listOf("Paper portfolio reset to $25,000.00 • Ready for fresh session.")
            )
        }
    }

    fun dismissAiTraderError() {
        _uiState.update { it.copy(aiTraderError = null) }
    }

    // --- Trady AI Copilot ---

    fun askTradyToAnalyzeSetup() {
        _uiState.update {
            it.copy(
                activeTab = TerminalTab.TRADY,
                tradyToolTab = TradyToolTab.COPILOT
            )
        }
        sendMessageToTrady(
            "Analyze the current ${_uiState.value.selectedAsset.symbol} (${_uiState.value.selectedTimeframe.label}) setup. Give me Market Structure, Liquidity Levels, Entry Zone, Stop Loss, TP1 (1:2 RR), TP2, and Sunny Pulse confluence."
        )
    }

    fun sendMessageToTrady(prompt: String) {
        val trimmed = prompt.trim()
        if (trimmed.isEmpty()) return

        val state = _uiState.value
        val tech = state.technicals ?: return
        val spot = state.candles.lastOrNull()?.close ?: state.selectedAsset.basePrice

        val contextBlock = tradyRepo.buildMarketContextBlock(
            asset = state.selectedAsset,
            timeframe = state.selectedTimeframe,
            spotPrice = spot,
            analysis = tech,
            pulse = state.sunnyPulse,
            pulseEnabled = state.sunnyPulseEnabled,
            config = state.sunnyPulseConfig
        )

        val priorHistory = state.tradyMessages
        _uiState.update {
            it.copy(
                tradyMessages = it.tradyMessages + ChatTurn(isUser = true, text = trimmed),
                tradyStreamState = TradyStreamState.Loading
            )
        }

        tradyJob?.cancel()
        tradyJob = viewModelScope.launch {
            try {
                val reply = tradyRepo.streamTradyReply(
                    history = priorHistory,
                    userPrompt = trimmed,
                    contextBlock = contextBlock,
                    onChunk = { partial ->
                        _uiState.update {
                            it.copy(tradyStreamState = TradyStreamState.Streaming(partial))
                        }
                    }
                )
                if (reply.isNotBlank()) {
                    _uiState.update {
                        it.copy(
                            tradyMessages = it.tradyMessages + ChatTurn(isUser = false, text = reply),
                            tradyStreamState = TradyStreamState.Idle
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(tradyStreamState = TradyStreamState.Error("Trady returned an empty response. Please try again."))
                    }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Trady request timed out after fallback", e)
                _uiState.update {
                    it.copy(tradyStreamState = TradyStreamState.Error("Request timed out while contacting Gemini. Please retry."))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Trady AI inference failed", e)
                _uiState.update {
                    it.copy(
                        tradyStreamState = TradyStreamState.Error(
                            e.localizedMessage ?: "Unable to reach Trady AI right now."
                        )
                    )
                }
            }
        }
    }

    fun dismissTradyError() {
        _uiState.update { it.copy(tradyStreamState = TradyStreamState.Idle) }
    }

    // --- Position Size Calculator ---

    fun updateAccountBalance(value: String) {
        val sanitized = value.filter { it.isDigit() || it == '.' }.take(10)
        _uiState.update { it.copy(accountBalanceInput = sanitized) }
        recalcPositionSizing(balanceStr = sanitized)
    }

    fun updateRiskPercent(percent: Float) {
        val clamped = (kotlin.math.round(percent * 4f) / 4f).coerceIn(0.25f, 5.0f)
        _uiState.update { it.copy(riskPercentInput = clamped) }
        recalcPositionSizing(riskPct = clamped)
    }

    fun updateStopLossPips(value: String) {
        val sanitized = value.filter { it.isDigit() || it == '.' }.take(6)
        _uiState.update { it.copy(stopLossPipsInput = sanitized) }
        recalcPositionSizing(slStr = sanitized)
    }

    private fun recalcPositionSizing(
        balanceStr: String = _uiState.value.accountBalanceInput,
        riskPct: Float = _uiState.value.riskPercentInput,
        slStr: String = _uiState.value.stopLossPipsInput,
        asset: TradingAsset = _uiState.value.selectedAsset
    ) {
        val bal = balanceStr.toDoubleOrNull() ?: 0.0
        val sl = slStr.toDoubleOrNull() ?: 1.0
        val result = MarketEngine.calculatePositionSize(bal, riskPct.toDouble(), sl, asset)
        _uiState.update { it.copy(positionSizing = result) }
    }

    // --- Pre-Trade Psychology Check ---

    fun setPsychologyAnswer(questionIndex: Int, answer: Boolean) {
        _uiState.update { state ->
            val current = state.psychologyAnswers
            val next = when (questionIndex) {
                0 -> current.copy(followsPlaybookPlan = answer)
                1 -> current.copy(calmNoRevengeOrFomo = answer)
                else -> current.copy(riskStrictlyUnderOnePercent = answer)
            }
            state.copy(psychologyAnswers = next)
        }
    }

    fun resetPsychologyCheck() {
        _uiState.update { it.copy(psychologyAnswers = PsychologyAnswers()) }
    }

    // --- Playbook & L-SMP 15m Replay Simulator ---

    fun togglePlaybookStep(stepId: Int) {
        viewModelScope.launch {
            prefsRepo.togglePlaybookStep(stepId)
        }
    }

    fun setLsmpReplayStep(step: Int) {
        replayJob?.cancel()
        _uiState.update {
            it.copy(
                lsmpReplayStep = step.coerceIn(0, 4),
                isReplayAutoPlaying = false
            )
        }
    }

    fun startLsmpReplay() {
        replayJob?.cancel()
        replayJob = viewModelScope.launch {
            _uiState.update { it.copy(isReplayAutoPlaying = true, lsmpReplayStep = 1) }
            for (step in 2..4) {
                delay(1800L)
                _uiState.update { it.copy(lsmpReplayStep = step) }
            }
            _uiState.update { it.copy(isReplayAutoPlaying = false) }
        }
    }

    // --- Separate Interactive Indicator Lab & Real Outcome Predictor ---

    fun toggleLabSyncWithLive(syncLive: Boolean) {
        val st = _uiState.value
        val tech = st.technicals
        val nextInputs = if (syncLive && tech != null) {
            MarketEngine.extractLiveIndicatorInputs(st.candles, tech, st.sunnyPulse, st.depthTopography, st.labInputs)
        } else {
            st.labInputs
        }
        recomputeLabModels(nextInputs, syncLive = syncLive, recomputeBacktest = false)
    }

    fun updateLabInputs(
        recomputeBacktest: Boolean = false,
        transform: (IndicatorLabInputs) -> IndicatorLabInputs
    ) {
        val nextInputs = transform(_uiState.value.labInputs)
        // Manually editing an output switches into Custom Input Mode so live ticks don't overwrite the user's values
        recomputeLabModels(nextInputs, syncLive = false, recomputeBacktest = recomputeBacktest)
    }

    fun applyLabScenarioPreset(presetName: String) {
        val next = when (presetName) {
            "oversold_sweep" -> _uiState.value.labInputs.copy(
                rsi14 = 24.5,
                macdHistogramNorm = 0.42,
                vwapDeviationPct = -0.85,
                emaTrendScore = 0.35,
                volumeSurgeRatio = 2.45,
                bidImbalancePct = 74.0
            )
            "bull_breakout" -> _uiState.value.labInputs.copy(
                rsi14 = 61.0,
                macdHistogramNorm = 0.78,
                vwapDeviationPct = 0.48,
                emaTrendScore = 0.90,
                volumeSurgeRatio = 2.15,
                bidImbalancePct = 69.0
            )
            else -> _uiState.value.labInputs.copy(
                rsi14 = 79.5,
                macdHistogramNorm = -0.62,
                vwapDeviationPct = 1.45,
                emaTrendScore = -0.55,
                volumeSurgeRatio = 1.95,
                bidImbalancePct = 28.0
            )
        }
        recomputeLabModels(next, syncLive = false, recomputeBacktest = true)
    }

    private fun recomputeLabModels(
        inputs: IndicatorLabInputs,
        syncLive: Boolean,
        recomputeBacktest: Boolean
    ) {
        val st = _uiState.value
        val spot = st.candles.lastOrNull()?.close ?: st.selectedAsset.basePrice
        val atr = st.technicals?.atr14 ?: (st.selectedAsset.pipSize * 14)
        val projection = MarketEngine.computeQuantitativeProjection(
            asset = st.selectedAsset,
            spotPrice = spot,
            atr14 = atr,
            inputs = inputs
        )
        val backtest = if (recomputeBacktest || st.labBacktest == null) {
            MarketEngine.runRealIndicatorBacktest(st.selectedAsset, st.selectedTimeframe, inputs)
        } else {
            st.labBacktest
        }
        _uiState.update {
            it.copy(
                labSyncWithLiveChart = syncLive,
                labInputs = inputs,
                labProjection = projection,
                labBacktest = backtest
            )
        }
    }

    fun runAiOutcomePrediction(customNote: String = "") {
        val st = _uiState.value
        val projection = st.labProjection ?: return
        val backtest = st.labBacktest ?: MarketEngine.runRealIndicatorBacktest(
            st.selectedAsset, st.selectedTimeframe, st.labInputs
        )
        val spot = st.candles.lastOrNull()?.close ?: st.selectedAsset.basePrice
        val atr = st.technicals?.atr14 ?: (st.selectedAsset.pipSize * 14)

        labPredictJob?.cancel()
        labPredictJob = viewModelScope.launch {
            _uiState.update { it.copy(isPredictingOutcome = true, labAiError = null) }
            try {
                val prediction = tradyRepo.predictOutcomeFromOutputs(
                    asset = st.selectedAsset,
                    timeframe = st.selectedTimeframe,
                    spotPrice = spot,
                    atr14 = atr,
                    inputs = st.labInputs,
                    quantProjection = projection,
                    backtest = backtest,
                    customNote = customNote
                )
                _uiState.update {
                    it.copy(
                        labAiPrediction = prediction,
                        isPredictingOutcome = false
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI outcome prediction timed out", e)
                _uiState.update {
                    it.copy(
                        isPredictingOutcome = false,
                        labAiError = "AI outcome forecast timed out. Please retry."
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI outcome prediction failed", e)
                _uiState.update {
                    it.copy(
                        isPredictingOutcome = false,
                        labAiError = e.localizedMessage ?: "Unable to run AI outcome forecast."
                    )
                }
            }
        }
    }

    fun dismissLabAiError() {
        _uiState.update { it.copy(labAiError = null) }
    }

    fun updateBirthdayCardConfig(config: BirthdayCardConfig) {
        _uiState.update { it.copy(birthdayCardConfig = config) }
        viewModelScope.launch {
            prefsRepo.saveBirthdayCardConfig(config)
        }
    }

    fun updateAppearanceConfig(transform: (TerminalAppearanceConfig) -> TerminalAppearanceConfig) {
        val next = transform(_uiState.value.appearanceConfig)
        _uiState.update { it.copy(appearanceConfig = next) }
        feedbackEngine.playCardTiltTick()
        viewModelScope.launch {
            prefsRepo.saveAppearanceConfig(next)
        }
    }

    fun resetAppearanceConfig() {
        val defaultCfg = TerminalAppearanceConfig()
        _uiState.update { it.copy(appearanceConfig = defaultCfg) }
        feedbackEngine.playConfirmationChime()
        viewModelScope.launch {
            prefsRepo.saveAppearanceConfig(defaultCfg)
        }
    }
}
