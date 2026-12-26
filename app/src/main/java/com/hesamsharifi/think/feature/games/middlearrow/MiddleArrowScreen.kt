package com.hesamsharifi.think.feature.games.middlearrow

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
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

private enum class MaPhase { TUTORIAL, READY, COUNTDOWN, PLAYING, RESULT }

private fun ArrowDirection.toIcon(): ImageVector = when (this) {
    ArrowDirection.UP -> Icons.Default.ArrowUpward
    ArrowDirection.DOWN -> Icons.Default.ArrowDownward
    // Use absolute LTR arrow directions so LEFT literally points left and RIGHT literally points right
    ArrowDirection.LEFT -> Icons.AutoMirrored.Filled.ArrowBack
    ArrowDirection.RIGHT -> Icons.AutoMirrored.Filled.ArrowForward
}

@Composable
fun MiddleArrowScreen(
    container: AppContainer,
    settings: AppSettings,
    records: Map<RecordKey, GameRecord>,
    onExit: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val tutorial = remember { GameTutorialRepository.tutorialFor(GameId.MIDDLE_ARROW) }
    var phase by remember {
        mutableStateOf(if (settings.hasSeenTutorial(GameId.MIDDLE_ARROW)) MaPhase.READY else MaPhase.TUTORIAL)
    }
    var sessionToken by remember { mutableIntStateOf(0) }
    var countdown by remember { mutableIntStateOf(3) }
    var remainingMs by remember { mutableLongStateOf(MiddleArrowEngine.DURATION_MS) }
    var question by remember { mutableStateOf(MiddleArrowEngine.nextQuestion()) }
    var score by remember { mutableIntStateOf(0) }
    var correctCount by remember { mutableIntStateOf(0) }
    var wrongCount by remember { mutableIntStateOf(0) }
    var wrongShakeToken by remember { mutableIntStateOf(0) }
    var showExitConfirm by remember { mutableStateOf(false) }

    val isRunActive = phase == MaPhase.COUNTDOWN || phase == MaPhase.PLAYING

    fun resetToReady() {
        sessionToken++
        phase = MaPhase.READY
    }

    fun startFresh() {
        sessionToken++
        question = MiddleArrowEngine.nextQuestion()
        score = 0
        correctCount = 0
        wrongCount = 0
        remainingMs = MiddleArrowEngine.DURATION_MS
        countdown = 3
        phase = MaPhase.COUNTDOWN
    }

    LifecycleBackgroundResetEffect(active = isRunActive) { resetToReady() }
    BackHandler { if (isRunActive) showExitConfirm = true else onExit() }

    LaunchedEffect(phase, sessionToken) {
        val token = sessionToken
        when (phase) {
            MaPhase.COUNTDOWN -> {
                for (c in 3 downTo 1) {
                    if (token != sessionToken) return@LaunchedEffect
                    countdown = c
                    container.soundPlayer.playCountdownTick()
                    delay(700L)
                }
                if (token == sessionToken) phase = MaPhase.PLAYING
            }
            MaPhase.PLAYING -> {
                val start = container.clock.elapsedRealtimeMs()
                while (token == sessionToken && phase == MaPhase.PLAYING) {
                    val left = (MiddleArrowEngine.DURATION_MS - (container.clock.elapsedRealtimeMs() - start)).coerceAtLeast(0L)
                    remainingMs = left
                    if (left <= 0L) {
                        container.soundPlayer.playFinish()
                        scope.launch {
                            container.preferencesRepository.recordBestScore(GameId.MIDDLE_ARROW, null, score)
                        }
                        phase = MaPhase.RESULT
                        return@LaunchedEffect
                    }
                    delay(40L)
                }
            }
            else -> Unit
        }
    }

    fun submit(dir: ArrowDirection) {
        if (phase != MaPhase.PLAYING) return
        val delta = MiddleArrowEngine.scoreDelta(question, dir)
        score += delta
        if (delta > 0) {
            correctCount++
            container.soundPlayer.playCorrect()
            container.haptics.vibrateLight()
        } else {
            wrongCount++
            wrongShakeToken++
            container.soundPlayer.playWrong()
            container.haptics.vibrateError()
        }
        question = MiddleArrowEngine.nextQuestion()
    }

    val bestScore = records[RecordKey(GameId.MIDDLE_ARROW, null)]?.bestScore

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        GameTopBar(title = "فلش میانی", onBack = { if (isRunActive) showExitConfirm = true else onExit() })

        when (phase) {
            MaPhase.TUTORIAL -> FirstTimeTutorialDialog(tutorial) {
                scope.launch { container.preferencesRepository.markTutorialSeen(GameId.MIDDLE_ARROW) }
                phase = MaPhase.READY
            }
            MaPhase.READY -> ReadyToStartPanel(
                title = "فلش میانی",
                description = "بدون توجه به فلش‌های کناری، فقط جهت فلش وسط ردیف را انتخاب کنید.",
                bestSummary = bestScore?.let { "بهترین امتیاز: ${PersianUtils.toPersianDigits(it)}" },
                onStart = ::startFresh
            )
            else -> {
                Box(Modifier.fillMaxSize()) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        TimerProgressBar(remainingMs = remainingMs, totalMs = MiddleArrowEngine.DURATION_MS)
                        Spacer(Modifier.height(14.dp))
                        AnimatedScoreText(
                            text = "امتیاز: ${PersianUtils.toPersianDigits(score)}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.weight(1f))
                        // Use LTR inside the arrow row & directional pad so physical left/right icons never mirror confusingly
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .thinkErrorShake(if (wrongShakeToken > 0) wrongShakeToken else null),
                                shape = RoundedCornerShape(22.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                            ) {
                                ExpressivePopContent(key = correctCount + wrongCount) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 36.dp, horizontal = 12.dp),
                                        horizontalArrangement = Arrangement.SpaceEvenly,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        question.arrows.forEachIndexed { idx, dir ->
                                            val isMid = idx == question.arrows.size / 2
                                            Surface(
                                                modifier = Modifier
                                                    .size(if (isMid) 58.dp else 44.dp)
                                                    .then(
                                                        if (isMid) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, CircleShape)
                                                        else Modifier
                                                    ),
                                                shape = CircleShape,
                                                color = if (isMid) MaterialTheme.colorScheme.primaryContainer
                                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(
                                                        imageVector = dir.toIcon(),
                                                        contentDescription = if (isMid) "فلش میانی" else null,
                                                        modifier = Modifier.size(if (isMid) 32.dp else 24.dp),
                                                        tint = if (isMid) MaterialTheme.colorScheme.onPrimaryContainer
                                                        else MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            Spacer(Modifier.weight(1f))
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                DirButton(ArrowDirection.UP, onClick = { submit(ArrowDirection.UP) })
                                Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                                    DirButton(ArrowDirection.LEFT, onClick = { submit(ArrowDirection.LEFT) })
                                    DirButton(ArrowDirection.DOWN, onClick = { submit(ArrowDirection.DOWN) })
                                    DirButton(ArrowDirection.RIGHT, onClick = { submit(ArrowDirection.RIGHT) })
                                }
                            }
                        }
                        Spacer(Modifier.height(16.dp))
                    }
                    if (phase == MaPhase.COUNTDOWN) CountdownOverlay(count = countdown)
                }
            }
        }
    }

    if (phase == MaPhase.RESULT) {
        GameResultDialog(
            title = "پایان زمان",
            feedbackMessage = "تمرکز شما روی محرک میانی ثبت شد.",
            metrics = listOf(
                ResultMetric("امتیاز خالص", PersianUtils.toPersianDigits(score)),
                ResultMetric("درست", PersianUtils.toPersianDigits(correctCount)),
                ResultMetric("نادرست", PersianUtils.toPersianDigits(wrongCount))
            ),
            tone = if (score > 0) ResultTone.SUCCESS else ResultTone.NEUTRAL,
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

@Composable
private fun DirButton(direction: ArrowDirection, onClick: () -> Unit) {
    FilledTonalButton(
        onClick = onClick,
        modifier = Modifier
            .size(72.dp)
            .thinkBouncePress(pressedScale = 0.88f)
            .testTag("arrow_btn_${direction.name.lowercase()}"),
        shape = RoundedCornerShape(18.dp)
    ) {
        Icon(direction.toIcon(), contentDescription = direction.labelFa, modifier = Modifier.size(30.dp))
    }
}
