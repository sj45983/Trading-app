package com.example.ui.trady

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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ai.ChatTurn
import com.example.data.PositionSizingResult
import com.example.data.TradingAsset
import com.example.ui.PsychologyAnswers
import com.example.ui.TerminalUiState
import com.example.ui.TradyStreamState
import com.example.ui.TradyToolTab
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

@Composable
fun TradyScreen(
    uiState: TerminalUiState,
    onSelectToolTab: (TradyToolTab) -> Unit,
    onSendPrompt: (String) -> Unit,
    onAnalyzeCurrentSetup: () -> Unit,
    onDismissError: () -> Unit,
    onUpdateAccountBalance: (String) -> Unit,
    onUpdateRiskPercent: (Float) -> Unit,
    onUpdateStopLossPips: (String) -> Unit,
    onSetPsychologyAnswer: (Int, Boolean) -> Unit,
    onResetPsychology: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianVoid)
            .imePadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header with Live Active Context Telemetry
        TradyHeaderBar(uiState = uiState)

        // Sub-Tool Switcher (AI Copilot | Lot Calc | Mind Check)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TradyToolTab.entries.forEach { tab ->
                val selected = tab == uiState.tradyToolTab
                val icon = when (tab) {
                    TradyToolTab.COPILOT -> Icons.Rounded.AutoAwesome
                    TradyToolTab.CALCULATOR -> Icons.Rounded.Calculate
                    TradyToolTab.PSYCHOLOGY -> Icons.Rounded.Psychology
                }
                Surface(
                    onClick = { onSelectToolTab(tab) },
                    shape = RoundedCornerShape(12.dp),
                    color = if (selected) GoldContainer else ObsidianSurface,
                    border = BorderStroke(1.dp, if (selected) GoldPrimary else ObsidianBorder),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("trady_tab_${tab.name.lowercase()}")
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (selected) GoldPrimary else TextSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) GoldLight else TextSecondary
                        )
                    }
                }
            }
        }

        // Active Tool Content
        Box(modifier = Modifier.weight(1f)) {
            when (uiState.tradyToolTab) {
                TradyToolTab.COPILOT -> TradyCopilotChatPane(
                    uiState = uiState,
                    onSendPrompt = onSendPrompt,
                    onAnalyzeCurrentSetup = onAnalyzeCurrentSetup,
                    onDismissError = onDismissError
                )
                TradyToolTab.CALCULATOR -> PositionSizeCalculatorPane(
                    asset = uiState.selectedAsset,
                    accountBalance = uiState.accountBalanceInput,
                    riskPercent = uiState.riskPercentInput,
                    stopLossPips = uiState.stopLossPipsInput,
                    result = uiState.positionSizing,
                    onUpdateAccountBalance = onUpdateAccountBalance,
                    onUpdateRiskPercent = onUpdateRiskPercent,
                    onUpdateStopLossPips = onUpdateStopLossPips
                )
                TradyToolTab.PSYCHOLOGY -> PreTradePsychologyPane(
                    answers = uiState.psychologyAnswers,
                    onSetAnswer = onSetPsychologyAnswer,
                    onReset = onResetPsychology
                )
            }
        }
    }
}

@Composable
private fun TradyHeaderBar(uiState: TerminalUiState) {
    val spot = uiState.candles.lastOrNull()?.close ?: uiState.selectedAsset.basePrice
    val biasLabel = uiState.technicals?.bias?.label ?: "SCANNING"

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = ObsidianSurface,
        border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.42f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = GoldContainer,
                    border = BorderStroke(1.dp, GoldPrimary),
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = GoldPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Column {
                    Text(
                        text = "TRADY AI COPILOT",
                        style = MaterialTheme.typography.titleMedium,
                        color = GoldLight,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Live Context: ${uiState.selectedAsset.symbol} • ${uiState.selectedTimeframe.label} • ${uiState.selectedAsset.formatPrice(spot)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = CyanLiquidity
                    )
                }
            }
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = ObsidianSurfaceElevated,
                border = BorderStroke(1.dp, ObsidianBorder)
            ) {
                Text(
                    text = biasLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = GoldPrimary,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                )
            }
        }
    }
}

