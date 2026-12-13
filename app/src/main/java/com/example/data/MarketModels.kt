package com.example.data

import kotlin.math.pow

enum class TradingAsset(
    val symbol: String,
    val displayName: String,
    val category: String,
    val basePrice: Double,
    val pipSize: Double,
    val decimals: Int,
    val volatilityFactor: Double,
    val pipValuePerStandardLot: Double
) {
    EURUSD("EUR/USD", "Euro / US Dollar", "FOREX", 1.08420, 0.0001, 5, 0.00055, 10.0),
    GBPUSD("GBP/USD", "British Pound / USD", "FOREX", 1.26850, 0.0001, 5, 0.00072, 10.0),
    USDJPY("USD/JPY", "US Dollar / Yen", "FOREX", 153.420, 0.01, 3, 0.00065, 6.52),
    XAUUSD("XAU/USD", "Spot Gold / USD", "METALS", 2684.50, 0.10, 2, 0.00115, 10.0),
    BTCUSD("BTC/USD", "Bitcoin / USD", "CRYPTO", 98450.0, 1.0, 1, 0.00240, 1.0),
    US30("US30", "Dow Jones 30", "INDEX", 44280.0, 1.0, 1, 0.00105, 1.0),
    NIFTY50("NIFTY 50", "Nifty 50 Index", "INDEX", 24685.0, 1.0, 1, 0.00110, 1.0);

    fun formatPrice(price: Double): String {
        return "%.${decimals}f".format(price)
    }

    fun roundToTick(price: Double): Double {
        val factor = 10.0.pow(decimals)
        return kotlin.math.round(price * factor) / factor
    }
}

enum class Timeframe(
    val label: String,
    val minutes: Int,
    val volatilityScale: Double
) {
    M1("1m", 1, 0.45),
    M5("5m", 5, 0.72),
    M15("15m", 15, 1.0),
    H1("1H", 60, 1.65),
    H4("4H", 240, 2.55),
    D1("1D", 1440, 4.10)
}

enum class ChartMode(val label: String, val shortLabel: String) {
    CANDLESTICK("Candlesticks", "Candles"),
    HEIKIN_ASHI("Heikin-Ashi", "H-Ashi"),
    LIQUIDITY_HEATMAP("Liquidity Heatmap", "Heatmap"),
    DEPTH_3D_TOPOGRAPHY("3D Depth Surface", "3D Depth")
}

enum class RiskAppetite(
    val label: String,
    val atrMultiplier: Double,
    val signalSensitivity: Double
) {
    CONSERVATIVE("Conservative", 2.1, 0.78),
    BALANCED("Balanced", 1.5, 0.56),
    AGGRESSIVE("Aggressive", 1.05, 0.36)
}

enum class SessionFilter(val label: String, val shortLabel: String) {
    ALL("All Sessions", "All"),
    ASIAN("Asian Killzone", "Asian"),
    LONDON("London Killzone", "London"),
    NEW_YORK("NY Killzone", "New York")
}

enum class MarketBias(val label: String) {
    BULLISH("BULLISH"),
    BEARISH("BEARISH"),
    CONSOLIDATION("CONSOLIDATION")
}

enum class SignalDirection { LONG, SHORT }

data class Candle(
    val timestamp: Long,
    val open: Double,
    val high: Double,
    val low: Double,
    val close: Double,
    val volume: Double,
    val sessionTag: SessionFilter
) {
    val isBullish: Boolean get() = close >= open
    val bodySize: Double get() = kotlin.math.abs(close - open)
    val range: Double get() = (high - low).coerceAtLeast(1e-9)
}

data class PulseSignal(
    val candleIndex: Int,
    val direction: SignalDirection,
    val price: Double,
    val stopLoss: Double,
    val takeProfit: Double,
    val reason: String,
    val session: SessionFilter
)

data class SunnyPulseOverlay(
    val vwap: List<Double>,
    val emaFast: List<Double>,
    val emaMid: List<Double>,
    val emaSlow: List<Double>,
    val atrUpper: List<Double>,
    val atrLower: List<Double>,
    val sweepIndices: Set<Int>,
    val signals: List<PulseSignal>,
    val latestAtr: Double
)

data class TechnicalAnalysisSummary(
    val bias: MarketBias,
    val biasStrength: Int, // 0..100
    val rsi14: Double,
    val macdLine: Double,
    val macdSignal: Double,
    val macdHistogram: Double,
    val ema20: Double,
    val ema50: Double,
    val ema200: Double,
    val emaAlignmentLabel: String,
    val keySupport: Double,
    val keyResistance: Double,
    val detectedPatterns: List<String>,
    val atr14: Double,
    val currentSession: SessionFilter
)

data class LiquidityBand(
    val priceLevel: Double,
    val intensity: Float, // 0f..1f
    val isBidWall: Boolean
)

data class DepthTopographySurface(
    val rows: Int,
    val cols: Int,
    val elevations: List<List<Float>>, // normalized 0f..1f
    val bidImbalanceRatio: Float, // 0f..1f (>0.5 bullish)
    val majorSupportWall: Double,
    val majorResistanceWall: Double,
    val volatilityIndex: Double
)

