package com.hesamsharifi.think.feature.games.finddifferent

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.hesamsharifi.think.core.common.AppContainer
import com.hesamsharifi.think.core.common.PersianUtils
import com.hesamsharifi.think.core.ui.AnimatedScoreText
import com.hesamsharifi.think.core.ui.CountdownOverlay
import com.hesamsharifi.think.core.ui.ExitConfirmDialog
import com.hesamsharifi.think.core.ui.ExpressivePopContent
import com.hesamsharifi.think.core.ui.FirstTimeTutorialDialog
import com.hesamsharifi.think.core.ui.GameResultDialog
import com.hesamsharifi.think.core.ui.GameTopBar
import com.hesamsharifi.think.core.ui.LifecycleBackgroundResetEffect
import com.hesamsharifi.think.core.ui.ReadyToStartPanel
import com.hesamsharifi.think.core.ui.ResultMetric
import com.hesamsharifi.think.core.ui.ResultTone
import com.hesamsharifi.think.core.ui.TimerProgressBar
import com.hesamsharifi.think.core.ui.thinkBouncePress
import com.hesamsharifi.think.core.ui.thinkErrorShake
import com.hesamsharifi.think.data.datastore.RecordKey
import com.hesamsharifi.think.data.tutorials.GameTutorialRepository
import com.hesamsharifi.think.domain.model.AppSettings
import com.hesamsharifi.think.domain.model.GameId
import com.hesamsharifi.think.domain.model.GameRecord
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class FdPhase { TUTORIAL, READY, COUNTDOWN, PLAYING, RESULT }

