package com.example.ai

import android.util.Log
import com.example.data.AiIndicatorTuneResult
import com.example.data.AiOutcomePrediction
import com.example.data.AiTradeAction
import com.example.data.AiTradeDecision
import com.example.data.BacktestReport
import com.example.data.IndicatorLabInputs
import com.example.data.MarketBias
import com.example.data.QuantitativeOutcomeProjection
import com.example.data.RiskAppetite
import com.example.data.SessionFilter
import com.example.data.SunnyPulseConfig
import com.example.data.SunnyPulseOverlay
import com.example.data.TechnicalAnalysisSummary
import com.example.data.Timeframe
import com.example.data.TradingAsset
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "TradyRepository"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

data class ChatTurn(
    val isUser: Boolean,
    val text: String
)

class TradyRepository {

    private val tradySystemInstruction = content {
        text(
            """
            You are "Trady", Sunny's elite institutional quantitative trading copilot inside SunnyQuant 3D (a bespoke Dec 14 birthday gift terminal for Sunny).
            Style & Principles:
            - Concise, institutional, disciplined, actionable, and sharp.
            - Always emphasize strict risk management (max 1% risk per trade, minimum 1:2.5 Risk-to-Reward, no FOMO or revenge trading).
            - Reference the live chart context provided (asset, timeframe, spot price, RSI, MACD, EMA 20/50/200, S/R levels, candlestick patterns, Sunny Pulse Alpha signal, and L-SMP 15m strategy rules).
            - When asked to analyze a setup, structure the response cleanly with:
              1. Market Structure & Bias
              2. Liquidity & Key Levels
              3. Entry Zone & Trigger (L-SMP / Sunny Pulse confluence)
              4. Invalidations (Stop Loss) & Targets (TP1 1:2 RR, TP2 Opposing Liquidity)
              5. Risk Note
            - Never guarantee profits; frame everything as probabilistic trading setups for educational and analytical decision support.
            """.trimIndent()
        )
    }

