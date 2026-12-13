package com.example.ui.charts

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.Candle
import com.example.data.ChartMode
import com.example.data.DepthTopographySurface
import com.example.data.LiquidityBand
import com.example.data.SignalDirection
import com.example.data.SunnyPulseConfig
import com.example.data.SunnyPulseOverlay
import com.example.data.TradingAsset
import com.example.ui.theme.CrimsonBearish
import com.example.ui.theme.CyanLiquidity
import com.example.ui.theme.EmeraldBullish
import com.example.ui.theme.GoldLight
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalTerminalAppearance
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

@Composable
fun TradingChartPanel(
    asset: TradingAsset,
    mode: ChartMode,
    candles: List<Candle>,
    heikinAshiCandles: List<Candle>,
    sunnyPulse: SunnyPulseOverlay,
    sunnyPulseConfig: SunnyPulseConfig,
    sunnyPulseEnabled: Boolean,
    liquidityBands: List<LiquidityBand>,
    depthTopography: DepthTopographySurface?,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = ObsidianSurface,
        border = BorderStroke(1.dp, ObsidianBorder)
    ) {
        when (mode) {
            ChartMode.CANDLESTICK -> PriceActionChartCanvas(
                asset = asset,
                candles = candles,
                sunnyPulse = sunnyPulse,
                sunnyPulseConfig = sunnyPulseConfig,
                sunnyPulseEnabled = sunnyPulseEnabled,
                liquidityBands = emptyList(),
                isHeatmapArea = false,
                badgeLabel = "JAPANESE CANDLESTICKS"
            )
            ChartMode.HEIKIN_ASHI -> PriceActionChartCanvas(
                asset = asset,
                candles = heikinAshiCandles,
                sunnyPulse = sunnyPulse,
                sunnyPulseConfig = sunnyPulseConfig,
                sunnyPulseEnabled = sunnyPulseEnabled,
                liquidityBands = emptyList(),
                isHeatmapArea = false,
                badgeLabel = "HEIKIN-ASHI TREND"
            )
            ChartMode.LIQUIDITY_HEATMAP -> PriceActionChartCanvas(
                asset = asset,
                candles = candles,
                sunnyPulse = sunnyPulse,
                sunnyPulseConfig = sunnyPulseConfig,
                sunnyPulseEnabled = sunnyPulseEnabled,
                liquidityBands = liquidityBands,
                isHeatmapArea = true,
                badgeLabel = "LIQUIDITY HEATMAP"
            )
            ChartMode.DEPTH_3D_TOPOGRAPHY -> Depth3DTopographyCanvas(
                asset = asset,
                surface = depthTopography
            )
        }
    }
}

