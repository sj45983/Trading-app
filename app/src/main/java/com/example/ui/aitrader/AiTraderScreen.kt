package com.example.ui.aitrader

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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AiTradeAction
import com.example.data.AiTradeDecision
import com.example.data.ClosedTradeRecord
import com.example.data.OpenTradePosition
import com.example.data.SignalDirection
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

private val TraderStrategies = listOf(
    "L-SMP Institutional",
    "Gold Scalper",
    "Swing Trend Rider",
    "Liquidity Reversal"
)

@Composable
fun AiTraderScreen(
    uiState: TerminalUiState,
    onSelectStrategyStyle: (String) -> Unit,
    onToggleAutoPilot: (Boolean) -> Unit,
    onScanNow: () -> Unit,
    onExecuteDecision: (AiTradeDecision) -> Unit,
    onMoveToBreakeven: (Long) -> Unit,
    onClosePosition: (Long) -> Unit,
    onResetPortfolio: () -> Unit,
    onDismissError: () -> Unit,
    modifier: Modifier = Modifier
) {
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
                                imageVector = Icons.Rounded.SmartToy,
                                contentDescription = null,
                                tint = GoldPrimary
                            )
                        }
                    }
                    Column {
                        Text(
                            text = "AUTONOMOUS AI TRADER",
                            style = MaterialTheme.typography.headlineSmall,
                            color = GoldLight,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Gemini Execution Engine • Paper Trading Desk",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
                IconButton(
                    onClick = onResetPortfolio,
                    modifier = Modifier.testTag("ai_trader_reset_portfolio")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Reset Paper Portfolio",
                        tint = TextSecondary
                    )
                }
            }
        }

        // 2. Live Paper Account Portfolio HUD
        item {
            PaperPortfolioCard(uiState = uiState)
        }

        // 3. Autonomous Auto-Pilot & Strategy Selector Card
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = ObsidianSurface,
                border = BorderStroke(
                    1.dp,
                    if (uiState.aiAutoPilotEnabled) EmeraldBullish.copy(alpha = 0.65f) else ObsidianBorder
                )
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
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(if (uiState.aiAutoPilotEnabled) EmeraldBullish else TextMuted)
                                )
                                Text(
                                    text = "AI AUTO-PILOT MODE",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (uiState.aiAutoPilotEnabled) EmeraldBullish else TextPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = "Monitors ${uiState.selectedAsset.symbol} live, auto-executes A+ Gemini signals & trails SL to Breakeven at TP1",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                        Switch(
                            checked = uiState.aiAutoPilotEnabled,
                            onCheckedChange = onToggleAutoPilot,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = ObsidianVoid,
                                checkedTrackColor = EmeraldBullish,
                                uncheckedThumbColor = TextSecondary,
                                uncheckedTrackColor = ObsidianSurfaceElevated
                            ),
                            modifier = Modifier.testTag("ai_autopilot_switch")
                        )
                    }

                    // Strategy Style Chips
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "EXECUTION MANDATE",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(TraderStrategies) { style ->
                                val selected = style == uiState.aiTraderStyle
                                Surface(
                                    onClick = { onSelectStrategyStyle(style) },
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (selected) GoldContainer else ObsidianSurfaceElevated,
                                    border = BorderStroke(1.dp, if (selected) GoldPrimary else ObsidianBorder),
                                    modifier = Modifier.testTag("ai_style_${style.lowercase().replace(" ", "_")}")
                                ) {
                                    Text(
                                        text = style,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selected) GoldLight else TextSecondary,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                    )
                                }
                            }
                        }
                    }

                    // One-Tap AI Market Scan CTA
                    Button(
                        onClick = onScanNow,
                        enabled = !uiState.isAiTraderScanning,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = GoldPrimary,
                            contentColor = ObsidianVoid
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("ai_trader_scan_button")
                    ) {
                        if (uiState.isAiTraderScanning) {
                            CircularProgressIndicator(
                                color = ObsidianVoid,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Gemini Scanning ${uiState.selectedAsset.symbol}…",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        } else {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "AI Scan ${uiState.selectedAsset.symbol} (${uiState.selectedTimeframe.label}) Now",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    uiState.aiTraderError?.let { err ->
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
                                IconButton(onClick = onDismissError) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Dismiss error", tint = GoldLight)
                                }
                            }
                        }
                    }
                }
            }
        }

        // 4. Latest Gemini AI Trade Ticket
        uiState.latestAiDecision?.let { decision ->
            item {
                AiTradeDecisionTicketCard(
                    decision = decision,
                    onExecute = { onExecuteDecision(decision) }
                )
            }
        }

        // 5. Active Open Positions
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "OPEN AI POSITIONS (${uiState.openPositions.size})",
                    style = MaterialTheme.typography.labelMedium,
                    color = GoldPrimary
                )
                Text(
                    text = "Live Mark-to-Market",
                    style = MaterialTheme.typography.labelSmall,
                    color = CyanLiquidity
                )
            }
        }

        if (uiState.openPositions.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = ObsidianSurface,
                    border = BorderStroke(1.dp, ObsidianBorder)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Bolt,
                            contentDescription = null,
                            tint = GoldPrimary.copy(alpha = 0.7f),
                            modifier = Modifier.size(28.dp)
                        )
                        Text(
                            text = "No Active Positions",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary
                        )
                        Text(
                            text = "Tap \"AI Scan Now\" for a Gemini trade verdict or toggle AI Auto-Pilot ON to run autonomous paper execution.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                }
            }
        } else {
            items(uiState.openPositions, key = { it.id }) { pos ->
                OpenPositionCard(
                    position = pos,
                    onMoveToBreakeven = { onMoveToBreakeven(pos.id) },
                    onClose = { onClosePosition(pos.id) }
                )
            }
        }

        // 6. Closed Trade History
        if (uiState.closedTrades.isNotEmpty()) {
            item {
                Text(
                    text = "RECENT CLOSED TRADES (${uiState.closedTrades.size})",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary
                )
            }
            items(uiState.closedTrades.take(8), key = { it.id }) { closed ->
                ClosedTradeRow(trade = closed)
            }
        }

        // 7. AI Execution Activity Feed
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
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "AI ENGINE TELEMETRY LOG",
                        style = MaterialTheme.typography.labelSmall,
                        color = GoldPrimary
                    )
                    uiState.aiExecutionLog.take(6).forEach { entry ->
                        Text(
                            text = "• $entry",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 11.sp,
                            color = TextSecondary
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun PaperPortfolioCard(uiState: TerminalUiState) {
    val unrealColor = if (uiState.totalUnrealizedPnl >= 0) EmeraldBullish else CrimsonBearish
    val realColor = if (uiState.totalRealizedPnl >= 0) EmeraldBullish else CrimsonBearish

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = ObsidianSurface,
        border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.45f))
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
                verticalAlignment = Alignment.Bottom
            ) {
                Column {
                    Text("TOTAL PAPER EQUITY", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    Text(
                        text = "$${"%,.2f".format(uiState.totalEquity)}",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold,
                        color = GoldLight
                    )
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (uiState.totalUnrealizedPnl >= 0) EmeraldDim else CrimsonDim
                ) {
                    Text(
                        text = "OPEN ${if (uiState.totalUnrealizedPnl >= 0) "+" else ""}$${"%.2f".format(uiState.totalUnrealizedPnl)}",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = unrealColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                PortfolioStatItem("BALANCE", "$${"%,.2f".format(uiState.paperBalance)}", TextPrimary)
                PortfolioStatItem(
                    "REALIZED PNL",
                    "${if (uiState.totalRealizedPnl >= 0) "+" else ""}$${"%.2f".format(uiState.totalRealizedPnl)}",
                    realColor
                )
                PortfolioStatItem(
                    "WIN RATE",
                    if (uiState.closedTrades.isEmpty()) "—" else "${uiState.winRatePercent}%",
                    CyanLiquidity
                )
            }
        }
    }
}

