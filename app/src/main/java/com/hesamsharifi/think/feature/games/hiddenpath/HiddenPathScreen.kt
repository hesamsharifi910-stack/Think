package com.hesamsharifi.think.feature.games.hiddenpath

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.hesamsharifi.think.core.common.AppContainer
import com.hesamsharifi.think.core.common.PersianUtils
import com.hesamsharifi.think.core.ui.AnimatedScoreText
import com.hesamsharifi.think.core.ui.CountdownOverlay
import com.hesamsharifi.think.core.ui.DifficultyPickerView
import com.hesamsharifi.think.core.ui.ExitConfirmDialog
import com.hesamsharifi.think.core.ui.FirstTimeTutorialDialog
import com.hesamsharifi.think.core.ui.GameResultDialog
import com.hesamsharifi.think.core.ui.GameTopBar
import com.hesamsharifi.think.core.ui.LifecycleBackgroundResetEffect
import com.hesamsharifi.think.core.ui.ResultMetric
import com.hesamsharifi.think.core.ui.ResultTone
import com.hesamsharifi.think.core.ui.ThinkMotion
import com.hesamsharifi.think.core.ui.thinkBouncePress
import com.hesamsharifi.think.data.datastore.RecordKey
import com.hesamsharifi.think.data.tutorials.GameTutorialRepository
import com.hesamsharifi.think.domain.model.AppSettings
import com.hesamsharifi.think.domain.model.Difficulty
import com.hesamsharifi.think.domain.model.GameId
import com.hesamsharifi.think.domain.model.GameRecord
import com.hesamsharifi.think.ui.theme.BoardBlue
import com.hesamsharifi.think.ui.theme.ThinkThemeExtras
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class HpPhase { TUTORIAL, DIFFICULTY, COUNTDOWN, SHOW_PATH, INPUT, RESULT }

