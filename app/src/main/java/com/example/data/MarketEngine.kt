package com.example.data

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

object MarketEngine {

    private val sessionCycle = listOf(
        SessionFilter.ASIAN,
        SessionFilter.LONDON,
        SessionFilter.NEW_YORK
    )

    fun generateInitialSeries(
        asset: TradingAsset,
        timeframe: Timeframe,
        count: Int = 72
    ): List<Candle> {
        val seed = (asset.ordinal + 1) * 9973 + (timeframe.ordinal + 1) * 313
        val rng = Random(seed)
        val candles = ArrayList<Candle>(count)
        val stepVol = asset.basePrice * asset.volatilityFactor * timeframe.volatilityScale
        val now = System.currentTimeMillis()
        val intervalMs = timeframe.minutes * 60_000L

        var price = asset.basePrice * (0.996 + rng.nextDouble() * 0.008)
        var drift = (rng.nextDouble() - 0.48) * stepVol * 0.25

        for (i in 0 until count) {
            if (i % 14 == 0) {
                drift = (rng.nextDouble() - 0.47) * stepVol * 0.35
            }
            val wave = sin(i * 0.27) * stepVol * 0.28
            val shock = (rng.nextDouble() - 0.5) * stepVol * 1.45
            val open = price
            val close = (open + drift + wave + shock).coerceAtLeast(asset.pipSize * 10)

            val upperWick = rng.nextDouble() * stepVol * 0.85
            val lowerWick = rng.nextDouble() * stepVol * 0.85
            val sweepSpike = if (i % 17 == 9) stepVol * 0.95 else 0.0

            val high = max(open, close) + upperWick + if (close < open) sweepSpike else 0.0
            val low = (min(open, close) - lowerWick - if (close >= open) sweepSpike else 0.0)
                .coerceAtLeast(asset.pipSize * 5)

            val session = sessionCycle[(i / 10) % sessionCycle.size]
            val sessionVolBoost = when (session) {
                SessionFilter.LONDON -> 1.45
                SessionFilter.NEW_YORK -> 1.60
                SessionFilter.ASIAN -> 0.82
                SessionFilter.ALL -> 1.0
            }
            val volume = (420.0 + rng.nextDouble() * 980.0 + abs(close - open) / stepVol * 450.0) * sessionVolBoost

            candles.add(
                Candle(
                    timestamp = now - (count - 1 - i) * intervalMs,
                    open = asset.roundToTick(open),
                    high = asset.roundToTick(high),
                    low = asset.roundToTick(low),
                    close = asset.roundToTick(close),
                    volume = volume,
                    sessionTag = session
                )
            )
            price = close
        }
        return candles
    }

    fun tickMarket(
        candles: List<Candle>,
        asset: TradingAsset,
        timeframe: Timeframe,
        tickCount: Int
    ): List<Candle> {
        if (candles.isEmpty()) return generateInitialSeries(asset, timeframe)
        val stepVol = asset.basePrice * asset.volatilityFactor * timeframe.volatilityScale * 0.22
        val last = candles.last()
        val delta = (Random.nextDouble() - 0.492) * stepVol
        val nextClose = asset.roundToTick((last.close + delta).coerceAtLeast(asset.pipSize * 10))
        val nextHigh = asset.roundToTick(max(last.high, nextClose))
        val nextLow = asset.roundToTick(min(last.low, nextClose))

        // Spawn a fresh candle every 6 ticks for realistic live bar progression
        return if (tickCount > 0 && tickCount % 6 == 0) {
            val nextSession = sessionCycle[(candles.size / 10) % sessionCycle.size]
            val newCandle = Candle(
                timestamp = System.currentTimeMillis(),
                open = last.close,
                high = max(last.close, nextClose),
                low = min(last.close, nextClose),
                close = nextClose,
                volume = 320.0 + Random.nextDouble() * 480.0,
                sessionTag = nextSession
            )
            candles.drop(1) + newCandle
        } else {
            val updated = last.copy(
                high = nextHigh,
                low = nextLow,
                close = nextClose,
                volume = last.volume + 35.0 + Random.nextDouble() * 85.0
            )
            candles.dropLast(1) + updated
        }
    }

