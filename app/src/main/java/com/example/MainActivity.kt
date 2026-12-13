package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CandlestickChart
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.SmartToy
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CandlestickChart
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ai.configureAppCheck
import com.example.ui.AppPhase
import com.example.ui.TerminalTab
import com.example.ui.TerminalUiState
import com.example.ui.TerminalViewModel
import com.example.ui.aitrader.AiTraderScreen
import com.example.ui.card.BirthdayCardScreen
import com.example.ui.card.CandlestickWarpOverlay
import com.example.ui.indicator.IndicatorLabScreen
import com.example.ui.playbook.PlaybookScreen
import com.example.ui.terminal.TerminalScreen
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.GoldLight
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SunnyQuantTheme
import com.example.ui.theme.TextMuted
import com.example.ui.trady.TradyScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent BEFORE UI or ViewModels.
        configureAppCheck(this, intent)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )

        val openTerminalDirectly = intent?.data?.host.equals("terminal", ignoreCase = true)

        setContent {
            SunnyQuantApp(openTerminalDirectly = openTerminalDirectly)
        }
    }
}

@Composable
fun SunnyQuantApp(
    openTerminalDirectly: Boolean = false,
    viewModel: TerminalViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    androidx.compose.runtime.LaunchedEffect(openTerminalDirectly) {
        if (openTerminalDirectly && uiState.phase == AppPhase.BIRTHDAY_CARD) {
            viewModel.unlockTerminalWithWarp()
        }
    }

    BackHandler(enabled = uiState.phase == AppPhase.TERMINAL && uiState.activeTab != TerminalTab.TERMINAL) {
        viewModel.selectTab(TerminalTab.TERMINAL)
    }

    SunnyQuantTheme(appearance = uiState.appearanceConfig) {
        AnimatedContent(
            targetState = uiState.phase,
            transitionSpec = {
                fadeIn(animationSpec = tween(320)) togetherWith fadeOut(animationSpec = tween(260))
            },
            label = "app_phase_transition"
        ) { phase ->
            when (phase) {
                AppPhase.BIRTHDAY_CARD -> BirthdayCardScreen(
                    sunnyPhotoPath = uiState.sunnyPhotoPath,
                    cardConfig = uiState.birthdayCardConfig,
                    soundAndHapticsEnabled = uiState.soundAndHapticsEnabled,
                    onPhotoSelected = viewModel::saveSunnyPhoto,
                    onUpdateCardConfig = viewModel::updateBirthdayCardConfig,
                    onToggleSoundAndHaptics = viewModel::toggleSoundAndHaptics,
                    onCardFlipFeedback = viewModel::onCardFlipFeedback,
                    onCardTiltTickFeedback = viewModel::onCardTiltTickFeedback,
                    onCardSavedFeedback = viewModel::onCardConfirmationFeedback,
                    onUnlockTerminal = viewModel::unlockTerminalWithWarp
                )
                AppPhase.WARPING -> CandlestickWarpOverlay()
                AppPhase.TERMINAL -> AdaptiveTerminalScaffold(
                    uiState = uiState,
                    viewModel = viewModel
                )
            }
        }
    }
}