@Composable
private fun TradyCopilotChatPane(
    uiState: TerminalUiState,
    onSendPrompt: (String) -> Unit,
    onAnalyzeCurrentSetup: () -> Unit,
    onDismissError: () -> Unit
) {
    var inputText by rememberSaveable { mutableStateOf("") }
    val listState = rememberLazyListState()
    val streamState = uiState.tradyStreamState
    val isBusy = streamState is TradyStreamState.Loading || streamState is TradyStreamState.Streaming

    LaunchedEffect(uiState.tradyMessages.size, streamState) {
        val totalItems = uiState.tradyMessages.size + if (streamState !is TradyStreamState.Idle) 1 else 0
        if (totalItems > 0) {
            listState.animateScrollToItem(totalItems - 1)
        }
    }

    val quickPrompts = listOf(
        "Analyze Current Setup" to { onAnalyzeCurrentSetup() },
        "L-SMP 15m Confluence Check" to {
            onSendPrompt("Does the current ${uiState.selectedAsset.symbol} structure satisfy the 15m L-SMP strategy (Asian sweep + MSS + FVG + Sunny Pulse)?")
        },
        "Key Liquidity Targets" to {
            onSendPrompt("Identify the nearest buy-side and sell-side liquidity pools on ${uiState.selectedAsset.symbol} right now.")
        },
        "Tighten Risk Plan" to {
            onSendPrompt("Give me a strict invalidation stop-loss and breakeven management plan for ${uiState.selectedAsset.symbol}.")
        }
    )

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Quick Interactive Prompt Chips
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(quickPrompts) { (label, action) ->
                Surface(
                    onClick = { if (!isBusy) action() },
                    shape = RoundedCornerShape(50),
                    color = ObsidianSurfaceElevated,
                    border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.4f)),
                    modifier = Modifier.testTag("trady_quick_${label.lowercase().replace(" ", "_")}")
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        color = GoldLight,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }
        }

        // Chat Stream
        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(vertical = 4.dp)
        ) {
            items(uiState.tradyMessages) { turn ->
                TradyMessageBubble(turn = turn)
            }

            when (streamState) {
                is TradyStreamState.Loading -> {
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = ObsidianSurface,
                            border = BorderStroke(1.dp, ObsidianBorder)
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CircularProgressIndicator(
                                    color = GoldPrimary,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Trady is scanning ${uiState.selectedAsset.symbol} market structure…",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                        }
                    }
                }
                is TradyStreamState.Streaming -> {
                    item {
                        TradyMessageBubble(
                            turn = ChatTurn(isUser = false, text = streamState.partialText),
                            isStreaming = true
                        )
                    }
                }
                is TradyStreamState.Error -> {
                    item {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = CrimsonDim,
                            border = BorderStroke(1.dp, CrimsonBearish)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ErrorOutline,
                                        contentDescription = null,
                                        tint = CrimsonBearish
                                    )
                                    Text(
                                        text = streamState.message,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextPrimary
                                    )
                                }
                                IconButton(onClick = onDismissError) {
                                    Icon(
                                        imageVector = Icons.Rounded.Refresh,
                                        contentDescription = "Dismiss error",
                                        tint = GoldLight
                                    )
                                }
                            }
                        }
                    }
                }
                TradyStreamState.Idle -> Unit
            }
        }

        // Message Composer Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = inputText,
                onValueChange = { inputText = it },
                placeholder = {
                    Text(
                        text = stringResource(R.string.trady_placeholder),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextMuted
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = GoldPrimary,
                    unfocusedBorderColor = ObsidianBorder,
                    focusedContainerColor = ObsidianSurface,
                    unfocusedContainerColor = ObsidianSurface,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                    cursorColor = GoldPrimary
                ),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(
                    onSend = {
                        if (!isBusy && inputText.isNotBlank()) {
                            onSendPrompt(inputText)
                            inputText = ""
                        }
                    }
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("trady_prompt_input")
            )

            Surface(
                onClick = {
                    if (!isBusy && inputText.isNotBlank()) {
                        onSendPrompt(inputText)
                        inputText = ""
                    }
                },
                shape = RoundedCornerShape(14.dp),
                color = if (!isBusy && inputText.isNotBlank()) GoldPrimary else ObsidianSurfaceElevated,
                modifier = Modifier
                    .size(54.dp)
                    .testTag("trady_send_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = stringResource(R.string.cd_send_message),
                        tint = if (!isBusy && inputText.isNotBlank()) ObsidianVoid else TextMuted
                    )
                }
            }
        }
    }
}