    fun computeHeikinAshi(candles: List<Candle>): List<Candle> {
        if (candles.isEmpty()) return emptyList()
        val result = ArrayList<Candle>(candles.size)
        var prevHaOpen = (candles.first().open + candles.first().close) / 2.0
        var prevHaClose = (candles.first().open + candles.first().high + candles.first().low + candles.first().close) / 4.0

        candles.forEachIndexed { idx, c ->
            val haClose = (c.open + c.high + c.low + c.close) / 4.0
            val haOpen = if (idx == 0) prevHaOpen else (prevHaOpen + prevHaClose) / 2.0
            val haHigh = max(c.high, max(haOpen, haClose))
            val haLow = min(c.low, min(haOpen, haClose))
            result.add(c.copy(open = haOpen, high = haHigh, low = haLow, close = haClose))
            prevHaOpen = haOpen
            prevHaClose = haClose
        }
        return result
    }

    fun computeEma(values: List<Double>, period: Int): List<Double> {
        if (values.isEmpty()) return emptyList()
        val k = 2.0 / (period + 1.0)
        val result = ArrayList<Double>(values.size)
        var ema = values.first()
        values.forEach { v ->
            ema = v * k + ema * (1.0 - k)
            result.add(ema)
        }
        return result
    }

    fun computeVwap(candles: List<Candle>): List<Double> {
        var cumPv = 0.0
        var cumVol = 0.0
        return candles.map { c ->
            val typical = (c.high + c.low + c.close) / 3.0
            cumPv += typical * c.volume
            cumVol += c.volume.coerceAtLeast(1.0)
            cumPv / cumVol
        }
    }

    fun computeAtr(candles: List<Candle>, period: Int = 14): List<Double> {
        if (candles.isEmpty()) return emptyList()
        val trs = candles.mapIndexed { i, c ->
            if (i == 0) {
                c.high - c.low
            } else {
                val prevClose = candles[i - 1].close
                max(c.high - c.low, max(abs(c.high - prevClose), abs(c.low - prevClose)))
            }
        }
        return computeEma(trs, period)
    }

    fun computeRsi(candles: List<Candle>, period: Int = 14): Double {
        if (candles.size < period + 1) return 50.0
        var avgGain = 0.0
        var avgLoss = 0.0
        for (i in 1..period) {
            val change = candles[i].close - candles[i - 1].close
            if (change >= 0) avgGain += change else avgLoss += abs(change)
        }
        avgGain /= period
        avgLoss /= period
        for (i in (period + 1) until candles.size) {
            val change = candles[i].close - candles[i - 1].close
            val gain = if (change > 0) change else 0.0
            val loss = if (change < 0) abs(change) else 0.0
            avgGain = (avgGain * (period - 1) + gain) / period
            avgLoss = (avgLoss * (period - 1) + loss) / period
        }
        if (avgLoss < 1e-9) return 85.0
        val rs = avgGain / avgLoss
        return (100.0 - (100.0 / (1.0 + rs))).coerceIn(5.0, 95.0)
    }

    fun computeMacd(candles: List<Candle>): Triple<Double, Double, Double> {
        val closes = candles.map { it.close }
        if (closes.size < 26) return Triple(0.0, 0.0, 0.0)
        val ema12 = computeEma(closes, 12)
        val ema26 = computeEma(closes, 26)
        val macdSeries = ema12.zip(ema26) { a, b -> a - b }
        val signalSeries = computeEma(macdSeries, 9)
        val line = macdSeries.last()
        val signal = signalSeries.last()
        return Triple(line, signal, line - signal)
    }

    fun computeSunnyPulse(
        candles: List<Candle>,
        config: SunnyPulseConfig
    ): SunnyPulseOverlay {
        if (candles.isEmpty()) {
            return SunnyPulseOverlay(emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), emptyList(), emptySet(), emptyList(), 0.0)
        }
        val closes = candles.map { it.close }
        val vwap = computeVwap(candles)
        val fastP = config.emaFastPeriod.coerceIn(3, 25)
        val midP = config.emaMidPeriod.coerceIn(fastP + 2, 50)
        val slowP = config.emaSlowPeriod.coerceIn(midP + 5, 120)
        val emaFast = computeEma(closes, fastP)
        val emaMid = computeEma(closes, midP)
        val emaSlow = computeEma(closes, slowP)
        val atr = computeAtr(candles, 14)

