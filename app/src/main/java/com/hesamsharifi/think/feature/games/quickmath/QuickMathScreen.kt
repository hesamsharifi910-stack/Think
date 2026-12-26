package com.hesamsharifi.think.feature.games.quickmath

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hesamsharifi.think.core.common.AppContainer
import com.hesamsharifi.think.core.common.PersianUtils
import com.hesamsharifi.think.core.ui.AnimatedScoreText
import com.hesamsharifi.think.core.ui.CountdownOverlay
import com.hesamsharifi.think.core.ui.DifficultyPickerView
import com.hesamsharifi.think.core.ui.ExitConfirmDialog
import com.hesamsharifi.think.core.ui.ExpressivePopContent
import com.hesamsharifi.think.core.ui.FirstTimeTutorialDialog
import com.hesamsharifi.think.core.ui.GameResultDialog
import com.hesamsharifi.think.core.ui.GameTopBar
import com.hesamsharifi.think.core.ui.LifecycleBackgroundResetEffect
import com.hesamsharifi.think.core.ui.ResultMetric
import com.hesamsharifi.think.core.ui.ResultTone
import com.hesamsharifi.think.core.ui.TimerProgressBar
import com.hesamsharifi.think.core.ui.thinkBouncePress
import com.hesamsharifi.think.core.ui.thinkErrorShake
import com.hesamsharifi.think.data.datastore.RecordKey
import com.hesamsharifi.think.data.tutorials.GameTutorialRepository
import com.hesamsharifi.think.domain.model.AppSettings
import com.hesamsharifi.think.domain.model.Difficulty
import com.hesamsharifi.think.domain.model.GameId
import com.hesamsharifi.think.domain.model.GameRecord
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class QmPhase { TUTORIAL, DIFFICULTY, COUNTDOWN, PLAYING, RESULT }