@Composable
private fun PortfolioStatItem(label: String, value: String, color: Color) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextMuted)
        Text(
            text = value,
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = color
        )
    }
}

@Composable
private fun AiTradeDecisionTicketCard(
    decision: AiTradeDecision,
    onExecute: () -> Unit
) {
    val actionColor = when (decision.action) {
        AiTradeAction.BUY -> EmeraldBullish
        AiTradeAction.SELL -> CrimsonBearish
        AiTradeAction.HOLD -> AmberNeutral
    }
    val actionBg = when (decision.action) {
        AiTradeAction.BUY -> EmeraldDim
        AiTradeAction.SELL -> CrimsonDim
        AiTradeAction.HOLD -> GoldContainer
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = ObsidianSurface,
        border = BorderStroke(1.4.dp, actionColor.copy(alpha = 0.65f))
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
                    Text("GEMINI AI VERDICT • ${decision.asset.symbol} (${decision.timeframe.label})", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    Text(decision.setupTag, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = actionBg,
                    border = BorderStroke(1.dp, actionColor)
                ) {
                    Text(
                        text = "${decision.action.name} • ${decision.confidence}%",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = actionColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            LinearProgressIndicator(
                progress = { decision.confidence / 100f },
                color = actionColor,
                trackColor = ObsidianSurfaceElevated,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
            )

            Text(
                text = decision.reasoning,
                style = MaterialTheme.typography.bodySmall,
                color = TextPrimary
            )

            // Trade Levels Matrix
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
                        Text("ENTRY: ${decision.asset.formatPrice(decision.entryPrice)}", style = MaterialTheme.typography.labelSmall, color = GoldLight)
                        Text("LOTS: ${"%.2f".format(decision.lotSize)}", style = MaterialTheme.typography.labelSmall, color = CyanLiquidity)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("SL: ${decision.asset.formatPrice(decision.stopLoss)}", style = MaterialTheme.typography.labelSmall, color = CrimsonBearish)
                        Text("TP1: ${decision.asset.formatPrice(decision.takeProfit1)}", style = MaterialTheme.typography.labelSmall, color = EmeraldBullish)
                        Text("TP2: ${decision.asset.formatPrice(decision.takeProfit2)}", style = MaterialTheme.typography.labelSmall, color = EmeraldBullish)
                    }
                }
            }

            if (decision.action != AiTradeAction.HOLD) {
                Button(
                    onClick = onExecute,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = actionColor,
                        contentColor = ObsidianVoid
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("execute_ai_trade_button")
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Execute ${decision.action.name} ${decision.asset.symbol} (${"%.2f".format(decision.lotSize)} Lots)",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }
}

@Composable
private fun OpenPositionCard(
    position: OpenTradePosition,
    onMoveToBreakeven: () -> Unit,
    onClose: () -> Unit
) {
    val isLong = position.direction == SignalDirection.LONG
    val pnl = position.unrealizedPnl
    val pnlColor = if (pnl >= 0) EmeraldBullish else CrimsonBearish

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = ObsidianSurface,
        border = BorderStroke(1.dp, ObsidianBorder)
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (isLong) EmeraldDim else CrimsonDim
                    ) {
                        Text(
                            text = position.direction.name,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isLong) EmeraldBullish else CrimsonBearish,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "${position.asset.symbol} • ${"%.2f".format(position.lotSize)} lots",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary
                        )
                        Text(
                            text = position.setupTag,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "${if (pnl >= 0) "+" else ""}$${"%.2f".format(pnl)}",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = pnlColor
                    )
                    Text(
                        text = "${if (position.pnlPips >= 0) "+" else ""}${"%.1f".format(position.pnlPips)} pips",
                        style = MaterialTheme.typography.labelSmall,
                        color = pnlColor
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("ENT ${position.asset.formatPrice(position.entryPrice)}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                Text("NOW ${position.asset.formatPrice(position.currentPrice)}", style = MaterialTheme.typography.labelSmall, color = GoldLight)
                Text(
                    text = if (position.isBreakevenLocked) "SL BE LOCKED" else "SL ${position.asset.formatPrice(position.stopLoss)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (position.isBreakevenLocked) CyanLiquidity else CrimsonBearish
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onMoveToBreakeven,
                    enabled = !position.isBreakevenLocked,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, CyanLiquidity.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Icon(Icons.Rounded.Security, contentDescription = null, tint = CyanLiquidity, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (position.isBreakevenLocked) "BE Protected" else "Move SL to BE",
                        style = MaterialTheme.typography.labelSmall,
                        color = CyanLiquidity
                    )
                }
                OutlinedButton(
                    onClick = onClose,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, CrimsonBearish.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Text(
                        text = "Close Position",
                        style = MaterialTheme.typography.labelSmall,
                        color = CrimsonBearish,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun ClosedTradeRow(trade: ClosedTradeRecord) {
    val isWin = trade.realizedPnl >= 0
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = ObsidianSurfaceElevated,
        border = BorderStroke(1.dp, ObsidianBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "${trade.asset.symbol} ${trade.direction.name} (${"%.2f".format(trade.lotSize)} lots)",
                    style = MaterialTheme.typography.labelLarge,
                    color = TextPrimary
                )
                Text(
                    text = "${trade.exitReason} • ${trade.asset.formatPrice(trade.entryPrice)} → ${trade.asset.formatPrice(trade.exitPrice)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
            }
            Text(
                text = "${if (isWin) "+" else ""}$${"%.2f".format(trade.realizedPnl)}",
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = if (isWin) EmeraldBullish else CrimsonBearish
            )
        }
    }
}