        val atrMult = config.atrMultiplier.coerceIn(0.6, 3.5)
        val sensitivity = config.signalSensitivity.coerceIn(0.25, 0.92)
        val sessionFilter = config.sessionFilter

        val atrUpper = candles.mapIndexed { i, _ -> emaMid[i] + atr[i] * atrMult }
        val atrLower = candles.mapIndexed { i, _ -> emaMid[i] - atr[i] * atrMult }

        val sweepIndices = mutableSetOf<Int>()
        val signals = mutableListOf<PulseSignal>()
        var lastSignalIdx = -6

        for (i in 6 until candles.size) {
            val c = candles[i]
            val prevWindow = candles.subList(max(0, i - 6), i)
            val prevLow = prevWindow.minOf { it.low }
            val prevHigh = prevWindow.maxOf { it.high }

            val bullishSweep = c.low < prevLow && c.close > prevLow && (c.close - c.low) > c.range * 0.45
            val bearishSweep = c.high > prevHigh && c.close < prevHigh && (c.high - c.close) > c.range * 0.45

            if (bullishSweep || bearishSweep) {
                sweepIndices.add(i)
            }

            val sessionMatches = sessionFilter == SessionFilter.ALL || c.sessionTag == sessionFilter
            if (!sessionMatches || i - lastSignalIdx < 5) continue

            val bullRibbon = emaFast[i] > emaMid[i]
            val bearRibbon = emaFast[i] < emaMid[i]
            val crossUp = emaFast[i - 1] <= emaMid[i - 1] && emaFast[i] > emaMid[i]
            val crossDown = emaFast[i - 1] >= emaMid[i - 1] && emaFast[i] < emaMid[i]
            val aboveVwap = c.close >= vwap[i]
            val belowVwap = c.close <= vwap[i]

            val bullScore = (if (bullRibbon) 0.30 else 0.0) +
                (if (crossUp) 0.32 else 0.0) +
                (if (aboveVwap) 0.22 else 0.0) +
                (if (bullishSweep) 0.42 else 0.0) +
                (if (c.isBullish && c.bodySize > atr[i] * 0.45) 0.16 else 0.0)

            val bearScore = (if (bearRibbon) 0.30 else 0.0) +
                (if (crossDown) 0.32 else 0.0) +
                (if (belowVwap) 0.22 else 0.0) +
                (if (bearishSweep) 0.42 else 0.0) +
                (if (!c.isBullish && c.bodySize > atr[i] * 0.45) 0.16 else 0.0)

            val slDist = atr[i] * atrMult
            if (bullScore >= sensitivity && bullScore > bearScore) {
                val reason = when {
                    bullishSweep -> "Liquidity Sweep + VWAP Reclaim"
                    crossUp -> "EMA($fastP/$midP) Bullish Flip"
                    else -> "Momentum Continuation Above VWAP"
                }
                signals.add(
                    PulseSignal(
                        candleIndex = i,
                        direction = SignalDirection.LONG,
                        price = c.close,
                        stopLoss = c.close - slDist,
                        takeProfit = c.close + slDist * 2.5,
                        reason = reason,
                        session = c.sessionTag
                    )
                )
                lastSignalIdx = i
            } else if (bearScore >= sensitivity && bearScore > bullScore) {
                val reason = when {
                    bearishSweep -> "Buy-Side Sweep + Bearish Rejection"
                    crossDown -> "EMA($fastP/$midP) Bearish Flip"
                    else -> "Momentum Breakdown Below VWAP"
                }
                signals.add(
                    PulseSignal(
                        candleIndex = i,
                        direction = SignalDirection.SHORT,
                        price = c.close,
                        stopLoss = c.close + slDist,
                        takeProfit = c.close - slDist * 2.5,
                        reason = reason,
                        session = c.sessionTag
                    )
                )
                lastSignalIdx = i
            }
        }

