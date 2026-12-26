package com.hesamsharifi.think.feature.games.cube

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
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
import com.hesamsharifi.think.core.ui.TimerProgressBar
import com.hesamsharifi.think.core.ui.thinkErrorShake
import com.hesamsharifi.think.data.datastore.RecordKey
import com.hesamsharifi.think.data.tutorials.GameTutorialRepository
import com.hesamsharifi.think.domain.model.AppSettings
import com.hesamsharifi.think.domain.model.Difficulty
import com.hesamsharifi.think.domain.model.GameId
import com.hesamsharifi.think.domain.model.GameRecord
import com.hesamsharifi.think.ui.theme.BoardBlue
import com.hesamsharifi.think.ui.theme.BoardGreen
import com.hesamsharifi.think.ui.theme.BoardRed
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

private enum class CubePhase {
    TUTORIAL, DIFFICULTY, COUNTDOWN, MEMORIZE, BLANK, ANSWER, REVEAL_LOSS, RESULT
}

@Composable
fun CubeScreen(
    container: AppContainer,
    settings: AppSettings,
    records: Map<RecordKey, GameRecord>,
    onExit: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val tutorial = remember { GameTutorialRepository.tutorialFor(GameId.CUBE) }
    var selectedDifficulty by remember { mutableStateOf(settings.difficultyFor(GameId.CUBE)) }
    var phase by remember {
        mutableStateOf(if (settings.hasSeenTutorial(GameId.CUBE)) CubePhase.DIFFICULTY else CubePhase.TUTORIAL)
    }
    var sessionToken by remember { mutableIntStateOf(0) }
    var countdown by remember { mutableIntStateOf(3) }
    var round by remember { mutableStateOf<CubeRound?>(null) }
    var remainingMs by remember { mutableLongStateOf(CubeRound.ANSWER_DURATION_MS) }
    var completionTimeMs by remember { mutableLongStateOf(0L) }
    var won by remember { mutableStateOf(false) }
    var lossReason by remember { mutableStateOf("") }
    var showExitConfirm by remember { mutableStateOf(false) }
    var scale by remember { mutableFloatStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }
    var boardSize by remember { mutableStateOf(IntSize.Zero) }

    val isRunActive = phase in setOf(CubePhase.COUNTDOWN, CubePhase.MEMORIZE, CubePhase.BLANK, CubePhase.ANSWER)

    fun resetToDifficulty() {
        sessionToken++
        scale = 1f
        panOffset = Offset.Zero
        round = null
        phase = CubePhase.DIFFICULTY
    }

    fun startSession() {
        sessionToken++
        scale = 1f
        panOffset = Offset.Zero
        round = CubeEngine.generateRound(selectedDifficulty)
        won = false
        lossReason = ""
        completionTimeMs = 0L
        remainingMs = CubeRound.ANSWER_DURATION_MS
        countdown = 3
        phase = CubePhase.COUNTDOWN
        scope.launch { container.preferencesRepository.setLastDifficulty(GameId.CUBE, selectedDifficulty) }
    }

    LifecycleBackgroundResetEffect(active = isRunActive) {
        resetToDifficulty()
    }

    BackHandler {
        if (isRunActive) showExitConfirm = true else onExit()
    }

    // Phase timeline driver (single cancellable coroutine keyed by sessionToken)
    LaunchedEffect(phase, sessionToken) {
        val token = sessionToken
        when (phase) {
            CubePhase.COUNTDOWN -> {
                for (c in 3 downTo 1) {
                    if (token != sessionToken) return@LaunchedEffect
                    countdown = c
                    container.soundPlayer.playCountdownTick()
                    delay(700L)
                }
                if (token != sessionToken) return@LaunchedEffect
                container.soundPlayer.playCountdownTick(finalGo = true)
                phase = CubePhase.MEMORIZE
            }
            CubePhase.MEMORIZE -> {
                delay(CubeRound.MEMORIZE_DURATION_MS)
                if (token == sessionToken) phase = CubePhase.BLANK
            }
            CubePhase.BLANK -> {
                delay(CubeRound.BLANK_DURATION_MS)
                if (token == sessionToken) {
                    remainingMs = CubeRound.ANSWER_DURATION_MS
                    phase = CubePhase.ANSWER
                }
            }
            CubePhase.ANSWER -> {
                val start = container.clock.elapsedRealtimeMs()
                while (token == sessionToken && phase == CubePhase.ANSWER) {
                    val elapsed = container.clock.elapsedRealtimeMs() - start
                    val left = (CubeRound.ANSWER_DURATION_MS - elapsed).coerceAtLeast(0L)
                    remainingMs = left
                    if (left <= 0L) {
                        won = false
                        lossReason = "زمان ۱۵ ثانیه‌ای تمام شد."
                        container.soundPlayer.playWrong()
                        container.haptics.vibrateError()
                        phase = CubePhase.REVEAL_LOSS
                        return@LaunchedEffect
                    }
                    delay(40L)
                }
            }
            CubePhase.REVEAL_LOSS -> {
                delay(1500L)
                if (token == sessionToken) phase = CubePhase.RESULT
            }
            else -> Unit
        }
    }

    val diffRecords = remember(records) {
        Difficulty.entries.mapNotNull { d -> records[RecordKey(GameId.CUBE, d)]?.let { d to it } }.toMap()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        GameTopBar(
            title = "مکعب",
            subtitle = if (phase == CubePhase.DIFFICULTY || phase == CubePhase.TUTORIAL) null else selectedDifficulty.labelFa,
            onBack = { if (isRunActive) showExitConfirm = true else onExit() }
        )

        when (phase) {
            CubePhase.TUTORIAL -> {
                FirstTimeTutorialDialog(
                    tutorial = tutorial,
                    onAcknowledge = {
                        scope.launch { container.preferencesRepository.markTutorialSeen(GameId.CUBE) }
                        phase = CubePhase.DIFFICULTY
                    }
                )
            }
            CubePhase.DIFFICULTY -> {
                DifficultyPickerView(
                    gameId = GameId.CUBE,
                    selectedDifficulty = selectedDifficulty,
                    descriptions = mapOf(
                        Difficulty.EASY to "۲ خانه تغییرنیافته · ۱۵ ثانیه فرصت",
                        Difficulty.MEDIUM to "۳ خانه تغییرنیافته · ۱۵ ثانیه فرصت",
                        Difficulty.HARD to "۴ خانه تغییرنیافته · ۱۵ ثانیه فرصت"
                    ),
                    recordsByDifficulty = diffRecords,
                    onSelect = { selectedDifficulty = it },
                    onContinue = ::startSession
                )
            }
            else -> {
                val activeRound = round
                val statusText = when (phase) {
                    CubePhase.MEMORIZE -> "خانه‌های قرمز را به خاطر بسپارید (۵ ثانیه)"
                    CubePhase.BLANK -> "آماده شوید..."
                    CubePhase.ANSWER -> "خانه‌های هدف را لمس کنید (${PersianUtils.toPersianDigits(activeRound?.remainingTargets?.size ?: 0)} باقی‌مانده)"
                    CubePhase.REVEAL_LOSS -> "خانه‌های درست مشخص شده‌اند"
                    else -> ""
                }
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (phase == CubePhase.ANSWER) {
                        TimerProgressBar(remainingMs = remainingMs, totalMs = CubeRound.ANSWER_DURATION_MS)
                    } else {
                        Spacer(Modifier.height(28.dp))
                    }
                    Spacer(Modifier.height(10.dp))
                    Surface(
                        modifier = Modifier.thinkErrorShake(phase == CubePhase.REVEAL_LOSS),
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AnimatedScoreText(statusText, style = MaterialTheme.typography.titleSmall)
                        }
                    }
                    Spacer(Modifier.height(14.dp))

                    val baseA = MaterialTheme.colorScheme.surfaceVariant
                    val baseB = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.72f)
                    val neutralColor = MaterialTheme.colorScheme.surfaceVariant
                    val highlightBorder = MaterialTheme.colorScheme.onBackground

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .thinkErrorShake(phase == CubePhase.REVEAL_LOSS),
                        contentAlignment = Alignment.Center
                    ) {
                        if (activeRound != null) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.surface)
                                    .onSizeChanged { boardSize = it }
                                    .pointerInput(phase, activeRound, sessionToken) {
                                        awaitEachGesture {
                                            val down = awaitFirstDown(requireUnconsumed = false)
                                            var moved = false
                                            var multiTouch = false
                                            var totalDrag = Offset.Zero
                                            val startPos = down.position
                                            do {
                                                val event = awaitPointerEvent()
                                                if (event.changes.size > 1) {
                                                    multiTouch = true
                                                    val zoomChange = event.calculateZoom()
                                                    val panChange = event.calculatePan()
                                                    val newScale = (scale * zoomChange).coerceIn(1f, 3.8f)
                                                    val maxOffset = ((newScale - 1f) * boardSize.width / 2f).coerceAtLeast(0f)
                                                    val nextPan = Offset(
                                                        (panOffset.x + panChange.x).coerceIn(-maxOffset, maxOffset),
                                                        (panOffset.y + panChange.y).coerceIn(-maxOffset, maxOffset)
                                                    )
                                                    scale = newScale
                                                    panOffset = if (newScale <= 1.01f) Offset.Zero else nextPan
                                                    event.changes.forEach { it.consume() }
                                                } else if (event.changes.size == 1 && scale > 1.02f) {
                                                    val change = event.changes.first()
                                                    val delta = change.position - change.previousPosition
                                                    totalDrag += delta
                                                    if (abs(totalDrag.x) > 10f || abs(totalDrag.y) > 10f) {
                                                        moved = true
                                                        val maxOffset = ((scale - 1f) * boardSize.width / 2f).coerceAtLeast(0f)
                                                        panOffset = Offset(
                                                            (panOffset.x + delta.x).coerceIn(-maxOffset, maxOffset),
                                                            (panOffset.y + delta.y).coerceIn(-maxOffset, maxOffset)
                                                        )
                                                        change.consume()
                                                    }
                                                } else if (event.changes.size == 1) {
                                                    val change = event.changes.first()
                                                    val d = change.position - startPos
                                                    if (abs(d.x) > 14f || abs(d.y) > 14f) moved = true
                                                }
                                            } while (event.changes.any { it.pressed })

                                            if (!multiTouch && !moved && phase == CubePhase.ANSWER && boardSize.width > 0) {
                                                val centerX = boardSize.width / 2f
                                                val centerY = boardSize.height / 2f
                                                val localX = (startPos.x - centerX - panOffset.x) / scale + centerX
                                                val localY = (startPos.y - centerY - panOffset.y) / scale + centerY
                                                val col = ((localX / boardSize.width) * activeRound.gridSize).toInt()
                                                val row = ((localY / boardSize.height) * activeRound.gridSize).toInt()
                                                if (col in 0 until activeRound.gridSize && row in 0 until activeRound.gridSize) {
                                                    val idx = row * activeRound.gridSize + col
                                                    when (val outcome = CubeEngine.onCellTap(activeRound, idx)) {
                                                        CubeTapOutcome.Ignored -> Unit
                                                        is CubeTapOutcome.Correct -> {
                                                            round = outcome.updated
                                                            container.soundPlayer.playCorrect()
                                                            container.haptics.vibrateCorrect()
                                                            if (outcome.won) {
                                                                val elapsed = (CubeRound.ANSWER_DURATION_MS - remainingMs).coerceAtLeast(100L)
                                                                completionTimeMs = elapsed
                                                                won = true
                                                                container.soundPlayer.playFinish()
                                                                scope.launch {
                                                                    container.preferencesRepository.recordBestTime(
                                                                        GameId.CUBE,
                                                                        selectedDifficulty,
                                                                        elapsed
                                                                    )
                                                                }
                                                                phase = CubePhase.RESULT
                                                            }
                                                        }
                                                        is CubeTapOutcome.Wrong -> {
                                                            round = outcome.updated
                                                            won = false
                                                            lossReason = "یک خانه اشتباه لمس شد."
                                                            container.soundPlayer.playWrong()
                                                            container.haptics.vibrateError()
                                                            phase = CubePhase.REVEAL_LOSS
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                            ) {
                                Canvas(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .graphicsLayer {
                                            scaleX = scale
                                            scaleY = scale
                                            translationX = panOffset.x
                                            translationY = panOffset.y
                                        }
                                ) {
                                    val n = activeRound.gridSize
                                    val cellW = size.width / n
                                    val cellH = size.height / n
                                    val gap = 1.5.dp.toPx()
                                    val corner = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                                    for (r in 0 until n) {
                                        for (c in 0 until n) {
                                            val idx = r * n + c
                                            val checker = if ((r + c) % 2 == 0) baseA else baseB
                                            val color: Color = when (phase) {
                                                CubePhase.MEMORIZE ->
                                                    if (idx in activeRound.highlightedCells) BoardRed else checker
                                                CubePhase.BLANK -> neutralColor
                                                CubePhase.ANSWER -> when {
                                                    idx in activeRound.foundTargets -> BoardGreen
                                                    idx in activeRound.highlightedCells && idx !in activeRound.targetCells -> BoardBlue
                                                    else -> checker
                                                }
                                                CubePhase.REVEAL_LOSS, CubePhase.RESULT -> when {
                                                    idx == activeRound.wrongTappedCell -> BoardRed
                                                    idx in activeRound.foundTargets -> BoardGreen
                                                    idx in activeRound.targetCells -> Color(0xFFFFB300)
                                                    idx in activeRound.highlightedCells -> BoardBlue.copy(alpha = 0.55f)
                                                    else -> checker
                                                }
                                                else -> checker
                                            }
                                            val topLeft = Offset(c * cellW + gap, r * cellH + gap)
                                            val rectSize = Size(cellW - gap * 2f, cellH - gap * 2f)
                                            drawRoundRect(color = color, topLeft = topLeft, size = rectSize, cornerRadius = corner)
                                            if ((phase == CubePhase.REVEAL_LOSS || phase == CubePhase.RESULT) && idx in activeRound.targetCells) {
                                                drawRoundRect(
                                                    color = highlightBorder,
                                                    topLeft = topLeft,
                                                    size = rectSize,
                                                    cornerRadius = corner,
                                                    style = Stroke(width = 1.8.dp.toPx())
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        if (phase == CubePhase.COUNTDOWN) {
                            CountdownOverlay(count = countdown)
                        }
                    }

                    Text(
                        text = "برای بزرگ‌نمایی از دو انگشت استفاده کنید",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                }
            }
        }
    }

    if (phase == CubePhase.RESULT) {
        GameResultDialog(
            title = if (won) "آفرین! موفق شدید" else "پایان این دور",
            feedbackMessage = if (won) "همه خانه‌های تغییرنیافته را با دقت پیدا کردید." else lossReason,
            metrics = buildList {
                add(ResultMetric("سطح", selectedDifficulty.labelFa))
                add(
                    ResultMetric(
                        "خانه‌های پیداشده",
                        "${PersianUtils.toPersianDigits(round?.foundTargets?.size ?: 0)} از ${PersianUtils.toPersianDigits(round?.targetCount ?: 0)}"
                    )
                )
                if (won) {
                    add(ResultMetric("زمان پاسخ", PersianUtils.formatSeconds(completionTimeMs)))
                }
            },
            tone = if (won) ResultTone.SUCCESS else ResultTone.FAILURE,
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
