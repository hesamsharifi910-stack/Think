package com.hesamsharifi.think.feature.games.colorsequence

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.hesamsharifi.think.core.common.AppContainer
import com.hesamsharifi.think.core.common.PersianUtils
import com.hesamsharifi.think.core.ui.AnimatedScoreText
import com.hesamsharifi.think.core.ui.CountdownOverlay
import com.hesamsharifi.think.core.ui.ExitConfirmDialog
import com.hesamsharifi.think.core.ui.FirstTimeTutorialDialog
import com.hesamsharifi.think.core.ui.GameResultDialog
import com.hesamsharifi.think.core.ui.GameTopBar
import com.hesamsharifi.think.core.ui.LifecycleBackgroundResetEffect
import com.hesamsharifi.think.core.ui.ReadyToStartPanel
import com.hesamsharifi.think.core.ui.ResultMetric
import com.hesamsharifi.think.core.ui.ResultTone
import com.hesamsharifi.think.core.ui.ThinkMotion
import com.hesamsharifi.think.core.ui.thinkBouncePress
import com.hesamsharifi.think.data.datastore.RecordKey
import com.hesamsharifi.think.data.tutorials.GameTutorialRepository
import com.hesamsharifi.think.domain.model.AppSettings
import com.hesamsharifi.think.domain.model.GameId
import com.hesamsharifi.think.domain.model.GameRecord
import com.hesamsharifi.think.ui.theme.BoardBlue
import com.hesamsharifi.think.ui.theme.BoardGreen
import com.hesamsharifi.think.ui.theme.BoardRed
import com.hesamsharifi.think.ui.theme.BoardYellow
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class SeqPhase { TUTORIAL, READY, COUNTDOWN, PLAYBACK, INPUT, RESULT }