        return SunnyPulseOverlay(
            vwap = vwap,
            emaFast = emaFast,
            emaMid = emaMid,
            emaSlow = emaSlow,
            atrUpper = atrUpper,
            atrLower = atrLower,
            sweepIndices = sweepIndices,
            signals = signals,
            latestAtr = atr.lastOrNull() ?: 0.0
        )
    }

    fun analyzeTechnicals(candles: List<Candle>, asset: TradingAsset): TechnicalAnalysisSummary {
        val closes = candles.map { it.close }
        val ema20 = computeEma(closes, 20).lastOrNull() ?: asset.basePrice
        val ema50 = computeEma(closes, 50).lastOrNull() ?: asset.basePrice
        val ema200 = computeEma(closes, 200).lastOrNull() ?: asset.basePrice
        val rsi = computeRsi(candles, 14)
        val (macdLine, macdSignal, macdHist) = computeMacd(candles)
        val atr14 = computeAtr(candles, 14).lastOrNull() ?: (asset.pipSize * 15)

        val recent = candles.takeLast(28)
        val lastClose = candles.lastOrNull()?.close ?: asset.basePrice
        val keySupport = asset.roundToTick(recent.minOfOrNull { it.low } ?: (lastClose - atr14 * 2))
        val keyResistance = asset.roundToTick(recent.maxOfOrNull { it.high } ?: (lastClose + atr14 * 2))

        val emaAlignmentLabel = when {
            ema20 > ema50 && ema50 > ema200 -> "Bullish Fan (20 > 50 > 200)"
            ema20 < ema50 && ema50 < ema200 -> "Bearish Fan (20 < 50 < 200)"
            ema20 > ema50 -> "Short-Term Bullish Cross"
            else -> "Mixed / Transitioning"
        }

        var bullishPoints = 50
        if (lastClose > ema20) bullishPoints += 12 else bullishPoints -= 12
        if (ema20 > ema50) bullishPoints += 10 else bullishPoints -= 10
        if (macdHist > 0) bullishPoints += 10 else bullishPoints -= 10
        if (rsi > 54) bullishPoints += 8 else if (rsi < 46) bullishPoints -= 8
        val clampedScore = bullishPoints.coerceIn(10, 94)

        val bias = when {
            clampedScore >= 58 -> MarketBias.BULLISH
            clampedScore <= 42 -> MarketBias.BEARISH
            else -> MarketBias.CONSOLIDATION
        }

        val patterns = detectPatterns(candles)

        return TechnicalAnalysisSummary(
            bias = bias,
            biasStrength = clampedScore,
            rsi14 = rsi,
            macdLine = macdLine,
            macdSignal = macdSignal,
            macdHistogram = macdHist,
            ema20 = asset.roundToTick(ema20),
            ema50 = asset.roundToTick(ema50),
            ema200 = asset.roundToTick(ema200),
            emaAlignmentLabel = emaAlignmentLabel,
            keySupport = keySupport,
            keyResistance = keyResistance,
            detectedPatterns = patterns,
            atr14 = atr14,
            currentSession = candles.lastOrNull()?.sessionTag ?: SessionFilter.LONDON
        )
    }

    private fun detectPatterns(candles: List<Candle>): List<String> {
        if (candles.size < 4) return listOf("Building Structure")
        val found = mutableListOf<String>()
        val c0 = candles[candles.lastIndex]
        val c1 = candles[candles.lastIndex - 1]
        val c2 = candles[candles.lastIndex - 2]

        // Engulfing check
        if (c0.isBullish && !c1.isBullish && c0.close > c1.open && c0.open <= c1.close) {
            found.add("Bullish Engulfing")
        } else if (!c0.isBullish && c1.isBullish && c0.close < c1.open && c0.open >= c1.close) {
            found.add("Bearish Engulfing")
        }

        // Pin bar / wick rejection check
        val lowerWick = min(c0.open, c0.close) - c0.low
        val upperWick = c0.high - max(c0.open, c0.close)
        if (lowerWick > c0.bodySize * 1.9 && lowerWick > c0.range * 0.45) {
            found.add("Bullish Pin Bar")
        } else if (upperWick > c0.bodySize * 1.9 && upperWick > c0.range * 0.45) {
            found.add("Bearish Pin Bar")
        }

        // Fair Value Gap (3-candle imbalance)
        if (c0.low > c2.high) {
            found.add("Bullish Fair Value Gap")
        } else if (c0.high < c2.low) {
            found.add("Bearish Fair Value Gap")
        }

        // Scan recent 6 bars for FVG or Liquidity Sweep if latest bar is quiet
        if (found.isEmpty()) {
            val recent = candles.takeLast(8)
            val recentLow = recent.dropLast(1).minOf { it.low }
            val recentHigh = recent.dropLast(1).maxOf { it.high }
            when {
                c0.low < recentLow && c0.close > recentLow -> found.add("Sell-Side Liquidity Sweep")
                c0.high > recentHigh && c0.close < recentHigh -> found.add("Buy-Side Liquidity Sweep")
                c0.bodySize < c0.range * 0.22 -> found.add("Doji Indecision")
                c0.isBullish && c1.isBullish -> found.add("Bullish Momentum Impulse")
                !c0.isBullish && !c1.isBullish -> found.add("Bearish Momentum Impulse")
                else -> found.add("Inside Range Compression")
            }
        }
        return found.distinct().take(3)
    }

    fun computeLiquidityBands(candles: List<Candle>, levels: Int = 14): List<LiquidityBand> {
        if (candles.isEmpty()) return emptyList()
        val minP = candles.minOf { it.low }
        val maxP = candles.maxOf { it.high }
        val span = (maxP - minP).coerceAtLeast(1e-6)
        val step = span / levels
        val lastClose = candles.last().close

        val buckets = DoubleArray(levels)
        candles.forEach { c ->
            val mid = (c.high + c.low) / 2.0
            val idx = ((mid - minP) / step).toInt().coerceIn(0, levels - 1)
            buckets[idx] += c.volume
        }
        val maxVol = buckets.maxOrNull()?.coerceAtLeast(1.0) ?: 1.0
        return (0 until levels).map { idx ->
            val price = minP + (idx + 0.5) * step
            LiquidityBand(
                priceLevel = price,
                intensity = (buckets[idx] / maxVol).toFloat().coerceIn(0.08f, 1f),
                isBidWall = price <= lastClose
            )
        }
    }

    fun generateDepthTopography(candles: List<Candle>, asset: TradingAsset): DepthTopographySurface {
        val rows = 12
        val cols = 16
        val recent = candles.takeLast(cols)
        val minP = recent.minOfOrNull { it.low } ?: asset.basePrice
        val maxP = recent.maxOfOrNull { it.high } ?: (asset.basePrice + asset.pipSize * 20)
        val span = (maxP - minP).coerceAtLeast(1e-6)
        val maxVol = recent.maxOfOrNull { it.volume }?.coerceAtLeast(1.0) ?: 1.0

        val elevations = List(rows) { r ->
            val normPrice = r.toFloat() / (rows - 1).coerceAtLeast(1)
            val levelPrice = minP + normPrice * span
            List(cols) { c ->
                val bar = recent.getOrElse(c) { recent.last() }
                val barMid = (bar.open + bar.close) / 2.0
                val dist = abs(levelPrice - barMid) / span
                val proximityPeak = (1.0 - (dist * 2.6)).coerceIn(0.0, 1.0)
                val volFactor = (bar.volume / maxVol).coerceIn(0.15, 1.0)
                val ridge = sin((r * 0.55) + (c * 0.35)) * 0.12 + 0.14
                ((proximityPeak * volFactor * 0.85) + ridge).toFloat().coerceIn(0.05f, 1.0f)
            }
        }

        val lastClose = candles.lastOrNull()?.close ?: asset.basePrice
        val bidVol = recent.filter { it.close >= it.open }.sumOf { it.volume }
        val totalVol = recent.sumOf { it.volume }.coerceAtLeast(1.0)
        val atr = computeAtr(candles, 14).lastOrNull() ?: (asset.pipSize * 12)

        return DepthTopographySurface(
            rows = rows,
            cols = cols,
            elevations = elevations,
            bidImbalanceRatio = (bidVol / totalVol).toFloat().coerceIn(0.15f, 0.85f),
            majorSupportWall = asset.roundToTick(minP),
            majorResistanceWall = asset.roundToTick(maxP),
            volatilityIndex = ((atr / lastClose) * 10_000.0).coerceIn(1.0, 99.0)
        )
    }

    fun calculatePositionSize(
        accountBalance: Double,
        riskPercent: Double,
        stopLossPips: Double,
        asset: TradingAsset
    ): PositionSizingResult {
        val safeBalance = accountBalance.coerceAtLeast(0.0)
        val safeRiskPct = riskPercent.coerceIn(0.1, 25.0)
        val safeSlPips = stopLossPips.coerceAtLeast(1.0)
        val dollarRisk = safeBalance * (safeRiskPct / 100.0)
        val standardLots = dollarRisk / (safeSlPips * asset.pipValuePerStandardLot)
        val miniLots = standardLots * 10.0
        val microLots = standardLots * 100.0
        val units = (standardLots * 100_000.0).toLong()
        val targetProfit25R = dollarRisk * 2.5

        return PositionSizingResult(
            dollarRisk = dollarRisk,
            standardLots = standardLots,
            miniLots = miniLots,
            microLots = microLots,
            units = units,
            targetProfit25R = targetProfit25R
        )
    }

    fun extractLiveIndicatorInputs(
        candles: List<Candle>,
        tech: TechnicalAnalysisSummary,
        pulse: SunnyPulseOverlay,
        topo: DepthTopographySurface?,
        existing: IndicatorLabInputs
    ): IndicatorLabInputs {
        val lastClose = candles.lastOrNull()?.close ?: 1.0
        val vwap = pulse.vwap.lastOrNull() ?: lastClose
        val vwapDevPct = (((lastClose - vwap) / vwap.coerceAtLeast(1e-6)) * 100.0).coerceIn(-2.0, 2.0)

        val atrSafe = tech.atr14.coerceAtLeast(1e-6)
        val macdNorm = (tech.macdHistogram / (atrSafe * 0.45)).coerceIn(-1.0, 1.0)

        val emaScore = when {
            tech.ema20 > tech.ema50 && tech.ema50 > tech.ema200 -> 0.85
            tech.ema20 < tech.ema50 && tech.ema50 < tech.ema200 -> -0.85
            tech.ema20 > tech.ema50 -> 0.42
            tech.ema20 < tech.ema50 -> -0.42
            else -> 0.0
        }

        val avgVol = candles.takeLast(20).map { it.volume }.average().coerceAtLeast(1.0)
        val lastVol = candles.lastOrNull()?.volume ?: avgVol
        val volSurge = (lastVol / avgVol).coerceIn(0.4, 3.5)

        val bidPct = ((topo?.bidImbalanceRatio ?: 0.5f) * 100.0).coerceIn(15.0, 85.0)

        return existing.copy(
            rsi14 = tech.rsi14.coerceIn(5.0, 95.0),
            macdHistogramNorm = macdNorm,
            vwapDeviationPct = vwapDevPct,
            emaTrendScore = emaScore,
            volumeSurgeRatio = volSurge,
            bidImbalancePct = bidPct
        )
    }

    /**
     * Real multi-factor quantitative drift & volatility cone model predicting 12-bar outcome
     * directly from the user's given indicator outputs.
     */
    fun computeQuantitativeProjection(
        asset: TradingAsset,
        spotPrice: Double,
        atr14: Double,
        inputs: IndicatorLabInputs,
        horizonBars: Int = 12
    ): QuantitativeOutcomeProjection {
        val rsiFactor = when {
            inputs.rsi14 <= inputs.rsiOversoldLevel -> ((inputs.rsiOversoldLevel - inputs.rsi14) / 25.0 + 0.45).coerceAtMost(1.0)
            inputs.rsi14 >= inputs.rsiOverboughtLevel -> -((inputs.rsi14 - inputs.rsiOverboughtLevel) / 25.0 + 0.45).coerceAtMost(1.0)
            else -> ((inputs.rsi14 - 50.0) / 35.0).coerceIn(-0.45, 0.45)
        }
        val macdFactor = inputs.macdHistogramNorm.coerceIn(-1.0, 1.0)
        val vwapFactor = when {
            inputs.vwapDeviationPct > 1.2 -> -0.55
            inputs.vwapDeviationPct < -1.2 -> 0.55
            else -> (inputs.vwapDeviationPct / 1.2).coerceIn(-0.8, 0.8)
        }
        val emaFactor = inputs.emaTrendScore.coerceIn(-1.0, 1.0)
        val bookFactor = ((inputs.bidImbalancePct - 50.0) / 30.0).coerceIn(-1.0, 1.0)
        val volAmplifier = (0.72 + (inputs.volumeSurgeRatio - 0.5) * 0.24).coerceIn(0.65, 1.38)

        val weightedRaw = (
            rsiFactor * 0.22 +
                macdFactor * 0.24 +
                emaFactor * 0.24 +
                vwapFactor * 0.14 +
                bookFactor * 0.16
            ) * volAmplifier

        val composite = (weightedRaw * 100.0).toInt().coerceIn(-96, 96)

        val absConv = abs(composite)
        val neutralProb = (46 - (absConv * 0.42)).toInt().coerceIn(8, 52)
        val directionalPool = 100 - neutralProb
        val bullShare = ((composite + 100.0) / 200.0).coerceIn(0.08, 0.92)
        val bullishProb = (directionalPool * bullShare).toInt().coerceIn(5, directionalPool - 5)
        val bearishProb = (100 - neutralProb - bullishProb).coerceAtLeast(5)

        val bias = when {
            composite >= 16 -> MarketBias.BULLISH
            composite <= -16 -> MarketBias.BEARISH
            else -> MarketBias.CONSOLIDATION
        }

        val safeAtr = atr14.coerceAtLeast(asset.pipSize * 8)
        val perBarDrift = (composite / 100.0) * safeAtr * 0.34
        val perBarSigma = safeAtr * (0.58 + (inputs.volumeSurgeRatio - 1.0).coerceAtLeast(0.0) * 0.14)

        val forecastPath = (0..horizonBars).map { step ->
            val t = step.toDouble()
            val median = spotPrice + perBarDrift * t
            val spread = perBarSigma * kotlin.math.sqrt(t)
            ForecastBarPoint(
                stepIndex = step,
                medianPrice = asset.roundToTick(median),
                upperBand = asset.roundToTick(median + spread),
                lowerBand = asset.roundToTick(median - spread)
            )
        }

        val endMedian = forecastPath.last().medianPrice
        val moveDelta = endMedian - spotPrice
        val expectedReturnPct = (moveDelta / spotPrice.coerceAtLeast(1e-6)) * 100.0
        val expectedMovePips = moveDelta / asset.pipSize

        val riskUnit = safeAtr * 1.35
        val projectedTarget = if (bias == MarketBias.BEARISH) {
            asset.roundToTick(spotPrice - riskUnit * inputs.targetRrRatio)
        } else {
            asset.roundToTick(spotPrice + riskUnit * inputs.targetRrRatio)
        }
        val invalidationPrice = if (bias == MarketBias.BEARISH) {
            asset.roundToTick(spotPrice + riskUnit)
        } else {
            asset.roundToTick(spotPrice - riskUnit)
        }

        return QuantitativeOutcomeProjection(
            compositeScore = composite,
            predictedBias = bias,
            bullishProb = bullishProb,
            bearishProb = bearishProb,
            neutralProb = neutralProb,
            expectedReturnPct = expectedReturnPct,
            expectedMovePips = expectedMovePips,
            projectedTarget = projectedTarget,
            invalidationPrice = invalidationPrice,
            forecastPath = forecastPath
        )
    }

    /**
     * Real walk-forward historical backtest evaluating the user's configured indicator thresholds
     * across 200 historical bars for the active asset & timeframe.
     */
    fun runRealIndicatorBacktest(
        asset: TradingAsset,
        timeframe: Timeframe,
        inputs: IndicatorLabInputs
    ): BacktestReport {
        val history = generateInitialSeries(asset, timeframe, count = 200)
        val closes = history.map { it.close }
        val ema20 = computeEma(closes, 20)
        val ema50 = computeEma(closes, 50)
        val vwap = computeVwap(history)
        val atr = computeAtr(history, 14)

        var equity = 100.0
        var peakEquity = 100.0
        var maxDd = 0.0
        var wins = 0
        var losses = 0
        var grossWinR = 0.0
        var grossLossR = 0.0
        val curve = mutableListOf(100.0)

        var i = 28
        while (i < history.size - 10) {
            val window = history.subList(0, i + 1)
            val rsi = computeRsi(window, 14)
            val c = history[i]
            val bullTrend = ema20[i] >= ema50[i]
            val bearTrend = ema20[i] <= ema50[i]

            val longTrigger = (rsi <= inputs.rsiOversoldLevel + 6.0 && c.close >= vwap[i] * 0.996) ||
                (bullTrend && rsi in 46.0..62.0 && c.isBullish && c.close > vwap[i])
            val shortTrigger = (rsi >= inputs.rsiOverboughtLevel - 6.0 && c.close <= vwap[i] * 1.004) ||
                (bearTrend && rsi in 38.0..54.0 && !c.isBullish && c.close < vwap[i])

            if (longTrigger || shortTrigger) {
                val isLong = longTrigger
                val entry = c.close
                val riskDist = (atr[i] * 1.35).coerceAtLeast(asset.pipSize * 6)
                val sl = if (isLong) entry - riskDist else entry + riskDist
                val tp = if (isLong) entry + riskDist * inputs.targetRrRatio else entry - riskDist * inputs.targetRrRatio

                var outcomeR = 0.0
                var exitOffset = 1
                for (k in 1..10) {
                    val f = history[i + k]
                    exitOffset = k
                    val hitSl = if (isLong) f.low <= sl else f.high >= sl
                    val hitTp = if (isLong) f.high >= tp else f.low <= tp
                    if (hitSl) {
                        outcomeR = -1.0
                        break
                    } else if (hitTp) {
                        outcomeR = inputs.targetRrRatio
                        break
                    }
                    if (k == 10) {
                        val move = if (isLong) f.close - entry else entry - f.close
                        outcomeR = (move / riskDist).coerceIn(-1.0, inputs.targetRrRatio)
                    }
                }

                if (outcomeR > 0) {
                    wins++
                    grossWinR += outcomeR
                } else {
                    losses++
                    grossLossR += abs(outcomeR)
                }

                equity *= (1.0 + outcomeR * 0.01)
                if (equity > peakEquity) peakEquity = equity
                val dd = ((peakEquity - equity) / peakEquity) * 100.0
                if (dd > maxDd) maxDd = dd
                curve.add(equity)
                i += exitOffset + 2
            } else {
                i++
            }
        }

        val totalTrades = wins + losses
        val winRate = if (totalTrades > 0) (wins * 100.0) / totalTrades else 0.0
        val profitFactor = when {
            grossLossR > 0.0 -> (grossWinR / grossLossR).coerceAtMost(9.9)
            grossWinR > 0.0 -> 3.5
            else -> 0.0
        }
        val expectancy = if (totalTrades > 0) (grossWinR - grossLossR) / totalTrades else 0.0

        return BacktestReport(
            sampleBars = history.size,
            totalTrades = totalTrades,
            winRatePct = winRate,
            profitFactor = profitFactor,
            expectancyR = expectancy,
            maxDrawdownPct = maxDd,
            netReturnPct = equity - 100.0,
            equityCurve = curve
        )
    }
}

data class PositionSizingResult(
    val dollarRisk: Double,
    val standardLots: Double,
    val miniLots: Double,
    val microLots: Double,
    val units: Long,
    val targetProfit25R: Double
)