@Composable
fun FindDifferentScreen(
    container: AppContainer,
    settings: AppSettings,
    records: Map<RecordKey, GameRecord>,
    onExit: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val tutorial = remember { GameTutorialRepository.tutorialFor(GameId.FIND_DIFFERENT) }
    var phase by remember {
        mutableStateOf(if (settings.hasSeenTutorial(GameId.FIND_DIFFERENT)) FdPhase.READY else FdPhase.TUTORIAL)
    }
    var sessionToken by remember { mutableIntStateOf(0) }
    var countdown by remember { mutableIntStateOf(3) }
    var remainingMs by remember { mutableLongStateOf(FindDifferentEngine.DURATION_MS) }
    var level by remember { mutableIntStateOf(1) }
    var score by remember { mutableIntStateOf(0) }
    var question by remember { mutableStateOf(FindDifferentEngine.generateQuestion(1)) }
    var wrongFlashCell by remember { mutableIntStateOf(-1) }
    var showExitConfirm by remember { mutableStateOf(false) }

    val isRunActive = phase == FdPhase.COUNTDOWN || phase == FdPhase.PLAYING

    fun resetToReady() {
        sessionToken++
        phase = FdPhase.READY
    }

    fun startFresh() {
        sessionToken++
        level = 1
        score = 0
        wrongFlashCell = -1
        question = FindDifferentEngine.generateQuestion(1)
        remainingMs = FindDifferentEngine.DURATION_MS
        countdown = 3
        phase = FdPhase.COUNTDOWN
    }

    LifecycleBackgroundResetEffect(active = isRunActive) { resetToReady() }
    BackHandler { if (isRunActive) showExitConfirm = true else onExit() }

    LaunchedEffect(phase, sessionToken) {
        val token = sessionToken
        when (phase) {
            FdPhase.COUNTDOWN -> {
                for (c in 3 downTo 1) {
                    if (token != sessionToken) return@LaunchedEffect
                    countdown = c
                    container.soundPlayer.playCountdownTick()
                    delay(700L)
                }
                if (token == sessionToken) phase = FdPhase.PLAYING
            }
            FdPhase.PLAYING -> {
                val start = container.clock.elapsedRealtimeMs()
                while (token == sessionToken && phase == FdPhase.PLAYING) {
                    val left = (FindDifferentEngine.DURATION_MS - (container.clock.elapsedRealtimeMs() - start)).coerceAtLeast(0L)
                    remainingMs = left
                    if (left <= 0L) {
                        container.soundPlayer.playFinish()
                        scope.launch {
                            container.preferencesRepository.recordBestScore(GameId.FIND_DIFFERENT, null, score)
                        }
                        phase = FdPhase.RESULT
                        return@LaunchedEffect
                    }
                    delay(40L)
                }
            }
            else -> Unit
        }
    }

    LaunchedEffect(wrongFlashCell) {
        if (wrongFlashCell >= 0) {
            delay(250L)
            wrongFlashCell = -1
        }
    }

    val bestScore = records[RecordKey(GameId.FIND_DIFFERENT, null)]?.bestScore

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        GameTopBar(title = "تفاوت را بیاب", onBack = { if (isRunActive) showExitConfirm = true else onExit() })

        when (phase) {
            FdPhase.TUTORIAL -> FirstTimeTutorialDialog(tutorial) {
                scope.launch { container.preferencesRepository.markTutorialSeen(GameId.FIND_DIFFERENT) }
                phase = FdPhase.READY
            }
            FdPhase.READY -> ReadyToStartPanel(
                title = "تفاوت را بیاب",
                description = "شکل متفاوت در جدول ۴×۴ را پیش از پایان ۶۰ ثانیه لمس کنید.",
                bestSummary = bestScore?.let { "بیشترین یافته: ${PersianUtils.toPersianDigits(it)}" },
                onStart = ::startFresh
            )
            else -> {
                Box(Modifier.fillMaxSize()) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        TimerProgressBar(remainingMs = remainingMs, totalMs = FindDifferentEngine.DURATION_MS)
                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AnimatedScoreText("پیدا‌شده: ${PersianUtils.toPersianDigits(score)}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            AnimatedScoreText("مرحله ${PersianUtils.toPersianDigits(level)}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Spacer(Modifier.height(20.dp))
                        ExpressivePopContent(key = level) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            for (r in 0 until question.gridSize) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    for (c in 0 until question.gridSize) {
                                        val idx = r * question.gridSize + c
                                        val isTarget = idx == question.targetIndex
                                        val hue = if (question.mode == DiffMode.COLOR_HUE && isTarget) {
                                            (question.baseHue + question.targetHueDelta + 360f) % 360f
                                        } else question.baseHue
                                        val rot = if (question.mode == DiffMode.ROTATION && isTarget) {
                                            question.baseRotationDeg + question.targetRotationDeltaDeg
                                        } else question.baseRotationDeg
                                        val shapeColor = Color.hsv(hue, 0.72f, 0.85f)
                                        Card(
                                            modifier = Modifier
                                                .weight(1f)
                                                .aspectRatio(1f)
                                                .thinkBouncePress(pressedScale = 0.88f)
                                                .thinkErrorShake(wrongFlashCell == idx)
                                                .clickable(enabled = phase == FdPhase.PLAYING) {
                                                    if (isTarget) {
                                                        score++
                                                        level++
                                                        container.soundPlayer.playCorrect()
                                                        container.haptics.vibrateLight()
                                                        question = FindDifferentEngine.generateQuestion(level)
                                                    } else {
                                                        wrongFlashCell = idx
                                                        container.soundPlayer.playWrong()
                                                        container.haptics.vibrateError()
                                                    }
                                                }
                                                .testTag("fd_cell_$idx"),
                                            shape = RoundedCornerShape(14.dp),
                                            colors = CardDefaults.cardColors(
                                                containerColor = if (wrongFlashCell == idx) MaterialTheme.colorScheme.errorContainer
                                                else MaterialTheme.colorScheme.surface
                                            )
                                        ) {
                                            Canvas(modifier = Modifier.fillMaxSize().padding(14.dp)) {
                                                val cx = size.width / 2f
                                                val cy = size.height / 2f
                                                val radius = size.minDimension * 0.42f
                                                rotate(degrees = rot, pivot = Offset(cx, cy)) {
                                                    val path = Path().apply {
                                                        moveTo(cx, cy - radius)
                                                        lineTo(cx + radius * 0.88f, cy + radius * 0.8f)
                                                        lineTo(cx - radius * 0.88f, cy + radius * 0.8f)
                                                        close()
                                                    }
                                                    drawPath(path, color = shapeColor)
                                                }
                                            }
                                        }
                                    }
                                    }
                                }
                            }
                        }
                    }
                    if (phase == FdPhase.COUNTDOWN) CountdownOverlay(count = countdown)
                }
            }
        }
    }

    if (phase == FdPhase.RESULT) {
        GameResultDialog(
            title = "پایان زمان",
            feedbackMessage = "دقت دیداری شما در تشخیص تفاوت‌های ظریف ثبت شد.",
            metrics = listOf(
                ResultMetric("تعداد درست", PersianUtils.toPersianDigits(score)),
                ResultMetric("مرحله رسیده", PersianUtils.toPersianDigits(level))
            ),
            tone = if (score >= 8) ResultTone.SUCCESS else ResultTone.NEUTRAL,
            onRetry = ::startFresh,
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