@Composable
private fun TradyMessageBubble(
    turn: ChatTurn,
    isStreaming: Boolean = false
) {
    val alignment = if (turn.isUser) Alignment.CenterEnd else Alignment.CenterStart
    val bgColor = if (turn.isUser) GoldContainer else ObsidianSurface
    val borderColor = if (turn.isUser) GoldPrimary.copy(alpha = 0.6f) else ObsidianBorder

    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = alignment
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 16.dp,
                topEnd = 16.dp,
                bottomStart = if (turn.isUser) 16.dp else 4.dp,
                bottomEnd = if (turn.isUser) 4.dp else 16.dp
            ),
            color = bgColor,
            border = BorderStroke(1.dp, borderColor),
            modifier = Modifier.fillMaxWidth(0.92f)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (turn.isUser) "SUNNY" else "TRADY AI",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (turn.isUser) GoldLight else EmeraldBullish,
                        fontWeight = FontWeight.Bold
                    )
                    if (isStreaming) {
                        Text(
                            text = "• LIVE STREAM",
                            style = MaterialTheme.typography.labelSmall,
                            color = CyanLiquidity
                        )
                    }
                }
                Text(
                    text = turn.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextPrimary
                )
            }
        }
    }
}

@Composable
private fun PositionSizeCalculatorPane(
    asset: TradingAsset,
    accountBalance: String,
    riskPercent: Float,
    stopLossPips: String,
    result: PositionSizingResult,
    onUpdateAccountBalance: (String) -> Unit,
    onUpdateRiskPercent: (Float) -> Unit,
    onUpdateStopLossPips: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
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
                Text(
                    text = "FOREX & MULTI-ASSET LOT CALCULATOR",
                    style = MaterialTheme.typography.labelMedium,
                    color = GoldPrimary
                )
                Text(
                    text = "Calibrated for ${asset.symbol} (Pip Value: $${"%.2f".format(asset.pipValuePerStandardLot)} / Standard Lot)",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )

                OutlinedTextField(
                    value = accountBalance,
                    onValueChange = onUpdateAccountBalance,
                    label = { Text("Account Balance ($)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = GoldPrimary,
                        unfocusedBorderColor = ObsidianBorder,
                        focusedLabelColor = GoldLight,
                        unfocusedLabelColor = TextSecondary,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("calc_balance_input")
                )

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Risk Per Trade", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        Text(
                            text = "${"%.2f".format(riskPercent)}%  ($${"%.2f".format(result.dollarRisk)})",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = if (riskPercent <= 1.5f) EmeraldBullish else AmberNeutral
                        )
                    }
                    Slider(
                        value = riskPercent,
                        onValueChange = onUpdateRiskPercent,
                        valueRange = 0.25f..5.0f,
                        colors = SliderDefaults.colors(
                            thumbColor = GoldPrimary,
                            activeTrackColor = GoldPrimary,
                            inactiveTrackColor = ObsidianSurfaceElevated
                        ),
                        modifier = Modifier.testTag("calc_risk_slider")
                    )
                }

                OutlinedTextField(
                    value = stopLossPips,
                    onValueChange = onUpdateStopLossPips,
                    label = { Text("Stop-Loss Distance (Pips / Points)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = GoldPrimary,
                        unfocusedBorderColor = ObsidianBorder,
                        focusedLabelColor = GoldLight,
                        unfocusedLabelColor = TextSecondary,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("calc_sl_pips_input")
                )
            }
        }

        // Computed Output Matrix
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = ObsidianSurface,
            border = BorderStroke(1.dp, EmeraldBullish.copy(alpha = 0.45f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "RECOMMENDED POSITION SIZE",
                    style = MaterialTheme.typography.labelMedium,
                    color = EmeraldBullish
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    LotStatCard("STANDARD LOTS", "%.2f".format(result.standardLots), GoldLight, Modifier.weight(1f))
                    LotStatCard("MINI LOTS", "%.2f".format(result.miniLots), CyanLiquidity, Modifier.weight(1f))
                    LotStatCard("MICRO LOTS", "%.1f".format(result.microLots), EmeraldBullish, Modifier.weight(1f))
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ObsidianSurfaceElevated,
                    border = BorderStroke(1.dp, ObsidianBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("MAX RISK ($)", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            Text(
                                text = "$${"%.2f".format(result.dollarRisk)}",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                color = CrimsonBearish
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("TOTAL UNITS", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            Text(
                                text = "%,d".format(result.units),
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("1:2.5 RR TARGET", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            Text(
                                text = "+$${"%.2f".format(result.targetProfit25R)}",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                color = EmeraldBullish
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LotStatCard(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = ObsidianSurfaceElevated,
        border = BorderStroke(1.dp, ObsidianBorder)
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = TextMuted, textAlign = TextAlign.Center)
            Text(
                text = value,
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = accent
            )
        }
    }
}

@Composable
private fun PreTradePsychologyPane(
    answers: PsychologyAnswers,
    onSetAnswer: (Int, Boolean) -> Unit,
    onReset: () -> Unit
) {
    val questions = listOf(
        "1. Playbook Alignment" to "Does this setup match my exact HTF bias + L-SMP / Sunny Pulse confirmation (not a random impulse)?",
        "2. Emotional State (Anti-FOMO)" to "Am I calm, detached from my last trade's PnL, and free from FOMO or revenge-trading urges?",
        "3. Defined Risk Discipline" to "Is my hard Stop-Loss placed at structural invalidation with total risk <= 1% and at least 1:2.5 RR?"
    )
    val currentValues = listOf(
        answers.followsPlaybookPlan,
        answers.calmNoRevengeOrFomo,
        answers.riskStrictlyUnderOnePercent
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "PRE-TRADE DISCIPLINE & ANTI-FOMO GATE",
            style = MaterialTheme.typography.labelMedium,
            color = GoldPrimary
        )

        questions.forEachIndexed { idx, (title, detail) ->
            val ans = currentValues[idx]
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = ObsidianSurface,
                border = BorderStroke(
                    1.dp,
                    when (ans) {
                        true -> EmeraldBullish.copy(0.55f)
                        false -> CrimsonBearish.copy(0.55f)
                        null -> ObsidianBorder
                    }
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(title, style = MaterialTheme.typography.titleSmall, color = GoldLight)
                    Text(detail, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { onSetAnswer(idx, true) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (ans == true) EmeraldBullish else ObsidianSurfaceElevated,
                                contentColor = if (ans == true) ObsidianVoid else TextPrimary
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("psych_q${idx}_yes")
                        ) {
                            Text("YES — CONFIRMED", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = { onSetAnswer(idx, false) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (ans == false) CrimsonBearish else ObsidianSurfaceElevated,
                                contentColor = if (ans == false) ObsidianVoid else TextPrimary
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("psych_q${idx}_no")
                        ) {
                            Text("NO / UNSURE", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Dynamic Verdict Banner
        if (answers.answeredCount > 0) {
            val isCleared = answers.allPassed
            val hasFail = currentValues.any { it == false }
            val accent = when {
                isCleared -> EmeraldBullish
                hasFail -> CrimsonBearish
                else -> AmberNeutral
            }
            val bg = when {
                isCleared -> EmeraldDim
                hasFail -> CrimsonDim
                else -> GoldContainer
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = bg,
                border = BorderStroke(1.2.dp, accent)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = if (isCleared) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(28.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = when {
                                isCleared -> "GREEN LIGHT — DISCIPLINED EXECUTION"
                                hasFail -> "STAND DOWN — PROTECT CAPITAL"
                                else -> "COMPLETE ALL 3 CHECKS (${answers.answeredCount}/3)"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            color = accent,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = when {
                                isCleared -> "Mindset is sharp, risk is capped, and setup aligns with Sunny's edge."
                                hasFail -> "No trade is a winning position. Step away from the screen until a clean A+ L-SMP setup forms."
                                else -> "Answer all three checks honestly before clicking Buy or Sell."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = TextPrimary
                        )
                    }
                }
            }

            OutlinedButton(
                onClick = onReset,
                border = BorderStroke(1.dp, ObsidianBorder),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("psych_reset_button")
            ) {
                Text("Reset Pre-Trade Check", color = TextSecondary)
            }
        }
    }
}
