package com.hesamsharifi.think.feature.games.numbersee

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
import androidx.compose.runtime.mutableLongStateOf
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
import androidx.compose.ui.unit.sp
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
import com.hesamsharifi.think.core.ui.TimerProgressBar
import com.hesamsharifi.think.core.ui.thinkBouncePress
import com.hesamsharifi.think.core.ui.thinkErrorShake
import com.hesamsharifi.think.data.datastore.RecordKey
import com.hesamsharifi.think.data.tutorials.GameTutorialRepository
import com.hesamsharifi.think.domain.model.AppSettings
import com.hesamsharifi.think.domain.model.GameId
import com.hesamsharifi.think.domain.model.GameRecord
import com.hesamsharifi.think.ui.theme.ThinkThemeExtras
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class NumberSeePhase { TUTORIAL, READY, COUNTDOWN, PLAYING, RESULT }

@Composable
fun NumberSeeScreen(
    container: AppContainer,
    settings: AppSettings,
    records: Map<RecordKey, GameRecord>,
    onExit: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val tutorial = remember { GameTutorialRepository.tutorialFor(GameId.NUMBER_SEE) }
    var phase by remember {
        mutableStateOf(if (settings.hasSeenTutorial(GameId.NUMBER_SEE)) NumberSeePhase.READY else NumberSeePhase.TUTORIAL)
    }
    var sessionToken by remember { mutableIntStateOf(0) }
    var countdown by remember { mutableIntStateOf(3) }
    var board by remember { mutableStateOf(NumberSeeEngine.generateBoard()) }
    var remainingMs by remember { mutableLongStateOf(NumberSeeStateData.DURATION_MS) }
    var elapsedMs by remember { mutableLongStateOf(0L) }
    var won by remember { mutableStateOf(false) }
    var failedByMistake by remember { mutableStateOf(false) }
    var showExitConfirm by remember { mutableStateOf(false) }

    val isRunActive = phase == NumberSeePhase.COUNTDOWN || phase == NumberSeePhase.PLAYING

    fun resetToReady() {
        sessionToken++
        phase = NumberSeePhase.READY
    }

    fun startFresh() {
        sessionToken++
        board = NumberSeeEngine.generateBoard()
        remainingMs = NumberSeeStateData.DURATION_MS
        elapsedMs = 0L
        won = false
        failedByMistake = false
        countdown = 3
        phase = NumberSeePhase.COUNTDOWN
    }

    LifecycleBackgroundResetEffect(active = isRunActive) { resetToReady() }
    BackHandler { if (isRunActive) showExitConfirm = true else onExit() }

    LaunchedEffect(phase, sessionToken) {
        val token = sessionToken
        when (phase) {
            NumberSeePhase.COUNTDOWN -> {
                for (c in 3 downTo 1) {
                    if (token != sessionToken) return@LaunchedEffect
                    countdown = c
                    container.soundPlayer.playCountdownTick()
                    delay(700L)
                }
                if (token != sessionToken) return@LaunchedEffect
                container.soundPlayer.playCountdownTick(finalGo = true)
                phase = NumberSeePhase.PLAYING
            }
            NumberSeePhase.PLAYING -> {
                val start = container.clock.elapsedRealtimeMs()
                while (token == sessionToken && phase == NumberSeePhase.PLAYING && !failedByMistake) {
                    val elapsed = container.clock.elapsedRealtimeMs() - start
                    elapsedMs = elapsed
                    val left = (NumberSeeStateData.DURATION_MS - elapsed).coerceAtLeast(0L)
                    remainingMs = left
                    if (left <= 0L) {
                        won = false
                        failedByMistake = false
                        container.soundPlayer.playWrong()
                        container.haptics.vibrateError()
                        phase = NumberSeePhase.RESULT
                        return@LaunchedEffect
                    }
                    delay(40L)
                }
            }
            else -> Unit
        }
    }

    // Brief red flash on wrong tap, then immediately end the game
    LaunchedEffect(failedByMistake, sessionToken) {
        if (failedByMistake) {
            val token = sessionToken
            delay(450L)
            if (token == sessionToken) {
                won = false
                phase = NumberSeePhase.RESULT
            }
        }
    }

    val bestTime = records[RecordKey(GameId.NUMBER_SEE, null)]?.bestTimeMillis

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        GameTopBar(title = "عددبینی", onBack = { if (isRunActive) showExitConfirm = true else onExit() })

        when (phase) {
            NumberSeePhase.TUTORIAL -> {
                FirstTimeTutorialDialog(tutorial = tutorial) {
                    scope.launch { container.preferencesRepository.markTutorialSeen(GameId.NUMBER_SEE) }
                    phase = NumberSeePhase.READY
                }
            }
            NumberSeePhase.READY -> {
                ReadyToStartPanel(
                    title = "عددبینی",
                    description = "اعداد ۱ تا ۲۰ را به ترتیب و بدون هیچ اشتباهی لمس کنید. یک اشتباه = پایان بازی!",
                    bestSummary = bestTime?.let { "بهترین زمان: ${PersianUtils.formatSeconds(it)}" },
                    onStart = ::startFresh
                )
            }
            else -> {
                Box(modifier = Modifier.fillMaxSize()) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        TimerProgressBar(remainingMs = remainingMs, totalMs = NumberSeeStateData.DURATION_MS)
                        Spacer(Modifier.height(12.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            AnimatedScoreText(
                                text = "عدد بعدی: ${PersianUtils.toPersianDigits(board.expectedNumber.coerceAtMost(20))}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp)
                            )
                        }
                        Spacer(Modifier.height(18.dp))

                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            for (r in 0 until NumberSeeStateData.ROWS) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    for (c in 0 until NumberSeeStateData.COLS) {
                                        val num = board.numbers[r * NumberSeeStateData.COLS + c]
                                        val found = num in board.foundNumbers
                                        val isWrong = board.wrongNumberFlash == num
                                        val bg by animateColorAsState(
                                            targetValue = when {
                                                found -> ThinkThemeExtras.colors.successContainer
                                                isWrong -> MaterialTheme.colorScheme.errorContainer
                                                else -> MaterialTheme.colorScheme.surface
                                            },
                                            label = "num_bg"
                                        )
                                        val borderColor = when {
                                            found -> ThinkThemeExtras.colors.success
                                            isWrong -> MaterialTheme.colorScheme.error
                                            else -> MaterialTheme.colorScheme.outlineVariant
                                        }
                                        val tileScale by animateFloatAsState(
                                            targetValue = if (found) 0.94f else 1f,
                                            animationSpec = ThinkMotion.bouncySpring(dampingRatio = 0.5f),
                                            label = "num_see_scale"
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
                                                .thinkErrorShake(isWrong)
                                                .clickable(enabled = phase == NumberSeePhase.PLAYING && !found && !failedByMistake) {
                                                    when (val res = NumberSeeEngine.onTap(board, num)) {
                                                        NumberSeeTapResult.Ignored -> Unit
                                                        is NumberSeeTapResult.Correct -> {
                                                            board = res.updated
                                                            container.soundPlayer.playCorrect()
                                                            container.haptics.vibrateLight()
                                                            if (res.completed) {
                                                                val finalTime = elapsedMs.coerceAtLeast(100L)
                                                                won = true
                                                                container.soundPlayer.playFinish()
                                                                scope.launch {
                                                                    container.preferencesRepository.recordBestTime(
                                                                        GameId.NUMBER_SEE,
                                                                        null,
                                                                        finalTime
                                                                    )
                                                                }
                                                                phase = NumberSeePhase.RESULT
                                                            }
                                                        }
                                                        is NumberSeeTapResult.Wrong -> {
                                                            board = res.updated
                                                            failedByMistake = true
                                                            container.soundPlayer.playWrong()
                                                            container.haptics.vibrateError()
                                                        }
                                                    }
                                                }
                                                .testTag("number_see_cell_$num"),
                                            shape = RoundedCornerShape(16.dp),
                                            colors = CardDefaults.cardColors(containerColor = bg),
                                            border = BorderStroke(if (found || isWrong) 2.dp else 1.dp, borderColor)
                                        ) {
                                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = PersianUtils.toPersianDigits(num),
                                                    fontSize = 24.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (found) ThinkThemeExtras.colors.success
                                                    else MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    if (phase == NumberSeePhase.COUNTDOWN) {
                        CountdownOverlay(count = countdown)
                    }
                }
            }
        }
    }

    if (phase == NumberSeePhase.RESULT) {
        GameResultDialog(
            title = when {
                won -> "عالی بود!"
                failedByMistake -> "اشتباه! بازی تمام شد"
                else -> "زمان تمام شد"
            },
            feedbackMessage = when {
                won -> "همه اعداد را به ترتیب درست و سریع لمس کردید."
                failedByMistake -> "با لمس عدد اشتباه (${PersianUtils.toPersianDigits(board.wrongNumberFlash ?: 0)}) بازی پایان یافت."
                else -> "در ۶۰ ثانیه تمام اعداد لمس نشدند."
            },
            metrics = listOf(
                ResultMetric("اعداد درست", "${PersianUtils.toPersianDigits(board.foundNumbers.size)} از ۲۰"),
                ResultMetric("زمان", PersianUtils.formatSeconds(elapsedMs))
            ),
            tone = if (won) ResultTone.SUCCESS else ResultTone.FAILURE,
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