@Composable
fun HiddenPathScreen(
    container: AppContainer,
    settings: AppSettings,
    records: Map<RecordKey, GameRecord>,
    onExit: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val tutorial = remember { GameTutorialRepository.tutorialFor(GameId.HIDDEN_PATH) }
    var selectedDifficulty by remember { mutableStateOf(settings.difficultyFor(GameId.HIDDEN_PATH)) }
    var phase by remember {
        mutableStateOf(if (settings.hasSeenTutorial(GameId.HIDDEN_PATH)) HpPhase.DIFFICULTY else HpPhase.TUTORIAL)
    }
    var sessionToken by remember { mutableIntStateOf(0) }
    var countdown by remember { mutableIntStateOf(3) }
    var state by remember {
        val g = HiddenPathEngine.gridSizeFor(selectedDifficulty)
        val len = HiddenPathEngine.initialLengthFor(selectedDifficulty)
        mutableStateOf(HiddenPathState(gridSize = g, path = HiddenPathEngine.generatePath(g, len)))
    }
    var showingCell by remember { mutableIntStateOf(-1) }
    var flashCell by remember { mutableIntStateOf(-1) }
    var flashVersion by remember { mutableIntStateOf(0) }
    var completedAllGrid by remember { mutableStateOf(false) }
    var showExitConfirm by remember { mutableStateOf(false) }

    val isRunActive = phase in setOf(HpPhase.COUNTDOWN, HpPhase.SHOW_PATH, HpPhase.INPUT)

    fun resetToDifficulty() {
        sessionToken++
        showingCell = -1
        flashCell = -1
        phase = HpPhase.DIFFICULTY
    }

    fun startFresh() {
        sessionToken++
        val g = HiddenPathEngine.gridSizeFor(selectedDifficulty)
        val len = HiddenPathEngine.initialLengthFor(selectedDifficulty)
        state = HiddenPathState(gridSize = g, path = HiddenPathEngine.generatePath(g, len))
        showingCell = -1
        flashCell = -1
        completedAllGrid = false
        countdown = 3
        phase = HpPhase.COUNTDOWN
        scope.launch { container.preferencesRepository.setLastDifficulty(GameId.HIDDEN_PATH, selectedDifficulty) }
    }

    LifecycleBackgroundResetEffect(active = isRunActive) { resetToDifficulty() }
    BackHandler { if (isRunActive) showExitConfirm = true else onExit() }

    LaunchedEffect(phase, sessionToken, state.path) {
        val token = sessionToken
        when (phase) {
            HpPhase.COUNTDOWN -> {
                for (c in 3 downTo 1) {
                    if (token != sessionToken) return@LaunchedEffect
                    countdown = c
                    container.soundPlayer.playCountdownTick()
                    delay(700L)
                }
                if (token == sessionToken) phase = HpPhase.SHOW_PATH
            }
            HpPhase.SHOW_PATH -> {
                delay(350L)
                for (cell in state.path) {
                    if (token != sessionToken) return@LaunchedEffect
                    showingCell = cell
                    container.soundPlayer.playTap()
                    delay(HiddenPathEngine.STEP_HIGHLIGHT_MS)
                    showingCell = -1
                    delay(120L)
                }
                if (token == sessionToken) phase = HpPhase.INPUT
            }
            else -> Unit
        }
    }

    // Briefly flash a tapped correct tile, then revert it to normal so players cannot see prior taps
    LaunchedEffect(flashVersion, sessionToken) {
        if (flashCell >= 0) {
            delay(220L)
            flashCell = -1
        }
    }

    val diffRecords = remember(records) {
        Difficulty.entries.mapNotNull { d -> records[RecordKey(GameId.HIDDEN_PATH, d)]?.let { d to it } }.toMap()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        GameTopBar(
            title = "مسیر پنهان",
            subtitle = if (phase == HpPhase.DIFFICULTY || phase == HpPhase.TUTORIAL) null else selectedDifficulty.labelFa,
            onBack = { if (isRunActive) showExitConfirm = true else onExit() }
        )

        when (phase) {
            HpPhase.TUTORIAL -> FirstTimeTutorialDialog(tutorial) {
                scope.launch { container.preferencesRepository.markTutorialSeen(GameId.HIDDEN_PATH) }
                phase = HpPhase.DIFFICULTY
            }
            HpPhase.DIFFICULTY -> DifficultyPickerView(
                gameId = GameId.HIDDEN_PATH,
                selectedDifficulty = selectedDifficulty,
                descriptions = mapOf(
                    Difficulty.EASY to "جدول ۴×۴ · شروع با مسیر ۴ خانه‌ای",
                    Difficulty.MEDIUM to "جدول ۵×۵ · شروع با مسیر ۵ خانه‌ای",
                    Difficulty.HARD to "جدول ۶×۶ · شروع با مسیر ۶ خانه‌ای"
                ),
                recordsByDifficulty = diffRecords,
                onSelect = { selectedDifficulty = it },
                onContinue = ::startFresh
            )
            else -> {
                Box(Modifier.fillMaxSize()) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                            AnimatedScoreText(
                                text = when (phase) {
                                    HpPhase.SHOW_PATH -> "مسیر ${PersianUtils.toPersianDigits(state.path.size)} خانه‌ای را دنبال کنید..."
                                    HpPhase.INPUT -> "تکرار مسیر (${PersianUtils.toPersianDigits(state.inputIndex)} از ${PersianUtils.toPersianDigits(state.path.size)})"
                                    else -> ""
                                },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }
                        Spacer(Modifier.height(18.dp))
                        val n = state.gridSize
                        val gap = if (n >= 6) 5.dp else 8.dp
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(gap)
                        ) {
                            for (r in 0 until n) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(gap)
                                ) {
                                    for (c in 0 until n) {
                                        val idx = r * n + c
                                        val isLit = phase == HpPhase.SHOW_PATH && showingCell == idx
                                        val isFlashing = phase == HpPhase.INPUT && flashCell == idx
                                        val bg by animateColorAsState(
                                            targetValue = when {
                                                isLit -> BoardBlue
                                                isFlashing -> ThinkThemeExtras.colors.successContainer
                                                else -> MaterialTheme.colorScheme.surface
                                            },
                                            label = "hp_cell"
                                        )
                                        val tileScale by animateFloatAsState(
                                            targetValue = when {
                                                isLit -> 1.12f
                                                isFlashing -> 1.06f
                                                else -> 1f
                                            },
                                            animationSpec = ThinkMotion.bouncySpring(dampingRatio = 0.5f),
                                            label = "hp_scale"
                                        )
                                        Card(
                                            modifier = Modifier
                                                .weight(1f)
                                                .aspectRatio(1f)
                                                .graphicsLayer {
                                                    scaleX = tileScale
                                                    scaleY = tileScale
                                                }
                                                .thinkBouncePress(pressedScale = 0.88f)
                                                .clickable(enabled = phase == HpPhase.INPUT) {
                                                    val token = sessionToken
                                                    when (val outcome = HiddenPathEngine.onTap(state, idx)) {
                                                        PathTapOutcome.Ignored -> Unit
                                                        is PathTapOutcome.StepCorrect -> {
                                                            state = outcome.updated
                                                            flashCell = idx
                                                            flashVersion++
                                                            container.soundPlayer.playCorrect()
                                                            container.haptics.vibrateLight()
                                                        }
                                                        is PathTapOutcome.RoundComplete -> {
                                                            state = outcome.updated
                                                            flashCell = idx
                                                            flashVersion++
                                                            container.soundPlayer.playFinish()
                                                            container.haptics.vibrateCorrect()
                                                            if (outcome.reachedMaxGrid) {
                                                                completedAllGrid = true
                                                                scope.launch {
                                                                    container.preferencesRepository.recordBestLength(
                                                                        GameId.HIDDEN_PATH,
                                                                        selectedDifficulty,
                                                                        outcome.updated.longestCompleted
                                                                    )
                                                                }
                                                                phase = HpPhase.RESULT
                                                            } else {
                                                                scope.launch {
                                                                    delay(500L)
                                                                    if (token == sessionToken) {
                                                                        val nextLen = outcome.updated.path.size + 1
                                                                        state = outcome.updated.copy(
                                                                            path = HiddenPathEngine.generatePath(n, nextLen),
                                                                            inputIndex = 0
                                                                        )
                                                                        phase = HpPhase.SHOW_PATH
                                                                    }
                                                                }
                                                            }
                                                        }
                                                        is PathTapOutcome.Wrong -> {
                                                            container.soundPlayer.playWrong()
                                                            container.haptics.vibrateError()
                                                            if (state.longestCompleted > 0) {
                                                                scope.launch {
                                                                    container.preferencesRepository.recordBestLength(
                                                                        GameId.HIDDEN_PATH,
                                                                        selectedDifficulty,
                                                                        state.longestCompleted
                                                                    )
                                                                }
                                                            }
                                                            phase = HpPhase.RESULT
                                                        }
                                                    }
                                                }
                                                .testTag("hp_cell_$idx"),
                                            shape = RoundedCornerShape(10.dp),
                                            colors = CardDefaults.cardColors(containerColor = bg),
                                            border = BorderStroke(
                                                width = if (isLit || isFlashing) 2.dp else 1.dp,
                                                color = if (isFlashing) ThinkThemeExtras.colors.success else MaterialTheme.colorScheme.outlineVariant
                                            )
                                        ) {
                                            Box(Modifier.fillMaxSize())
                                        }
                                    }
                                }
                            }
                        }
                    }
                    if (phase == HpPhase.COUNTDOWN) CountdownOverlay(count = countdown)
                }
            }
        }
    }

    if (phase == HpPhase.RESULT) {
        GameResultDialog(
            title = if (completedAllGrid) "فوق‌العاده! کل جدول کامل شد" else "پایان مسیر",
            feedbackMessage = if (completedAllGrid) "تمام خانه‌های جدول را با حافظه‌ای مثال‌زدنی پیمودید!"
            else "مسیرهای طولانی‌تر را در دور بعد امتحان کنید.",
            metrics = listOf(
                ResultMetric("سطح", selectedDifficulty.labelFa),
                ResultMetric("بلندترین مسیر موفق", "${PersianUtils.toPersianDigits(state.longestCompleted)} خانه")
            ),
            tone = if (completedAllGrid || state.longestCompleted >= state.gridSize) ResultTone.SUCCESS else ResultTone.NEUTRAL,
            onRetry = ::resetToDifficulty,
            onExit = onExit
        )
    }

    if (showExitConfirm) {
        ExitConfirmDialog(
            onConfirmExit = {
                showExitConfirm = false
                sessionToken++
                onExit()
            },
            onDismiss = { showExitConfirm = false }
        )
    }
}