@Composable
fun ColorSequenceScreen(
    container: AppContainer,
    settings: AppSettings,
    records: Map<RecordKey, GameRecord>,
    onExit: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val tutorial = remember { GameTutorialRepository.tutorialFor(GameId.COLOR_SEQUENCE) }
    var phase by remember {
        mutableStateOf(if (settings.hasSeenTutorial(GameId.COLOR_SEQUENCE)) SeqPhase.READY else SeqPhase.TUTORIAL)
    }
    var sessionToken by remember { mutableIntStateOf(0) }
    var countdown by remember { mutableIntStateOf(3) }
    var gameState by remember { mutableStateOf(ColorSequenceEngine.startNew()) }
    var activePad by remember { mutableIntStateOf(-1) }
    var inputLocked by remember { mutableStateOf(false) }
    var showExitConfirm by remember { mutableStateOf(false) }

    val baseColors = listOf(BoardRed, BoardBlue, BoardGreen, BoardYellow)
    val labels = listOf("قرمز", "آبی", "سبز", "زرد")
    val isRunActive = phase in setOf(SeqPhase.COUNTDOWN, SeqPhase.PLAYBACK, SeqPhase.INPUT)

    fun resetToReady() {
        sessionToken++
        activePad = -1
        inputLocked = false
        phase = SeqPhase.READY
    }

    fun startFresh() {
        sessionToken++
        gameState = ColorSequenceEngine.startNew()
        activePad = -1
        inputLocked = false
        countdown = 3
        phase = SeqPhase.COUNTDOWN
    }

    LifecycleBackgroundResetEffect(active = isRunActive) { resetToReady() }
    BackHandler { if (isRunActive) showExitConfirm = true else onExit() }

    LaunchedEffect(phase, sessionToken, gameState.sequence.size) {
        val token = sessionToken
        when (phase) {
            SeqPhase.COUNTDOWN -> {
                for (c in 3 downTo 1) {
                    if (token != sessionToken) return@LaunchedEffect
                    countdown = c
                    container.soundPlayer.playCountdownTick()
                    delay(700L)
                }
                if (token == sessionToken) phase = SeqPhase.PLAYBACK
            }
            SeqPhase.PLAYBACK -> {
                inputLocked = true
                delay(400L)
                for (colorIdx in gameState.sequence) {
                    if (token != sessionToken) return@LaunchedEffect
                    activePad = colorIdx
                    container.soundPlayer.playSequenceTone(colorIdx)
                    delay(460L)
                    activePad = -1
                    delay(200L)
                }
                if (token == sessionToken) {
                    inputLocked = false
                    phase = SeqPhase.INPUT
                }
            }
            else -> Unit
        }
    }

    val bestLen = records[RecordKey(GameId.COLOR_SEQUENCE, null)]?.bestLevelOrLength

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        GameTopBar(title = "توالی رنگ‌ها", onBack = { if (isRunActive) showExitConfirm = true else onExit() })

        when (phase) {
            SeqPhase.TUTORIAL -> FirstTimeTutorialDialog(tutorial) {
                scope.launch { container.preferencesRepository.markTutorialSeen(GameId.COLOR_SEQUENCE) }
                phase = SeqPhase.READY
            }
            SeqPhase.READY -> ReadyToStartPanel(
                title = "توالی رنگ‌ها",
                description = "ترتیب روشن‌شدن و صدای رنگ‌ها را به خاطر بسپارید و تکرار کنید.",
                bestSummary = bestLen?.let { "بهترین توالی: ${PersianUtils.toPersianDigits(it)} رنگ" },
                onStart = ::startFresh
            )
            else -> {
                Box(Modifier.fillMaxSize()) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 24.dp, vertical = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Text(
                                text = when (phase) {
                                    SeqPhase.PLAYBACK -> "با دقت نگاه و گوش کنید..."
                                    SeqPhase.INPUT -> "نوبت شماست (${PersianUtils.toPersianDigits(gameState.inputIndex)} از ${PersianUtils.toPersianDigits(gameState.sequence.size)})"
                                    else -> ""
                                },
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                            )
                        }
                        Spacer(Modifier.height(28.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            for (row in 0..1) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                                ) {
                                    for (col in 0..1) {
                                        val idx = row * 2 + col
                                        val isLit = activePad == idx
                                        val bg by animateColorAsState(
                                            targetValue = if (isLit) baseColors[idx] else baseColors[idx].copy(alpha = 0.58f),
                                            label = "seq_pad"
                                        )
                                        val padScale by animateFloatAsState(
                                            targetValue = if (isLit) 1.07f else 1f,
                                            animationSpec = ThinkMotion.bouncySpring(dampingRatio = 0.45f),
                                            label = "seq_pad_scale"
                                        )
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .aspectRatio(1f)
                                                .graphicsLayer {
                                                    scaleX = padScale
                                                    scaleY = padScale
                                                }
                                                .thinkBouncePress(pressedScale = 0.9f)
                                                .clip(RoundedCornerShape(24.dp))
                                                .background(bg)
                                                .border(
                                                    width = if (isLit) 4.dp else 2.dp,
                                                    color = if (isLit) Color.White else baseColors[idx],
                                                    shape = RoundedCornerShape(24.dp)
                                                )
                                                .clickable(enabled = phase == SeqPhase.INPUT && !inputLocked) {
                                                    val token = sessionToken
                                                    inputLocked = true
                                                    activePad = idx
                                                    container.soundPlayer.playSequenceTone(idx)
                                                    container.haptics.vibrateLight()
                                                    scope.launch {
                                                        delay(180L)
                                                        if (token != sessionToken) return@launch
                                                        activePad = -1
                                                        when (val res = ColorSequenceEngine.onTap(gameState, idx)) {
                                                            SequenceTapResult.Ignored -> inputLocked = false
                                                            is SequenceTapResult.StepCorrect -> {
                                                                gameState = res.updated
                                                                inputLocked = false
                                                            }
                                                            is SequenceTapResult.RoundComplete -> {
                                                                gameState = res.updated
                                                                container.soundPlayer.playCorrect()
                                                                delay(450L)
                                                                if (token == sessionToken) {
                                                                    gameState = ColorSequenceEngine.extend(gameState)
                                                                    phase = SeqPhase.PLAYBACK
                                                                }
                                                            }
                                                            is SequenceTapResult.Wrong -> {
                                                                container.soundPlayer.playWrong()
                                                                container.haptics.vibrateError()
                                                                val completed = gameState.completedLength
                                                                if (completed > 0) {
                                                                    container.preferencesRepository.recordBestLength(
                                                                        GameId.COLOR_SEQUENCE,
                                                                        null,
                                                                        completed
                                                                    )
                                                                }
                                                                phase = SeqPhase.RESULT
                                                            }
                                                        }
                                                    }
                                                }
                                                .testTag("seq_button_$idx"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = labels[idx],
                                                color = Color.White,
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(24.dp))
                        AnimatedScoreText(
                            text = "توالی‌های کامل‌شده: ${PersianUtils.toPersianDigits(gameState.completedLength)}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (phase == SeqPhase.COUNTDOWN) CountdownOverlay(count = countdown)
                }
            }
        }
    }

    if (phase == SeqPhase.RESULT) {
        GameResultDialog(
            title = "پایان بازی",
            feedbackMessage = if (gameState.completedLength > 0)
                "توالی ${PersianUtils.toPersianDigits(gameState.completedLength)} رنگی را کامل تکرار کردید."
            else "دوباره تلاش کنید و با دقت به آهنگ‌ها گوش دهید.",
            metrics = listOf(
                ResultMetric("طول توالی کامل‌شده", "${PersianUtils.toPersianDigits(gameState.completedLength)} رنگ")
            ),
            tone = if (gameState.completedLength >= 4) ResultTone.SUCCESS else ResultTone.NEUTRAL,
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
