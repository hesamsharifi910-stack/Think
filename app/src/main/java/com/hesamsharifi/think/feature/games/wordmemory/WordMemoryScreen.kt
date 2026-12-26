package com.hesamsharifi.think.feature.games.wordmemory

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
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
import androidx.compose.ui.platform.LocalContext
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
import com.hesamsharifi.think.data.words.PersianWordBank
import com.hesamsharifi.think.domain.model.AppSettings
import com.hesamsharifi.think.domain.model.Difficulty
import com.hesamsharifi.think.domain.model.GameId
import com.hesamsharifi.think.domain.model.GameRecord
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class WmPhase { TUTORIAL, DIFFICULTY, COUNTDOWN, MEMORIZE, SELECT, RESULT }

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WordMemoryScreen(
    container: AppContainer,
    settings: AppSettings,
    records: Map<RecordKey, GameRecord>,
    onExit: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val wordBank = remember(context) { PersianWordBank.loadWords(context) }
    val tutorial = remember { GameTutorialRepository.tutorialFor(GameId.WORD_MEMORY) }
    var selectedDifficulty by remember { mutableStateOf(settings.difficultyFor(GameId.WORD_MEMORY)) }
    var phase by remember {
        mutableStateOf(if (settings.hasSeenTutorial(GameId.WORD_MEMORY)) WmPhase.DIFFICULTY else WmPhase.TUTORIAL)
    }
    var sessionToken by remember { mutableIntStateOf(0) }
    var countdown by remember { mutableIntStateOf(3) }
    var round by remember { mutableStateOf(WordMemoryEngine.generateRound(selectedDifficulty, wordBank)) }
    var selectedWords by remember { mutableStateOf<Set<String>>(emptySet()) }
    var finalScore by remember { mutableIntStateOf(0) }
    var showExitConfirm by remember { mutableStateOf(false) }

    val isRunActive = phase in setOf(WmPhase.COUNTDOWN, WmPhase.MEMORIZE, WmPhase.SELECT)

    fun resetToDifficulty() {
        sessionToken++
        selectedWords = emptySet()
        phase = WmPhase.DIFFICULTY
    }

    fun startFresh() {
        sessionToken++
        round = WordMemoryEngine.generateRound(selectedDifficulty, wordBank)
        selectedWords = emptySet()
        finalScore = 0
        countdown = 3
        phase = WmPhase.COUNTDOWN
        scope.launch { container.preferencesRepository.setLastDifficulty(GameId.WORD_MEMORY, selectedDifficulty) }
    }

    LifecycleBackgroundResetEffect(active = isRunActive) { resetToDifficulty() }
    BackHandler { if (isRunActive) showExitConfirm = true else onExit() }

    LaunchedEffect(phase, sessionToken) {
        val token = sessionToken
        when (phase) {
            WmPhase.COUNTDOWN -> {
                for (c in 3 downTo 1) {
                    if (token != sessionToken) return@LaunchedEffect
                    countdown = c
                    container.soundPlayer.playCountdownTick()
                    delay(700L)
                }
                if (token == sessionToken) phase = WmPhase.MEMORIZE
            }
            WmPhase.MEMORIZE -> {
                delay(WordMemoryEngine.viewDurationMs(selectedDifficulty))
                if (token == sessionToken) phase = WmPhase.SELECT
            }
            else -> Unit
        }
    }

    val diffRecords = remember(records) {
        Difficulty.entries.mapNotNull { d -> records[RecordKey(GameId.WORD_MEMORY, d)]?.let { d to it } }.toMap()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        GameTopBar(
            title = "حافظه واژگان",
            subtitle = if (phase == WmPhase.DIFFICULTY || phase == WmPhase.TUTORIAL) null else selectedDifficulty.labelFa,
            onBack = { if (isRunActive) showExitConfirm = true else onExit() }
        )

        when (phase) {
            WmPhase.TUTORIAL -> FirstTimeTutorialDialog(tutorial) {
                scope.launch { container.preferencesRepository.markTutorialSeen(GameId.WORD_MEMORY) }
                phase = WmPhase.DIFFICULTY
            }
            WmPhase.DIFFICULTY -> DifficultyPickerView(
                gameId = GameId.WORD_MEMORY,
                selectedDifficulty = selectedDifficulty,
                descriptions = mapOf(
                    Difficulty.EASY to "۶ واژه (۴ ثانیه) · انتخاب از ۱۲ گزینه",
                    Difficulty.MEDIUM to "۹ واژه (۵ ثانیه) · انتخاب از ۱۸ گزینه",
                    Difficulty.HARD to "۱۲ واژه (۶ ثانیه) · انتخاب از ۲۴ گزینه"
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
                                    WmPhase.MEMORIZE -> "این ${PersianUtils.toPersianDigits(round.targetCount)} واژه را به خاطر بسپارید..."
                                    WmPhase.SELECT -> "انتخاب‌شده: ${PersianUtils.toPersianDigits(selectedWords.size)} از ${PersianUtils.toPersianDigits(round.targetCount)}"
                                    else -> ""
                                },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }
                        Spacer(Modifier.height(14.dp))
                        val shown = if (phase == WmPhase.MEMORIZE) round.memorizedWords else round.options
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState()),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                shown.forEach { word ->
                                    val isSelected = phase == WmPhase.SELECT && word in selectedWords
                                    val chipScale by animateFloatAsState(
                                        targetValue = if (isSelected) 1.06f else 1f,
                                        animationSpec = ThinkMotion.bouncySpring(dampingRatio = 0.5f),
                                        label = "wm_chip_scale"
                                    )
                                    Surface(
                                        modifier = Modifier
                                            .graphicsLayer {
                                                scaleX = chipScale
                                                scaleY = chipScale
                                            }
                                            .thinkBouncePress(pressedScale = 0.91f)
                                            .clickable(enabled = phase == WmPhase.SELECT) {
                                                selectedWords = if (isSelected) selectedWords - word else selectedWords + word
                                                container.soundPlayer.playTap()
                                            }
                                            .testTag("wm_word_$word"),
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer
                                        else MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(
                                            width = if (isSelected) 2.dp else 1.dp,
                                            color = if (isSelected) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.outlineVariant
                                        )
                                    ) {
                                        Text(
                                            text = word,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                                        )
                                    }
                                }
                            }
                        }
                        if (phase == WmPhase.SELECT) {
                            Spacer(Modifier.height(12.dp))
                            Button(
                                onClick = {
                                    val score = round.scoreSelection(selectedWords)
                                    finalScore = score
                                    container.soundPlayer.playFinish()
                                    scope.launch {
                                        container.preferencesRepository.recordBestScore(
                                            GameId.WORD_MEMORY,
                                            selectedDifficulty,
                                            score
                                        )
                                    }
                                    phase = WmPhase.RESULT
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                                    .thinkBouncePress(pressedScale = 0.94f)
                                    .testTag("wm_submit_button"),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Text("تأیید انتخاب (${PersianUtils.toPersianDigits(selectedWords.size)})")
                            }
                        }
                    }
                    if (phase == WmPhase.COUNTDOWN) CountdownOverlay(count = countdown)
                }
            }
        }
    }

    if (phase == WmPhase.RESULT) {
        GameResultDialog(
            title = "نتیجه حافظه واژگان",
            feedbackMessage = "هرچه واژه‌های بیشتری را درست به یاد بیاورید رکوردتان بالاتر می‌رود.",
            metrics = listOf(
                ResultMetric("سطح", selectedDifficulty.labelFa),
                ResultMetric("یادآوری درست", "${PersianUtils.toPersianDigits(finalScore)} از ${PersianUtils.toPersianDigits(round.targetCount)}")
            ),
            tone = if (finalScore >= round.targetCount / 2) ResultTone.SUCCESS else ResultTone.NEUTRAL,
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