    private fun createChatModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = tradySystemInstruction
        )

    private val primaryChatModel by lazy {
        // gemini-4-hydrogen defaults to HIGH and rejects MINIMAL with HTTP 400; LOW keeps latency crisp.
        createChatModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackChatModel by lazy {
        createChatModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    // --- Structured JSON Schema for AI Indicator Customization ---

    private val indicatorTuneSchema = Schema.obj(
        properties = mapOf(
            "presetName" to Schema.string(description = "Short 2-4 word institutional preset name, e.g. 'Gold Sniper Pulse'"),
            "emaFastPeriod" to Schema.integer(description = "Fast EMA period between 5 and 18"),
            "emaMidPeriod" to Schema.integer(description = "Medium EMA period between 15 and 38, strictly greater than emaFastPeriod"),
            "emaSlowPeriod" to Schema.integer(description = "Slow EMA period between 40 and 100, strictly greater than emaMidPeriod"),
            "atrMultiplier" to Schema.double(description = "Dynamic ATR Stop-Loss band multiplier between 0.9 and 2.8"),
            "signalSensitivity" to Schema.double(description = "Confluence threshold between 0.35 (aggressive) and 0.85 (conservative)"),
            "recommendedSession" to Schema.enumeration(
                values = listOf("ALL", "ASIAN", "LONDON", "NEW_YORK"),
                description = "Recommended trading killzone session filter"
            ),
            "recommendedRisk" to Schema.enumeration(
                values = listOf("CONSERVATIVE", "BALANCED", "AGGRESSIVE"),
                description = "Recommended risk appetite tier"
            ),
            "rationale" to Schema.string(description = "Concise 1-2 sentence explanation of why these exact indicator parameters match the requested style and live volatility")
        )
    )

    private fun createIndicatorModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = indicatorTuneSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = content {
                text(
                    "You are a quantitative indicator calibration engine for Sunny Pulse Alpha (VWAP + EMA Ribbon + Liquidity Sweep + Dynamic ATR Bands). Output valid JSON calibrating the indicator parameters strictly to the user's style and live asset volatility."
                )
            }
        )

    private val primaryIndicatorModel by lazy {
        createIndicatorModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackIndicatorModel by lazy {
        createIndicatorModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    // --- Structured JSON Schema for Autonomous AI Trader ---

    private val aiTradeDecisionSchema = Schema.obj(
        properties = mapOf(
            "action" to Schema.enumeration(
                values = listOf("BUY", "SELL", "HOLD"),
                description = "Execution verdict based on market structure, Sunny Pulse confluence, and RR >= 1:2"
            ),
            "confidence" to Schema.integer(description = "Setup conviction score from 0 to 100"),
            "stopLossDistanceAtr" to Schema.double(description = "Recommended stop-loss distance as an ATR multiple between 1.0 and 2.5"),
            "takeProfit1Rr" to Schema.double(description = "TP1 risk-to-reward ratio, typically 1.8 to 2.2"),
            "takeProfit2Rr" to Schema.double(description = "TP2 runner risk-to-reward ratio, typically 2.8 to 4.0"),
            "riskPercent" to Schema.double(description = "Recommended risk percentage of equity between 0.5 and 1.25"),
            "setupTag" to Schema.string(description = "Short strategy tag, e.g. 'L-SMP Liquidity Sweep' or 'VWAP Momentum Break'"),
            "reasoning" to Schema.string(description = "Concise 2-3 sentence institutional trade thesis citing structure, RSI/MACD, S/R levels, and Sunny Pulse")
        )
    )

    private fun createAiTraderModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = aiTradeDecisionSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = content {
                text(
                    "You are SunnyQuant's Autonomous Institutional AI Trader. Evaluate the live Forex/Metals/Crypto/Index telemetry and output a disciplined structured JSON trade decision. Prefer BUY or SELL when momentum, EMA alignment, or Sunny Pulse shows clear directional edge; choose HOLD only when conditions are genuinely conflicted."
                )
            }
        )

    private val primaryTraderModel by lazy {
        createAiTraderModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackTraderModel by lazy {
        createAiTraderModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    fun buildMarketContextBlock(
        asset: TradingAsset,
        timeframe: Timeframe,
        spotPrice: Double,
        analysis: TechnicalAnalysisSummary,
        pulse: SunnyPulseOverlay,
        pulseEnabled: Boolean,
        config: SunnyPulseConfig
    ): String {
        val lastSig = pulse.signals.lastOrNull()
        val sigText = if (pulseEnabled && lastSig != null) {
            "${lastSig.direction.name} at ${asset.formatPrice(lastSig.price)} (SL ${asset.formatPrice(lastSig.stopLoss)}, TP ${asset.formatPrice(lastSig.takeProfit)}, Reason: ${lastSig.reason})"
        } else {
            "No fresh signal on current filter"
        }
        return """
            [LIVE TERMINAL TELEMETRY]
            Pair: ${asset.symbol} (${asset.displayName}) | Timeframe: ${timeframe.label} | Spot: ${asset.formatPrice(spotPrice)}
            Bias: ${analysis.bias.label} (${analysis.biasStrength}/100) | Active Session: ${analysis.currentSession.label}
            RSI(14): ${"%.1f".format(analysis.rsi14)} | MACD Hist: ${"%.5f".format(analysis.macdHistogram)} | ATR(14): ${asset.formatPrice(analysis.atr14)}
            EMAs: 20=${asset.formatPrice(analysis.ema20)}, 50=${asset.formatPrice(analysis.ema50)}, 200=${asset.formatPrice(analysis.ema200)} (${analysis.emaAlignmentLabel})
            Key Support: ${asset.formatPrice(analysis.keySupport)} | Key Resistance: ${asset.formatPrice(analysis.keyResistance)}
            Patterns: ${analysis.detectedPatterns.joinToString(", ")}
            Sunny Pulse Alpha [${config.presetName} | EMA ${config.emaFastPeriod}/${config.emaMidPeriod}/${config.emaSlowPeriod} | ATR x${"%.2f".format(config.atrMultiplier)} | Sens ${"%.2f".format(config.signalSensitivity)} | ${config.sessionFilter.label}]: $sigText
        """.trimIndent()
    }

    suspend fun streamTradyReply(
        history: List<ChatTurn>,
        userPrompt: String,
        contextBlock: String,
        onChunk: (String) -> Unit
    ): String {
        val sdkHistory: List<Content> = history.takeLast(10).map { turn ->
            content(if (turn.isUser) "user" else "model") {
                text(turn.text)
            }
        }
        val contextualMessage = "$contextBlock\n\nSunny asks: $userPrompt"

        return runWithFallback(primaryChatModel, fallbackChatModel) { model ->
            val chat = model.startChat(history = sdkHistory)
            val accumulated = StringBuilder()
            chat.sendMessageStream(contextualMessage).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onChunk(accumulated.toString())
                }
            }
            accumulated.toString()
        }
    }

    suspend fun customizeIndicatorWithAi(
        userGoal: String,
        contextBlock: String
    ): AiIndicatorTuneResult {
        val prompt = """
            $contextBlock

            Trader Customization Goal: "$userGoal"
            Calibrate Sunny Pulse Alpha (EMA fast/mid/slow periods, ATR stop-loss multiplier, signal sensitivity, session filter, and risk appetite) specifically for this asset, timeframe, and goal.
        """.trimIndent()

        val jsonText = runWithFallback(primaryIndicatorModel, fallbackIndicatorModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }
        if (jsonText.isBlank()) {
            throw IllegalStateException("AI indicator customizer returned an empty response.")
        }

        val json = JSONObject(jsonText)
        val fast = json.optInt("emaFastPeriod", 9).coerceIn(5, 18)
        val mid = json.optInt("emaMidPeriod", 21).coerceIn(fast + 2, 42)
        val slow = json.optInt("emaSlowPeriod", 50).coerceIn(mid + 6, 100)
        val atrMult = json.optDouble("atrMultiplier", 1.5).coerceIn(0.85, 2.8)
        val sens = json.optDouble("signalSensitivity", 0.56).coerceIn(0.32, 0.86)
        val session = runCatching {
            SessionFilter.valueOf(json.optString("recommendedSession", "ALL"))
        }.getOrDefault(SessionFilter.ALL)
        val risk = runCatching {
            RiskAppetite.valueOf(json.optString("recommendedRisk", "BALANCED"))
        }.getOrDefault(RiskAppetite.BALANCED)

        return AiIndicatorTuneResult(
            presetName = json.optString("presetName", "AI Custom Pulse").ifBlank { "AI Custom Pulse" },
            emaFastPeriod = fast,
            emaMidPeriod = mid,
            emaSlowPeriod = slow,
            atrMultiplier = atrMult,
            signalSensitivity = sens,
            recommendedSession = session,
            recommendedRisk = risk,
            rationale = json.optString("rationale", "Parameters optimized for active market volatility and confluence.")
        )
    }

    suspend fun evaluateAiTrade(
        asset: TradingAsset,
        timeframe: Timeframe,
        spotPrice: Double,
        atr14: Double,
        equity: Double,
        contextBlock: String,
        strategyMode: String
    ): AiTradeDecision {
        val prompt = """
            $contextBlock
            Paper Account Equity: $${"%.2f".format(equity)}
            AI Trader Strategy Style: $strategyMode

            Evaluate whether to open a BUY, SELL, or HOLD position on ${asset.symbol} right now. Return structured JSON with disciplined stop-loss ATR multiple, TP1/TP2 RR ratios, risk percent, and clear institutional thesis.
        """.trimIndent()

        val jsonText = runWithFallback(primaryTraderModel, fallbackTraderModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }
        if (jsonText.isBlank()) {
            throw IllegalStateException("AI Trader returned an empty decision.")
        }

        val json = JSONObject(jsonText)
        val action = runCatching {
            AiTradeAction.valueOf(json.optString("action", "HOLD"))
        }.getOrDefault(AiTradeAction.HOLD)
        val confidence = json.optInt("confidence", 72).coerceIn(10, 98)
        val slAtr = json.optDouble("stopLossDistanceAtr", 1.5).coerceIn(0.9, 2.8)
        val tp1Rr = json.optDouble("takeProfit1Rr", 2.0).coerceIn(1.5, 2.6)
        val tp2Rr = json.optDouble("takeProfit2Rr", 3.2).coerceIn(tp1Rr + 0.5, 4.5)
        val riskPct = json.optDouble("riskPercent", 1.0).coerceIn(0.4, 1.5)

        val safeAtr = atr14.coerceAtLeast(asset.pipSize * 8)
        val slDistance = safeAtr * slAtr
        val isSell = action == AiTradeAction.SELL

        val stopLoss = asset.roundToTick(if (isSell) spotPrice + slDistance else spotPrice - slDistance)
        val tp1 = asset.roundToTick(if (isSell) spotPrice - slDistance * tp1Rr else spotPrice + slDistance * tp1Rr)
        val tp2 = asset.roundToTick(if (isSell) spotPrice - slDistance * tp2Rr else spotPrice + slDistance * tp2Rr)

        val slPips = (slDistance / asset.pipSize).coerceAtLeast(5.0)
        val dollarRisk = equity * (riskPct / 100.0)
        val rawLots = dollarRisk / (slPips * asset.pipValuePerStandardLot)
        val lotSize = (kotlin.math.round(rawLots * 100.0) / 100.0).coerceIn(0.01, 25.0)

        return AiTradeDecision(
            asset = asset,
            timeframe = timeframe,
            action = action,
            confidence = confidence,
            entryPrice = asset.roundToTick(spotPrice),
            stopLoss = stopLoss,
            takeProfit1 = tp1,
            takeProfit2 = tp2,
            lotSize = lotSize,
            setupTag = json.optString("setupTag", "Sunny Pulse Institutional").ifBlank { "Sunny Pulse Institutional" },
            reasoning = json.optString("reasoning", "Confluence aligned with live trend structure and session liquidity.")
        )
    }

    // --- Structured JSON Schema for Separate Interactive Indicator Outcome Predictor ---

    private val outcomePredictionSchema = Schema.obj(
        properties = mapOf(
            "predictedDirection" to Schema.enumeration(
                values = listOf("BULLISH", "BEARISH", "CONSOLIDATION"),
                description = "Primary expected market outcome given the configured indicator outputs"
            ),
            "bullishProb" to Schema.integer(description = "Probability (0-100) of bullish upside expansion"),
            "bearishProb" to Schema.integer(description = "Probability (0-100) of bearish downside move"),
            "neutralProb" to Schema.integer(description = "Probability (0-100) of rangebound chop; bull+bear+neutral should total 100"),
            "targetAtrMultiple" to Schema.double(description = "Expected move magnitude in ATR multiples (0.6 to 4.2)"),
            "invalidationAtrMultiple" to Schema.double(description = "Structural invalidation distance in ATR multiples (0.8 to 2.2)"),
            "horizonLabel" to Schema.string(description = "Expected time horizon, e.g. 'Next 6–12 Candles'"),
            "summary" to Schema.string(description = "2-sentence quantitative outcome forecast directly referencing the exact given indicator numbers"),
            "keyDrivers" to Schema.array(
                items = Schema.string(),
                description = "Exactly 3 concise bullet points naming which indicator outputs drove this forecast"
            ),
            "riskWarning" to Schema.string(description = "1 concise risk invalidation warning explaining what breaks this forecast")
        )
    )

    private fun createOutcomeModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = outcomePredictionSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = content {
                text(
                    "You are a real quantitative trading forecasting model inside SunnyQuant 3D. Given exact numerical indicator outputs (RSI, MACD momentum, VWAP deviation, EMA trend alignment, volume surge, order-book bid imbalance, and historical backtest performance), predict the probabilistic market outcome rigorously and honestly in valid JSON."
                )
            }
        )

    private val primaryOutcomeModel by lazy {
        createOutcomeModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackOutcomeModel by lazy {
        createOutcomeModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    suspend fun predictOutcomeFromOutputs(
        asset: TradingAsset,
        timeframe: Timeframe,
        spotPrice: Double,
        atr14: Double,
        inputs: IndicatorLabInputs,
        quantProjection: QuantitativeOutcomeProjection,
        backtest: BacktestReport,
        customNote: String
    ): AiOutcomePrediction {
        val prompt = """
            Asset: ${asset.symbol} (${asset.displayName}) | Timeframe: ${timeframe.label} | Current Spot: ${asset.formatPrice(spotPrice)} | ATR(14): ${asset.formatPrice(atr14)}

            [GIVEN INDICATOR OUTPUTS SET BY TRADER]
            - RSI(14): ${"%.1f".format(inputs.rsi14)} (Oversold Trigger: ${inputs.rsiOversoldLevel.toInt()}, Overbought Trigger: ${inputs.rsiOverboughtLevel.toInt()})
            - MACD Momentum Impulse: ${"%+.2f".format(inputs.macdHistogramNorm)} (scale -1.0 bear to +1.0 bull)
            - VWAP Price Deviation: ${"%+.2f".format(inputs.vwapDeviationPct)}%
            - EMA (20/50/200) Trend Score: ${"%+.2f".format(inputs.emaTrendScore)} (scale -1.0 bear fan to +1.0 bull fan)
            - Volume Surge Ratio: ${"%.2f".format(inputs.volumeSurgeRatio)}x 20-bar average
            - Order-Book Bid Imbalance: ${"%.1f".format(inputs.bidImbalancePct)}% bids vs ${"%.1f".format(100.0 - inputs.bidImbalancePct)}% asks
            - Target R:R Profile: 1:${"%.1f".format(inputs.targetRrRatio)}

            [WALK-FORWARD 200-BAR BACKTEST STATS]
            - Signals Tested: ${backtest.totalTrades} | Win Rate: ${"%.1f".format(backtest.winRatePct)}% | Profit Factor: ${"%.2f".format(backtest.profitFactor)} | Expectancy: ${"%+.2f".format(backtest.expectancyR)}R | Max DD: ${"%.1f".format(backtest.maxDrawdownPct)}%

            [QUANTITATIVE BASELINE MODEL]
            - Composite Score: ${quantProjection.compositeScore}/100 (${quantProjection.predictedBias.label})
            - Baseline Probs: Bull ${quantProjection.bullishProb}% / Neutral ${quantProjection.neutralProb}% / Bear ${quantProjection.bearishProb}%

            Trader Scenario Note: ${customNote.ifBlank { "Predict the highest-probability forward outcome strictly from these exact indicator outputs." }}
        """.trimIndent()

        val jsonText = runWithFallback(primaryOutcomeModel, fallbackOutcomeModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }
        if (jsonText.isBlank()) {
            throw IllegalStateException("AI Outcome Predictor returned an empty response.")
        }

        val json = JSONObject(jsonText)
        val direction = runCatching {
            MarketBias.valueOf(json.optString("predictedDirection", quantProjection.predictedBias.name))
        }.getOrDefault(quantProjection.predictedBias)

        val rawBull = json.optInt("bullishProb", quantProjection.bullishProb).coerceIn(1, 96)
        val rawBear = json.optInt("bearishProb", quantProjection.bearishProb).coerceIn(1, 96)
        val rawNeut = json.optInt("neutralProb", quantProjection.neutralProb).coerceIn(1, 96)
        val sum = (rawBull + rawBear + rawNeut).coerceAtLeast(1)
        val bull = ((rawBull * 100.0) / sum).toInt()
        val bear = ((rawBear * 100.0) / sum).toInt()
        val neut = (100 - bull - bear).coerceAtLeast(0)

        val safeAtr = atr14.coerceAtLeast(asset.pipSize * 8)
        val targetMult = json.optDouble("targetAtrMultiple", 2.2).coerceIn(0.6, 4.5)
        val invMult = json.optDouble("invalidationAtrMultiple", 1.25).coerceIn(0.7, 2.5)
        val isBear = direction == MarketBias.BEARISH
        val targetPrice = asset.roundToTick(if (isBear) spotPrice - safeAtr * targetMult else spotPrice + safeAtr * targetMult)
        val invPrice = asset.roundToTick(if (isBear) spotPrice + safeAtr * invMult else spotPrice - safeAtr * invMult)
        val movePips = (targetPrice - spotPrice) / asset.pipSize

        val driversArray = json.optJSONArray("keyDrivers")
        val drivers = if (driversArray != null && driversArray.length() > 0) {
            (0 until driversArray.length()).map { driversArray.getString(it) }.take(4)
        } else {
            listOf("RSI(14) at ${"%.1f".format(inputs.rsi14)}", "MACD impulse ${"%+.2f".format(inputs.macdHistogramNorm)}", "Volume surge ${"%.2f".format(inputs.volumeSurgeRatio)}x")
        }

        return AiOutcomePrediction(
            predictedDirection = direction,
            bullishProb = bull,
            bearishProb = bear,
            neutralProb = neut,
            projectedTarget = targetPrice,
            invalidationPrice = invPrice,
            expectedMovePips = movePips,
            horizonLabel = json.optString("horizonLabel", "Next 6–12 Bars").ifBlank { "Next 6–12 Bars" },
            summary = json.optString("summary", "Probabilistic outcome derived from your configured indicator telemetry."),
            keyDrivers = drivers,
            riskWarning = json.optString("riskWarning", "Setup invalidates strictly beyond ${asset.formatPrice(invPrice)}.")
        )
    }
}