@Composable
private fun PriceActionChartCanvas(
    asset: TradingAsset,
    candles: List<Candle>,
    sunnyPulse: SunnyPulseOverlay,
    sunnyPulseConfig: SunnyPulseConfig,
    sunnyPulseEnabled: Boolean,
    liquidityBands: List<LiquidityBand>,
    isHeatmapArea: Boolean,
    badgeLabel: String
) {
    val visibleCount = min(candles.size, 42)
    val startIndex = (candles.size - visibleCount).coerceAtLeast(0)
    val visibleCandles = remember(candles, visibleCount) { candles.takeLast(visibleCount) }
    val textMeasurer = rememberTextMeasurer()
    val appearance = LocalTerminalAppearance.current
    val bullColor = appearance.bullColor
    val bearColor = appearance.bearColor
    val accentColor = appearance.accentColor
    val accentLight = appearance.accentLight

    var scrubIndex by remember { mutableStateOf<Int?>(null) }

    Box(modifier = Modifier.fillMaxSize()) {
        if (visibleCandles.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Streaming market feed…", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
            }
            return@Box
        }

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 34.dp, bottom = 8.dp, start = 8.dp, end = 6.dp)
                .pointerInput(visibleCandles.size) {
                    detectDragGestures(
                        onDragEnd = { scrubIndex = null },
                        onDragCancel = { scrubIndex = null },
                        onDrag = { change, _ ->
                            val chartW = (size.width - 64.dp.toPx()).coerceAtLeast(1f)
                            val frac = (change.position.x / chartW).coerceIn(0f, 0.999f)
                            scrubIndex = (frac * visibleCandles.size).toInt().coerceIn(0, visibleCandles.lastIndex)
                        }
                    )
                }
        ) {
            val rightAxisWidth = 62.dp.toPx()
            val chartW = (size.width - rightAxisWidth).coerceAtLeast(40f)
            val chartH = size.height
            val volumeBandH = chartH * 0.16f
            val priceAreaH = chartH - volumeBandH - 12f

            var minP = visibleCandles.minOf { it.low }
            var maxP = visibleCandles.maxOf { it.high }
            if (sunnyPulseEnabled && sunnyPulse.atrLower.size == candles.size) {
                val sliceLow = sunnyPulse.atrLower.subList(startIndex, candles.size).minOrNull() ?: minP
                val sliceHigh = sunnyPulse.atrUpper.subList(startIndex, candles.size).maxOrNull() ?: maxP
                minP = min(minP, sliceLow)
                maxP = max(maxP, sliceHigh)
            }
            val pad = (maxP - minP).coerceAtLeast(asset.pipSize * 4) * 0.10
            val pLow = minP - pad
            val pHigh = maxP + pad
            val pSpan = (pHigh - pLow).coerceAtLeast(1e-6)

            fun priceToY(p: Double): Float {
                val norm = ((pHigh - p) / pSpan).toFloat()
                return (norm * priceAreaH).coerceIn(4f, priceAreaH)
            }

            // 1. Subtle horizontal price grid & axis labels
            val gridSteps = 4
            for (g in 0..gridSteps) {
                val frac = g.toFloat() / gridSteps
                val y = frac * priceAreaH
                val levelPrice = pHigh - frac * pSpan
                if (appearance.showChartGrid) {
                    drawLine(
                        color = ObsidianBorder.copy(alpha = 0.45f),
                        start = Offset(0f, y),
                        end = Offset(chartW, y),
                        strokeWidth = 1f
                    )
                }
                drawPriceLabel(
                    measurer = textMeasurer,
                    text = asset.formatPrice(levelPrice),
                    x = chartW + 6.dp.toPx(),
                    y = (y - 7.dp.toPx()).coerceAtLeast(0f),
                    color = TextMuted
                )
            }

            // 2. Liquidity Heatmap horizontal volume bands
            if (isHeatmapArea && liquidityBands.isNotEmpty()) {
                val bandHeight = (priceAreaH / liquidityBands.size).coerceAtLeast(6f)
                liquidityBands.forEach { band ->
                    val y = priceToY(band.priceLevel)
                    val bandColor = if (band.isBidWall) bullColor else bearColor
                    val bandWidth = chartW * (0.25f + band.intensity * 0.75f)
                    drawRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                bandColor.copy(alpha = band.intensity * 0.34f),
                                bandColor.copy(alpha = band.intensity * 0.08f),
                                Color.Transparent
                            ),
                            startX = 0f,
                            endX = bandWidth
                        ),
                        topLeft = Offset(0f, (y - bandHeight / 2f).coerceIn(0f, priceAreaH - bandHeight)),
                        size = Size(bandWidth, bandHeight)
                    )
                }
            }

            val stepX = chartW / visibleCandles.size.coerceAtLeast(1)
            val candleW = (stepX * 0.64f).coerceIn(3f, 16f)

            // 3. Sunny Pulse Alpha ATR Dynamic Stop-Loss Channel & EMA Ribbon + VWAP
            if (sunnyPulseEnabled && sunnyPulse.vwap.size == candles.size) {
                val atrFillPath = Path()
                val upperPath = Path()
                val lowerPath = Path()
                val emaFastPath = Path()
                val emaMidPath = Path()
                val vwapPath = Path()

                for (i in visibleCandles.indices) {
                    val globalIdx = startIndex + i
                    val x = (i + 0.5f) * stepX
                    val yUp = priceToY(sunnyPulse.atrUpper[globalIdx])
                    val yLow = priceToY(sunnyPulse.atrLower[globalIdx])
                    val yFast = priceToY(sunnyPulse.emaFast[globalIdx])
                    val yMid = priceToY(sunnyPulse.emaMid[globalIdx])
                    val yVwap = priceToY(sunnyPulse.vwap[globalIdx])

                    if (i == 0) {
                        upperPath.moveTo(x, yUp)
                        lowerPath.moveTo(x, yLow)
                        emaFastPath.moveTo(x, yFast)
                        emaMidPath.moveTo(x, yMid)
                        vwapPath.moveTo(x, yVwap)
                        atrFillPath.moveTo(x, yUp)
                    } else {
                        upperPath.lineTo(x, yUp)
                        lowerPath.lineTo(x, yLow)
                        emaFastPath.lineTo(x, yFast)
                        emaMidPath.lineTo(x, yMid)
                        vwapPath.lineTo(x, yVwap)
                        atrFillPath.lineTo(x, yUp)
                    }
                }
                for (i in visibleCandles.lastIndex downTo 0) {
                    val globalIdx = startIndex + i
                    val x = (i + 0.5f) * stepX
                    atrFillPath.lineTo(x, priceToY(sunnyPulse.atrLower[globalIdx]))
                }
                atrFillPath.close()

                if (sunnyPulseConfig.showAtrBands) {
                    drawPath(atrFillPath, color = CyanLiquidity.copy(alpha = 0.055f))
                    drawPath(
                        upperPath,
                        color = CyanLiquidity.copy(alpha = 0.35f),
                        style = Stroke(width = 1.2f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f)))
                    )
                    drawPath(
                        lowerPath,
                        color = CyanLiquidity.copy(alpha = 0.35f),
                        style = Stroke(width = 1.2f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f)))
                    )
                }
                if (sunnyPulseConfig.showEmaRibbon) {
                    drawPath(emaFastPath, color = bullColor.copy(alpha = 0.7f), style = Stroke(width = 1.6f))
                    drawPath(emaMidPath, color = CyanLiquidity.copy(alpha = 0.65f), style = Stroke(width = 1.6f))
                }
                if (sunnyPulseConfig.showVwap) {
                    drawPath(
                        vwapPath,
                        color = accentColor.copy(alpha = 0.90f),
                        style = Stroke(width = 1.8f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 5f)))
                    )
                }
            }

            // 4. Volume Histogram
            val maxVol = visibleCandles.maxOf { it.volume }.coerceAtLeast(1.0)
            visibleCandles.forEachIndexed { i, c ->
                val x = (i + 0.5f) * stepX
                val vh = ((c.volume / maxVol).toFloat() * volumeBandH).coerceAtLeast(2f)
                val vColor = if (c.isBullish) bullColor.copy(alpha = 0.24f) else bearColor.copy(alpha = 0.24f)
                drawRect(
                    color = vColor,
                    topLeft = Offset(x - candleW / 2f, chartH - vh),
                    size = Size(candleW, vh)
                )
            }

            // 5. Candles OR Heatmap Area Curve
            if (isHeatmapArea) {
                val linePath = Path()
                val fillPath = Path()
                visibleCandles.forEachIndexed { i, c ->
                    val x = (i + 0.5f) * stepX
                    val y = priceToY(c.close)
                    if (i == 0) {
                        linePath.moveTo(x, y)
                        fillPath.moveTo(x, priceAreaH)
                        fillPath.lineTo(x, y)
                    } else {
                        linePath.lineTo(x, y)
                        fillPath.lineTo(x, y)
                    }
                    if (i == visibleCandles.lastIndex) {
                        fillPath.lineTo(x, priceAreaH)
                        fillPath.close()
                    }
                }
                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(accentColor.copy(alpha = 0.28f), Color.Transparent),
                        startY = 0f,
                        endY = priceAreaH
                    )
                )
                drawPath(linePath, color = accentColor, style = Stroke(width = 2.6f))
            } else {
                visibleCandles.forEachIndexed { i, c ->
                    val x = (i + 0.5f) * stepX
                    val yHigh = priceToY(c.high)
                    val yLow = priceToY(c.low)
                    val yOpen = priceToY(c.open)
                    val yClose = priceToY(c.close)
                    val color = if (c.isBullish) bullColor else bearColor

                    // Wick
                    drawLine(
                        color = color,
                        start = Offset(x, yHigh),
                        end = Offset(x, yLow),
                        strokeWidth = 1.6f
                    )
                    // Body
                    val top = min(yOpen, yClose)
                    val bodyH = max(2.2f, kotlin.math.abs(yClose - yOpen))
                    if (c.isBullish && appearance.hollowBullCandles) {
                        drawRect(
                            color = ObsidianSurface,
                            topLeft = Offset(x - candleW / 2f, top),
                            size = Size(candleW, bodyH)
                        )
                        drawRect(
                            color = color,
                            topLeft = Offset(x - candleW / 2f, top),
                            size = Size(candleW, bodyH),
                            style = Stroke(width = 1.8f)
                        )
                    } else {
                        drawRect(
                            color = color,
                            topLeft = Offset(x - candleW / 2f, top),
                            size = Size(candleW, bodyH)
                        )
                    }
                }
            }

            // 6. Sunny Pulse Liquidity Sweep Diamonds & LONG/SHORT Entry Badges
            if (sunnyPulseEnabled) {
                if (sunnyPulseConfig.showSweepMarkers) {
                    sunnyPulse.sweepIndices.forEach { globalIdx ->
                        val localIdx = globalIdx - startIndex
                        if (localIdx in visibleCandles.indices) {
                            val c = visibleCandles[localIdx]
                            val x = (localIdx + 0.5f) * stepX
                            val y = if (c.isBullish) priceToY(c.low) + 7f else priceToY(c.high) - 7f
                            drawCircle(color = accentColor, radius = 4.2f, center = Offset(x, y))
                        }
                    }
                }

                sunnyPulse.signals.forEach { sig ->
                    val localIdx = sig.candleIndex - startIndex
                    if (localIdx in visibleCandles.indices) {
                        val c = visibleCandles[localIdx]
                        val x = (localIdx + 0.5f) * stepX
                        val isLong = sig.direction == SignalDirection.LONG
                        val pillColor = if (isLong) bullColor else bearColor
                        val label = if (isLong) "LONG" else "SHORT"
                        val yAnchor = if (isLong) {
                            (priceToY(c.low) + 12f).coerceAtMost(priceAreaH - 16f)
                        } else {
                            (priceToY(c.high) - 22f).coerceAtLeast(4f)
                        }
                        val pillW = 36.dp.toPx()
                        val pillH = 14.dp.toPx()
                        drawRoundRect(
                            color = pillColor,
                            topLeft = Offset((x - pillW / 2f).coerceIn(2f, chartW - pillW - 2f), yAnchor),
                            size = Size(pillW, pillH),
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(6f, 6f)
                        )
                        drawText(
                            textMeasurer = textMeasurer,
                            text = label,
                            topLeft = Offset((x - pillW / 2f + 5.dp.toPx()).coerceIn(6f, chartW - pillW + 3f), yAnchor + 1.5.dp.toPx()),
                            style = TextStyle(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 8.sp,
                                color = ObsidianVoid
                            )
                        )
                    }
                }
            }

            // 7. Live Spot Price Dashed Line & Highlighted Tag
            val lastClose = visibleCandles.last().close
            val yLast = priceToY(lastClose)
            val liveColor = if (visibleCandles.last().isBullish) bullColor else bearColor
            drawLine(
                color = liveColor.copy(alpha = 0.78f),
                start = Offset(0f, yLast),
                end = Offset(chartW, yLast),
                strokeWidth = 1.4f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 5f))
            )
            drawRoundRect(
                color = liveColor,
                topLeft = Offset(chartW + 2.dp.toPx(), (yLast - 9.dp.toPx()).coerceIn(0f, priceAreaH - 18.dp.toPx())),
                size = Size(rightAxisWidth - 4.dp.toPx(), 18.dp.toPx()),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(5f, 5f)
            )
            drawPriceLabel(
                measurer = textMeasurer,
                text = asset.formatPrice(lastClose),
                x = chartW + 5.dp.toPx(),
                y = (yLast - 6.dp.toPx()).coerceIn(2f, priceAreaH - 16.dp.toPx()),
                color = ObsidianVoid,
                bold = true
            )

            // 8. Interactive Scrub Crosshair
            scrubIndex?.let { idx ->
                val c = visibleCandles[idx]
                val x = (idx + 0.5f) * stepX
                val y = priceToY(c.close)
                drawLine(
                    color = accentLight.copy(alpha = 0.7f),
                    start = Offset(x, 0f),
                    end = Offset(x, chartH),
                    strokeWidth = 1.2f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 4f))
                )
                drawCircle(color = accentColor, radius = 5f, center = Offset(x, y))
            }
        }

        // Top Floating Legend / Scrub OHLC Bar
        val inspected = scrubIndex?.let { visibleCandles.getOrNull(it) } ?: visibleCandles.last()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = badgeLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = GoldPrimary,
                    fontWeight = FontWeight.Bold
                )
                if (sunnyPulseEnabled) {
                    Text(
                        text = "• ${sunnyPulseConfig.presetName.uppercase()}",
                        style = MaterialTheme.typography.labelSmall,
                        color = EmeraldBullish
                    )
                }
            }
            Text(
                text = "O:${asset.formatPrice(inspected.open)}  C:${asset.formatPrice(inspected.close)}",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )
        }
    }
}