@Composable
fun QuickMathScreen(
    container: AppContainer,
    settings: AppSettings,
    records: Map<RecordKey, GameRecord>,
    onExit: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val tutorial = remember { GameTutorialRepository.tutorialFor(GameId.QUICK_MATH) }
    var selectedDifficulty by remember { mutableStateOf(settings.difficultyFor(GameId.QUICK_MATH)) }
    var phase by remember {
        mutableStateOf(if (settings.hasSeenTutorial(GameId.QUICK_MATH)) QmPhase.DIFFICULTY else QmPhase.TUTORIAL)
    }
    var sessionToken by remember { mutableIntStateOf(0) }
    var countdown by remember { mutableIntStateOf(3) }
    var remainingMs by remember { mutableLongStateOf(QuickMathEngine.DURATION_MS) }
    var question by remember { mutableStateOf(QuickMathEngine.generateQuestion(selectedDifficulty)) }
    var score by remember { mutableIntStateOf(0) }
    var correctCount by remember { mutableIntStateOf(0) }
    var wrongCount by remember { mutableIntStateOf(0) }
    var lastBadge by remember { mutableStateOf("") }
    var wrongShakeToken by remember { mutableIntStateOf(0) }
    var showExitConfirm by remember { mutableStateOf(false) }

    val isRunActive = phase == QmPhase.COUNTDOWN || phase == QmPhase.PLAYING

    fun resetToDifficulty() {
        sessionToken++
        phase = QmPhase.DIFFICULTY
    }

    fun startFresh() {
        sessionToken++
        question = QuickMathEngine.generateQuestion(selectedDifficulty)
        score = 0
        correctCount = 0
        wrongCount = 0
        lastBadge = ""
        remainingMs = QuickMathEngine.DURATION_MS
        countdown = 3
        phase = QmPhase.COUNTDOWN
        scope.launch { container.preferencesRepository.setLastDifficulty(GameId.QUICK_MATH, selectedDifficulty) }
    }

    LifecycleBackgroundResetEffect(active = isRunActive) { resetToDifficulty() }
    BackHandler { if (isRunActive) showExitConfirm = true else onExit() }

    LaunchedEffect(phase, sessionToken) {
        val token = sessionToken
        when (phase) {
            QmPhase.COUNTDOWN -> {
                for (c in 3 downTo 1) {
                    if (token != sessionToken) return@LaunchedEffect
                    countdown = c
                    container.soundPlayer.playCountdownTick()
                    delay(700L)
                }
                if (token == sessionToken) phase = QmPhase.PLAYING
            }
            QmPhase.PLAYING -> {
                val start = container.clock.elapsedRealtimeMs()
                while (token == sessionToken && phase == QmPhase.PLAYING) {
                    val left = (QuickMathEngine.DURATION_MS - (container.clock.elapsedRealtimeMs() - start)).coerceAtLeast(0L)
                    remainingMs = left
                    if (left <= 0L) {
                        container.soundPlayer.playFinish()
                        scope.launch {
                            container.preferencesRepository.recordBestScore(GameId.QUICK_MATH, selectedDifficulty, score)
                        }
                        phase = QmPhase.RESULT
                        return@LaunchedEffect
                    }
                    delay(40L)
                }
            }
            else -> Unit
        }
    }

    val diffRecords = remember(records) {
        Difficulty.entries.mapNotNull { d -> records[RecordKey(GameId.QUICK_MATH, d)]?.let { d to it } }.toMap()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        GameTopBar(
            title = "ریاضی سریع",
            subtitle = if (phase == QmPhase.DIFFICULTY || phase == QmPhase.TUTORIAL) null else selectedDifficulty.labelFa,
            onBack = { if (isRunActive) showExitConfirm = true else onExit() }
        )

        when (phase) {
            QmPhase.TUTORIAL -> FirstTimeTutorialDialog(tutorial) {
                scope.launch { container.preferencesRepository.markTutorialSeen(GameId.QUICK_MATH) }
                phase = QmPhase.DIFFICULTY
            }
            QmPhase.DIFFICULTY -> DifficultyPickerView(
                gameId = GameId.QUICK_MATH,
                selectedDifficulty = selectedDifficulty,
                descriptions = mapOf(
                    Difficulty.EASY to "اعداد ۱ تا ۱۰ · جمع، تفریق، ضرب",
                    Difficulty.MEDIUM to "اعداد ۱ تا ۵۰ · جمع، تفریق، ضرب",
                    Difficulty.HARD to "اعداد ۱ تا ۱۰۰ · جمع، تفریق، ضرب"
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
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        TimerProgressBar(remainingMs = remainingMs, totalMs = QuickMathEngine.DURATION_MS)
                        Spacer(Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AnimatedScoreText(
                                text = "امتیاز: ${PersianUtils.toPersianDigits(score)}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(lastBadge, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        }
                        Spacer(Modifier.weight(1f))
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .thinkErrorShake(if (wrongShakeToken > 0) wrongShakeToken else null),
                            shape = RoundedCornerShape(24.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            ExpressivePopContent(key = "${correctCount + wrongCount}_${question.left}_${question.right}_${question.op}") {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 42.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    // Render math equation in LTR so operand order (a - b) is mathematically accurate
                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                        Text(
                                            text = PersianUtils.toPersianDigits("${question.left} ${question.op.symbol} ${question.right}"),
                                            fontSize = 40.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.weight(1f))
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            question.options.chunked(2).forEach { pair ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    pair.forEachIndexed { colIdx, opt ->
                                        FilledTonalButton(
                                            onClick = {
                                                if (phase != QmPhase.PLAYING) return@FilledTonalButton
                                                val delta = QuickMathEngine.scoreDelta(question, opt)
                                                score += delta
                                                if (delta > 0) {
                                                    correctCount++
                                                    lastBadge = "درست +۱"
                                                    container.soundPlayer.playCorrect()
                                                    container.haptics.vibrateLight()
                                                } else {
                                                    wrongCount++
                                                    wrongShakeToken++
                                                    lastBadge = "نادرست −۱"
                                                    container.soundPlayer.playWrong()
                                                    container.haptics.vibrateError()
                                                }
                                                question = QuickMathEngine.generateQuestion(selectedDifficulty)
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(64.dp)
                                                .thinkBouncePress(pressedScale = 0.92f)
                                                .testTag("qm_opt_${opt}_$colIdx"),
                                            shape = RoundedCornerShape(16.dp)
                                        ) {
                                            Text(
                                                text = PersianUtils.toPersianDigits(opt),
                                                fontSize = 22.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(16.dp))
                    }
                    if (phase == QmPhase.COUNTDOWN) CountdownOverlay(count = countdown)
                }
            }
        }
    }

    if (phase == QmPhase.RESULT) {
        GameResultDialog(
            title = "پایان زمان",
            feedbackMessage = "سرعت و دقت محاسبات ذهنی شما ثبت شد.",
            metrics = listOf(
                ResultMetric("سطح", selectedDifficulty.labelFa),
                ResultMetric("امتیاز خالص", PersianUtils.toPersianDigits(score)),
                ResultMetric("پاسخ درست", PersianUtils.toPersianDigits(correctCount)),
                ResultMetric("پاسخ نادرست", PersianUtils.toPersianDigits(wrongCount))
            ),
            tone = if (score > 0) ResultTone.SUCCESS else ResultTone.NEUTRAL,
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