@Composable
private fun AdaptiveTerminalScaffold(
    uiState: TerminalUiState,
    viewModel: TerminalViewModel
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
    ) {
        val isExpanded = maxWidth >= 840.dp

        if (isExpanded) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
            ) {
                NavigationRail(
                    containerColor = ObsidianSurface,
                    contentColor = MaterialTheme.colorScheme.primary
                ) {
                    TerminalTab.entries.forEach { tab ->
                        val selected = uiState.activeTab == tab
                        NavigationRailItem(
                            selected = selected,
                            onClick = { viewModel.selectTab(tab) },
                            icon = {
                                Icon(
                                    imageVector = tabIcon(tab, selected),
                                    contentDescription = tab.label
                                )
                            },
                            label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                unselectedIconColor = TextMuted,
                                unselectedTextColor = TextMuted
                            ),
                            modifier = Modifier.testTag("nav_rail_${tab.name.lowercase()}")
                        )
                    }
                }
                VerticalDivider(color = ObsidianBorder)

                Box(modifier = Modifier.weight(1f)) {
                    ActiveTabContent(uiState = uiState, viewModel = viewModel)
                }

                if (uiState.activeTab != TerminalTab.TRADY) {
                    VerticalDivider(color = ObsidianBorder)
                    Box(
                        modifier = Modifier
                            .width(360.dp)
                            .fillMaxHeight()
                    ) {
                        TradyScreen(
                            uiState = uiState,
                            onSelectToolTab = viewModel::selectTradyToolTab,
                            onSendPrompt = viewModel::sendMessageToTrady,
                            onAnalyzeCurrentSetup = viewModel::askTradyToAnalyzeSetup,
                            onDismissError = viewModel::dismissTradyError,
                            onUpdateAccountBalance = viewModel::updateAccountBalance,
                            onUpdateRiskPercent = viewModel::updateRiskPercent,
                            onUpdateStopLossPips = viewModel::updateStopLossPips,
                            onSetPsychologyAnswer = viewModel::setPsychologyAnswer,
                            onResetPsychology = viewModel::resetPsychologyCheck
                        )
                    }
                }
            }
        } else {
            Scaffold(
                containerColor = ObsidianVoid,
                contentWindowInsets = WindowInsets.safeDrawing,
                bottomBar = {
                    Box {
                        HorizontalDivider(color = ObsidianBorder)
                        NavigationBar(
                            containerColor = ObsidianSurface,
                            tonalElevation = 0.dp
                        ) {
                            TerminalTab.entries.forEach { tab ->
                                val selected = uiState.activeTab == tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(tab) },
                                    icon = {
                                        Icon(
                                            imageVector = tabIcon(tab, selected),
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = tab.label,
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                        unselectedIconColor = TextMuted,
                                        unselectedTextColor = TextMuted
                                    ),
                                    modifier = Modifier.testTag("nav_bar_${tab.name.lowercase()}")
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    ActiveTabContent(uiState = uiState, viewModel = viewModel)
                }
            }
        }
    }
}

@Composable
private fun ActiveTabContent(
    uiState: TerminalUiState,
    viewModel: TerminalViewModel
) {
    when (uiState.activeTab) {
        TerminalTab.TERMINAL -> TerminalScreen(
            uiState = uiState,
            onSelectAsset = viewModel::selectAsset,
            onSelectTimeframe = viewModel::selectTimeframe,
            onSelectPrimaryChartMode = viewModel::selectPrimaryChartMode,
            onSelectSecondaryChartMode = viewModel::selectSecondaryChartMode,
            onToggleSplitScreen = viewModel::toggleSplitScreen,
            onToggleLiveFeed = viewModel::toggleLiveFeed,
            onToggleSoundAndHaptics = viewModel::toggleSoundAndHaptics,
            onUpdateAppearance = viewModel::updateAppearanceConfig,
            onResetAppearance = viewModel::resetAppearanceConfig,
            onToggleSunnyPulse = viewModel::toggleSunnyPulse,
            onSelectRiskAppetite = viewModel::setRiskAppetite,
            onSelectSessionFilter = viewModel::setSessionFilter,
            onUpdateIndicatorPeriods = viewModel::updateIndicatorPeriods,
            onToggleIndicatorLayer = viewModel::toggleIndicatorLayer,
            onCustomizeIndicatorWithAi = viewModel::customizeIndicatorWithAi,
            onDismissAiIndicatorError = viewModel::dismissAiIndicatorError,
            onOpenBirthdayCard = viewModel::openBirthdayCard,
            onOpenAiTrader = { viewModel.selectTab(TerminalTab.AI_TRADER) },
            onAskTradyAnalyze = viewModel::askTradyToAnalyzeSetup
        )
        TerminalTab.INDICATOR_LAB -> IndicatorLabScreen(
            uiState = uiState,
            onSelectAsset = viewModel::selectAsset,
            onSelectTimeframe = viewModel::selectTimeframe,
            onToggleSyncLive = viewModel::toggleLabSyncWithLive,
            onUpdateInputs = { recomputeBt, transform ->
                viewModel.updateLabInputs(recomputeBacktest = recomputeBt, transform = transform)
            },
            onApplyPreset = viewModel::applyLabScenarioPreset,
            onPredictWithAi = viewModel::runAiOutcomePrediction,
            onDismissAiError = viewModel::dismissLabAiError
        )
        TerminalTab.AI_TRADER -> AiTraderScreen(
            uiState = uiState,
            onSelectStrategyStyle = viewModel::setAiTraderStyle,
            onToggleAutoPilot = viewModel::toggleAiAutoPilot,
            onScanNow = { viewModel.scanWithAiTrader(autoExecute = false) },
            onExecuteDecision = viewModel::executeAiDecision,
            onMoveToBreakeven = viewModel::movePositionToBreakeven,
            onClosePosition = viewModel::closePositionManually,
            onResetPortfolio = viewModel::resetPaperPortfolio,
            onDismissError = viewModel::dismissAiTraderError
        )
        TerminalTab.TRADY -> TradyScreen(
            uiState = uiState,
            onSelectToolTab = viewModel::selectTradyToolTab,
            onSendPrompt = viewModel::sendMessageToTrady,
            onAnalyzeCurrentSetup = viewModel::askTradyToAnalyzeSetup,
            onDismissError = viewModel::dismissTradyError,
            onUpdateAccountBalance = viewModel::updateAccountBalance,
            onUpdateRiskPercent = viewModel::updateRiskPercent,
            onUpdateStopLossPips = viewModel::updateStopLossPips,
            onSetPsychologyAnswer = viewModel::setPsychologyAnswer,
            onResetPsychology = viewModel::resetPsychologyCheck
        )
        TerminalTab.PLAYBOOK -> PlaybookScreen(
            completedSteps = uiState.completedPlaybookSteps,
            lsmpReplayStep = uiState.lsmpReplayStep,
            isReplayAutoPlaying = uiState.isReplayAutoPlaying,
            onToggleStep = viewModel::togglePlaybookStep,
            onSelectReplayStep = viewModel::setLsmpReplayStep,
            onStartReplay = viewModel::startLsmpReplay
        )
    }
}

private fun tabIcon(tab: TerminalTab, selected: Boolean) = when (tab) {
    TerminalTab.TERMINAL -> if (selected) Icons.Rounded.CandlestickChart else Icons.Outlined.CandlestickChart
    TerminalTab.INDICATOR_LAB -> if (selected) Icons.Rounded.Insights else Icons.Outlined.Insights
    TerminalTab.AI_TRADER -> if (selected) Icons.Rounded.SmartToy else Icons.Outlined.SmartToy
    TerminalTab.TRADY -> if (selected) Icons.Rounded.AutoAwesome else Icons.Outlined.AutoAwesome
    TerminalTab.PLAYBOOK -> if (selected) Icons.Rounded.School else Icons.Outlined.School
}