private fun DrawScope.drawPriceLabel(
    measurer: TextMeasurer,
    text: String,
    x: Float,
    y: Float,
    color: Color,
    bold: Boolean = false
) {
    drawText(
        textMeasurer = measurer,
        text = text,
        topLeft = Offset(x, y),
        style = TextStyle(
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
            fontSize = 9.sp,
            color = color
        )
    )
}

@Composable
private fun Depth3DTopographyCanvas(
    asset: TradingAsset,
    surface: DepthTopographySurface?
) {
    var yawDegrees by remember { mutableFloatStateOf(-32f) }
    var pitchDegrees by remember { mutableFloatStateOf(30f) }

    val pulseTransition = rememberInfiniteTransition(label = "topo_pulse")
    val breath by pulseTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "topo_breath"
    )

    Box(modifier = Modifier.fillMaxSize()) {
        if (surface == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Rendering 3D Volatility Surface…", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
            }
            return@Box
        }

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        yawDegrees = (yawDegrees + dragAmount.x * 0.35f).coerceIn(-75f, 75f)
                        pitchDegrees = (pitchDegrees + dragAmount.y * 0.25f).coerceIn(14f, 58f)
                    }
                }
        ) {
            val rows = surface.rows
            val cols = surface.cols
            val yawRad = yawDegrees * (PI / 180.0)
            val pitchRad = pitchDegrees * (PI / 180.0)
            val cosY = cos(yawRad).toFloat()
            val sinY = sin(yawRad).toFloat()
            val cosP = cos(pitchRad).toFloat()
            val sinP = sin(pitchRad).toFloat()

            val cx = size.width * 0.5f
            val cy = size.height * 0.58f
            val scale = size.minDimension * 0.62f

            fun project(r: Int, c: Int, zElev: Float): Offset {
                val nx = (c.toFloat() / (cols - 1) - 0.5f) * 1.55f
                val ny = (r.toFloat() / (rows - 1) - 0.5f) * 1.35f
                val nz = zElev * 0.62f + sin(breath + c * 0.45f) * 0.03f

                // Rotate around Y (yaw) and X (pitch) for true 3D perspective mesh
                val rx = nx * cosY - ny * sinY
                val ry = nx * sinY + ny * cosY
                val py = ry * cosP - nz * sinP
                val pz = ry * sinP + nz * cosP
                val persp = 2.4f / (2.4f + pz * 0.42f)

                return Offset(
                    x = cx + rx * scale * persp,
                    y = cy + (py - nz * 0.52f) * scale * persp
                )
            }

            // Precompute projected grid vertices
            val grid = Array(rows) { r ->
                Array(cols) { c ->
                    project(r, c, surface.elevations[r][c])
                }
            }

            // Paint shaded quads from back to front for clean 3D depth sorting
            for (r in 0 until rows - 1) {
                for (c in 0 until cols - 1) {
                    val p00 = grid[r][c]
                    val p10 = grid[r + 1][c]
                    val p11 = grid[r + 1][c + 1]
                    val p01 = grid[r][c + 1]
                    val avgElev = (
                        surface.elevations[r][c] +
                            surface.elevations[r + 1][c] +
                            surface.elevations[r + 1][c + 1] +
                            surface.elevations[r][c + 1]
                        ) * 0.25f

                    val isBidZone = r < rows / 2
                    val baseColor = when {
                        avgElev > 0.72f -> GoldPrimary
                        isBidZone -> EmeraldBullish
                        else -> CrimsonBearish
                    }

                    val quad = Path().apply {
                        moveTo(p00.x, p00.y)
                        lineTo(p10.x, p10.y)
                        lineTo(p11.x, p11.y)
                        lineTo(p01.x, p01.y)
                        close()
                    }
                    drawPath(quad, color = baseColor.copy(alpha = 0.08f + avgElev * 0.28f))
                    drawPath(quad, color = baseColor.copy(alpha = 0.35f + avgElev * 0.48f), style = Stroke(width = 1.1f))
                }
            }

            // Glowing live-price ridge spine along middle row
            val midRow = rows / 2
            val ridgePath = Path()
            for (c in 0 until cols) {
                val pt = grid[midRow][c]
                if (c == 0) ridgePath.moveTo(pt.x, pt.y) else ridgePath.lineTo(pt.x, pt.y)
            }
            drawPath(ridgePath, color = GoldLight, style = Stroke(width = 2.8f))
        }

        // Top HUD overlay
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "3D DEPTH & VOLATILITY TOPOGRAPHY",
                    style = MaterialTheme.typography.labelSmall,
                    color = GoldPrimary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Drag surface to orbit 3D camera",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "BID ${(surface.bidImbalanceRatio * 100).toInt()}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = EmeraldBullish,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "VOL ${"%.1f".format(surface.volatilityIndex)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = CyanLiquidity,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Bottom Support/Resistance Wall Telemetry
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "BID WALL: ${asset.formatPrice(surface.majorSupportWall)}",
                style = MaterialTheme.typography.labelSmall,
                color = EmeraldBullish
            )
            Text(
                text = "ASK WALL: ${asset.formatPrice(surface.majorResistanceWall)}",
                style = MaterialTheme.typography.labelSmall,
                color = CrimsonBearish
            )
        }
    }
}
