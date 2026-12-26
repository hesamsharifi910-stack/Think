package com.hesamsharifi.think.feature.games.ballandcups

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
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
import com.hesamsharifi.think.core.ui.thinkBouncePress
import com.hesamsharifi.think.core.ui.thinkErrorShake
import com.hesamsharifi.think.data.datastore.RecordKey
import com.hesamsharifi.think.data.tutorials.GameTutorialRepository
import com.hesamsharifi.think.domain.model.AppSettings
import com.hesamsharifi.think.domain.model.Difficulty
import com.hesamsharifi.think.domain.model.GameId
import com.hesamsharifi.think.domain.model.GameRecord
import com.hesamsharifi.think.ui.theme.BoardPurple
import com.hesamsharifi.think.ui.theme.BoardRed
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

private enum class BcPhase { TUTORIAL, DIFFICULTY, COUNTDOWN, REVEAL_START, SHUFFLING, PICK, REVEAL_PICK, RESULT }

@Composable
fun BallAndCupsScreen(
    container: AppContainer,
    settings: AppSettings,
    records: Map<RecordKey, GameRecord>,
    onExit: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val tutorial = remember { GameTutorialRepository.tutorialFor(GameId.BALL_AND_CUPS) }
    var selectedDifficulty by remember { mutableStateOf(settings.difficultyFor(GameId.BALL_AND_CUPS)) }
    var phase by remember {
        mutableStateOf(if (settings.hasSeenTutorial(GameId.BALL_AND_CUPS)) BcPhase.DIFFICULTY else BcPhase.TUTORIAL)
    }
    var sessionToken by remember { mutableIntStateOf(0) }
    var countdown by remember { mutableIntStateOf(3) }
    var currentSwaps by remember { mutableIntStateOf(BallAndCupsEngine.initialSwapsFor(selectedDifficulty)) }
    var consecutiveWins by remember { mutableIntStateOf(0) }
    var maxSwapStageReached by remember { mutableIntStateOf(0) }
    var round by remember { mutableStateOf(BallAndCupsEngine.generateRound(selectedDifficulty, currentSwaps)) }
    var activeSwap by remember { mutableStateOf<CupSwap?>(null) }
    val swapProgress = remember { Animatable(0f) }
    var pickedSlot by remember { mutableIntStateOf(-1) }
    var showExitConfirm by remember { mutableStateOf(false) }

    val isRunActive = phase in setOf(BcPhase.COUNTDOWN, BcPhase.REVEAL_START, BcPhase.SHUFFLING, BcPhase.PICK, BcPhase.REVEAL_PICK)

    fun resetToDifficulty() {
        sessionToken++
        activeSwap = null
        phase = BcPhase.DIFFICULTY
    }

    fun startFresh() {
        sessionToken++
        currentSwaps = BallAndCupsEngine.initialSwapsFor(selectedDifficulty)
        consecutiveWins = 0
        maxSwapStageReached = 0
        round = BallAndCupsEngine.generateRound(selectedDifficulty, currentSwaps)
        activeSwap = null
        pickedSlot = -1
        countdown = 3
        phase = BcPhase.COUNTDOWN
        scope.launch { container.preferencesRepository.setLastDifficulty(GameId.BALL_AND_CUPS, selectedDifficulty) }
    }

    LifecycleBackgroundResetEffect(active = isRunActive) { resetToDifficulty() }
    BackHandler { if (isRunActive) showExitConfirm = true else onExit() }

    LaunchedEffect(phase, sessionToken, round.ballCupId, currentSwaps) {
        val token = sessionToken
        when (phase) {
            BcPhase.COUNTDOWN -> {
                for (c in 3 downTo 1) {
                    if (token != sessionToken) return@LaunchedEffect
                    countdown = c
                    container.soundPlayer.playCountdownTick()
                    delay(700L)
                }
                if (token == sessionToken) phase = BcPhase.REVEAL_START
            }
            BcPhase.REVEAL_START -> {
                delay(1200L)
                if (token == sessionToken) phase = BcPhase.SHUFFLING
            }
            BcPhase.SHUFFLING -> {
                val dur = BallAndCupsEngine.swapDurationMs(selectedDifficulty).toInt()
                var state = round
                for (swap in round.swaps) {
                    if (token != sessionToken) return@LaunchedEffect
                    activeSwap = swap
                    swapProgress.snapTo(0f)
                    swapProgress.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(durationMillis = dur, easing = FastOutSlowInEasing)
                    )
                    if (token != sessionToken) return@LaunchedEffect
                    state = state.applySwap(swap)
                    round = state
                    activeSwap = null
                }
                if (token == sessionToken) phase = BcPhase.PICK
            }
            BcPhase.REVEAL_PICK -> {
                delay(1100L)
                if (token != sessionToken) return@LaunchedEffect
                val ballSlot = round.currentBallSlot()
                if (pickedSlot == ballSlot) {
                    consecutiveWins++
                    maxSwapStageReached = maxOf(maxSwapStageReached, currentSwaps)
                    currentSwaps = BallAndCupsEngine.nextSwapCount(currentSwaps)
                    round = BallAndCupsEngine.generateRound(selectedDifficulty, currentSwaps)
                    pickedSlot = -1
                    phase = BcPhase.REVEAL_START
                } else {
                    if (consecutiveWins > 0) {
                        scope.launch {
                            container.preferencesRepository.recordBallAndCups(
                                selectedDifficulty,
                                consecutiveWins,
                                maxSwapStageReached
                            )
                        }
                    }
                    phase = BcPhase.RESULT
                }
            }
            else -> Unit
        }
    }

    val diffRecords = remember(records) {
        Difficulty.entries.mapNotNull { d -> records[RecordKey(GameId.BALL_AND_CUPS, d)]?.let { d to it } }.toMap()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        GameTopBar(
            title = "توپ و لیوان",
            subtitle = if (phase == BcPhase.DIFFICULTY || phase == BcPhase.TUTORIAL) null else selectedDifficulty.labelFa,
            onBack = { if (isRunActive) showExitConfirm = true else onExit() }
        )

        when (phase) {
            BcPhase.TUTORIAL -> FirstTimeTutorialDialog(tutorial) {
                scope.launch { container.preferencesRepository.markTutorialSeen(GameId.BALL_AND_CUPS) }
                phase = BcPhase.DIFFICULTY
            }
            BcPhase.DIFFICULTY -> DifficultyPickerView(
                gameId = GameId.BALL_AND_CUPS,
                selectedDifficulty = selectedDifficulty,
                descriptions = mapOf(
                    Difficulty.EASY to "۳ لیوان · شروع ۵ جابه‌جایی (آرام)",
                    Difficulty.MEDIUM to "۴ لیوان · شروع ۸ جابه‌جایی (متوسط)",
                    Difficulty.HARD to "۵ لیوان · شروع ۱۲ جابه‌جایی (سریع)"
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
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                                AnimatedScoreText(
                                    text = "دورهای موفق: ${PersianUtils.toPersianDigits(consecutiveWins)}",
                                    style = MaterialTheme.typography.labelLarge,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                            Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                                AnimatedScoreText(
                                    text = "جابه‌جایی: ${PersianUtils.toPersianDigits(currentSwaps)}",
                                    style = MaterialTheme.typography.labelLarge,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(20.dp))
                        Text(
                            text = when (phase) {
                                BcPhase.REVEAL_START -> "به مکان توپ دقت کنید!"
                                BcPhase.SHUFFLING -> "چشمتان را از لیوان برندارید..."
                                BcPhase.PICK -> "توپ زیر کدام لیوان است؟"
                                BcPhase.REVEAL_PICK -> if (pickedSlot == round.currentBallSlot()) "آفرین! مرحله بعدی سخت‌تر است" else "توپ زیر لیوان دیگری بود"
                                else -> ""
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.weight(1f))

                        BoxWithConstraints(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(200.dp)
                                .thinkErrorShake(phase == BcPhase.REVEAL_PICK && pickedSlot != round.currentBallSlot())
                        ) {
                            val totalWidthPx = constraints.maxWidth.toFloat()
                            val slotWidthPx = totalWidthPx / round.cupCount
                            val cupWidthDp = (maxWidth / round.cupCount - 8.dp).coerceIn(48.dp, 88.dp)
                            val cupHeightDp = 96.dp
                            val revealBall = phase == BcPhase.REVEAL_START || phase == BcPhase.REVEAL_PICK
                            val ballCupId = round.ballCupId

                            // Render each cup strictly by its logical slot + animated swap arc
                            for (slot in 0 until round.cupCount) {
                                val cupId = round.cupAtSlot[slot]
                                val swap = activeSwap
                                val p = swapProgress.value
                                val visualSlot = when {
                                    swap != null && slot == swap.slotA -> swap.slotA + (swap.slotB - swap.slotA) * p
                                    swap != null && slot == swap.slotB -> swap.slotB + (swap.slotA - swap.slotB) * p
                                    else -> slot.toFloat()
                                }
                                val arcLift = when {
                                    swap != null && slot == swap.slotA -> -sin(p * PI).toFloat() * 58f
                                    swap != null && slot == swap.slotB -> sin(p * PI).toFloat() * 44f
                                    else -> 0f
                                }
                                val liftCup = if (revealBall && cupId == ballCupId) -90f else 0f
                                val xPx = visualSlot * slotWidthPx + (slotWidthPx / 2f)
                                val yBase = 110f

                                if (revealBall && cupId == ballCupId) {
                                    Canvas(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .offset { IntOffset((xPx - 18.dp.toPx()).roundToInt(), (yBase + 110f).roundToInt()) }
                                    ) {
                                        drawCircle(color = BoardRed, radius = size.minDimension * 0.45f)
                                    }
                                }

                                Box(
                                    modifier = Modifier
                                        .offset {
                                            IntOffset(
                                                (xPx - cupWidthDp.toPx() / 2f).roundToInt(),
                                                (yBase + arcLift + liftCup).roundToInt()
                                            )
                                        }
                                        .width(cupWidthDp)
                                        .height(cupHeightDp)
                                        .thinkBouncePress(pressedScale = 0.9f)
                                        .clickable(enabled = phase == BcPhase.PICK) {
                                            pickedSlot = slot
                                            if (slot == round.currentBallSlot()) {
                                                container.soundPlayer.playCorrect()
                                                container.haptics.vibrateCorrect()
                                            } else {
                                                container.soundPlayer.playWrong()
                                                container.haptics.vibrateError()
                                            }
                                            phase = BcPhase.REVEAL_PICK
                                        }
                                        .testTag("cup_slot_$slot"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CupGraphic(color = BoardPurple)
                                }
                            }
                        }
                        Spacer(Modifier.weight(1f))
                    }
                    if (phase == BcPhase.COUNTDOWN) CountdownOverlay(count = countdown)
                }
            }
        }
    }

    if (phase == BcPhase.RESULT) {
        GameResultDialog(
            title = "پایان بازی",
            feedbackMessage = "تمرکز روی حرکت لیوان‌ها تمرین عالی سرعت دیداری است.",
            metrics = listOf(
                ResultMetric("سطح", selectedDifficulty.labelFa),
                ResultMetric("دورهای موفق پیاپی", PersianUtils.toPersianDigits(consecutiveWins)),
                ResultMetric("بیشترین جابه‌جایی", PersianUtils.toPersianDigits(maxSwapStageReached))
            ),
            tone = if (consecutiveWins >= 2) ResultTone.SUCCESS else ResultTone.NEUTRAL,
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

@Composable
private fun CupGraphic(color: Color) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(w * 0.16f, h * 0.08f)
            lineTo(w * 0.84f, h * 0.08f)
            lineTo(w * 0.96f, h * 0.94f)
            lineTo(w * 0.04f, h * 0.94f)
            close()
        }
        drawPath(path = path, color = color)
        drawRoundRect(
            color = color.copy(alpha = 0.72f),
            topLeft = Offset(w * 0.12f, h * 0.04f),
            size = Size(w * 0.76f, h * 0.10f),
            cornerRadius = CornerRadius(12f, 12f)
        )
        drawRoundRect(
            color = Color.White.copy(alpha = 0.22f),
            topLeft = Offset(w * 0.24f, h * 0.22f),
            size = Size(w * 0.12f, h * 0.60f),
            cornerRadius = CornerRadius(8f, 8f)
        )
    }
}