data class AssetQuote(
    val asset: TradingAsset,
    val price: Double,
    val changePercent: Double
)

data class SunnyPulseConfig(
    val riskAppetite: RiskAppetite = RiskAppetite.BALANCED,
    val sessionFilter: SessionFilter = SessionFilter.ALL,
    val emaFastPeriod: Int = 9,
    val emaMidPeriod: Int = 21,
    val emaSlowPeriod: Int = 50,
    val atrMultiplier: Double = 1.5,
    val signalSensitivity: Double = 0.56,
    val showVwap: Boolean = true,
    val showEmaRibbon: Boolean = true,
    val showAtrBands: Boolean = true,
    val showSweepMarkers: Boolean = true,
    val presetName: String = "Balanced Institutional",
    val aiRationale: String? = null
)

data class AiIndicatorTuneResult(
    val presetName: String,
    val emaFastPeriod: Int,
    val emaMidPeriod: Int,
    val emaSlowPeriod: Int,
    val atrMultiplier: Double,
    val signalSensitivity: Double,
    val recommendedSession: SessionFilter,
    val recommendedRisk: RiskAppetite,
    val rationale: String
)

enum class AiTradeAction { BUY, SELL, HOLD }

data class AiTradeDecision(
    val id: Long = System.currentTimeMillis(),
    val asset: TradingAsset,
    val timeframe: Timeframe,
    val action: AiTradeAction,
    val confidence: Int,
    val entryPrice: Double,
    val stopLoss: Double,
    val takeProfit1: Double,
    val takeProfit2: Double,
    val lotSize: Double,
    val setupTag: String,
    val reasoning: String
)

data class OpenTradePosition(
    val id: Long,
    val asset: TradingAsset,
    val direction: SignalDirection,
    val entryPrice: Double,
    val currentPrice: Double,
    val stopLoss: Double,
    val takeProfit1: Double,
    val takeProfit2: Double,
    val lotSize: Double,
    val setupTag: String,
    val isBreakevenLocked: Boolean = false,
    val openedAtMs: Long = System.currentTimeMillis()
) {
    val unrealizedPnl: Double
        get() {
            val diff = if (direction == SignalDirection.LONG) currentPrice - entryPrice else entryPrice - currentPrice
            val pips = diff / asset.pipSize
            return pips * asset.pipValuePerStandardLot * lotSize
        }

    val pnlPips: Double
        get() {
            val diff = if (direction == SignalDirection.LONG) currentPrice - entryPrice else entryPrice - currentPrice
            return diff / asset.pipSize
        }
}

data class ClosedTradeRecord(
    val id: Long,
    val asset: TradingAsset,
    val direction: SignalDirection,
    val entryPrice: Double,
    val exitPrice: Double,
    val lotSize: Double,
    val realizedPnl: Double,
    val exitReason: String,
    val closedAtMs: Long = System.currentTimeMillis()
)

data class IndicatorLabInputs(
    val rsi14: Double = 54.0,              // 5.0 .. 95.0
    val macdHistogramNorm: Double = 0.25,  // -1.0 .. +1.0 (normalized momentum impulse)
    val vwapDeviationPct: Double = 0.12,   // -2.0% .. +2.0%
    val emaTrendScore: Double = 0.45,      // -1.0 (strong bear fan) .. +1.0 (strong bull fan)
    val volumeSurgeRatio: Double = 1.35,   // 0.4x .. 3.5x average volume
    val bidImbalancePct: Double = 58.0,    // 15% .. 85% order-book bid share
    val rsiOversoldLevel: Double = 32.0,   // Backtest trigger threshold (20..42)
    val rsiOverboughtLevel: Double = 68.0, // Backtest trigger threshold (58..80)
    val targetRrRatio: Double = 2.5        // Target risk-to-reward (1.5..4.5)
)

data class ForecastBarPoint(
    val stepIndex: Int,
    val medianPrice: Double,
    val upperBand: Double,
    val lowerBand: Double
)

data class QuantitativeOutcomeProjection(
    val compositeScore: Int,               // -100 .. +100
    val predictedBias: MarketBias,
    val bullishProb: Int,
    val bearishProb: Int,
    val neutralProb: Int,
    val expectedReturnPct: Double,
    val expectedMovePips: Double,
    val projectedTarget: Double,
    val invalidationPrice: Double,
    val forecastPath: List<ForecastBarPoint>
)

data class BacktestReport(
    val sampleBars: Int,
    val totalTrades: Int,
    val winRatePct: Double,
    val profitFactor: Double,
    val expectancyR: Double,
    val maxDrawdownPct: Double,
    val netReturnPct: Double,
    val equityCurve: List<Double>
)

data class AiOutcomePrediction(
    val predictedDirection: MarketBias,
    val bullishProb: Int,
    val bearishProb: Int,
    val neutralProb: Int,
    val projectedTarget: Double,
    val invalidationPrice: Double,
    val expectedMovePips: Double,
    val horizonLabel: String,
    val summary: String,
    val keyDrivers: List<String>,
    val riskWarning: String
)


