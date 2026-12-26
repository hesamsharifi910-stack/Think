package com.hesamsharifi.think.feature.games.whatchanged

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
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
import com.hesamsharifi.think.core.ui.thinkErrorShake
import com.hesamsharifi.think.data.datastore.RecordKey
import com.hesamsharifi.think.data.tutorials.GameTutorialRepository
import com.hesamsharifi.think.domain.model.AppSettings
import com.hesamsharifi.think.domain.model.Difficulty
import com.hesamsharifi.think.domain.model.GameId
import com.hesamsharifi.think.domain.model.GameRecord
import com.hesamsharifi.think.ui.theme.ThinkThemeExtras
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class WcPhase { TUTORIAL, DIFFICULTY, COUNTDOWN, VIEW, BLANK, ANSWER, FEEDBACK, RESULT }

@Composable
fun WhatsChangedScreen(
    container: AppContainer,
    settings: AppSettings,
    records: Map<RecordKey, GameRecord>,
    onExit: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val tutorial = remember { GameTutorialRepository.tutorialFor(GameId.WHATS_CHANGED) }
    var selectedDifficulty by remember { mutableStateOf(settings.difficultyFor(GameId.WHATS_CHANGED)) }
    var phase by remember {
        mutableStateOf(if (settings.hasSeenTutorial(GameId.WHATS_CHANGED)) WcPhase.DIFFICULTY else WcPhase.TUTORIAL)
    }
    var sessionToken by remember { mutableIntStateOf(0) }
    var countdown by remember { mutableIntStateOf(3) }
    var questionIndex by remember { mutableIntStateOf(0) }
    var score by remember { mutableIntStateOf(0) }
    var question by remember { mutableStateOf(WhatsChangedEngine.generateQuestion(selectedDifficulty)) }
    var tappedCell by remember { mutableStateOf<Int?>(null) }
    var showExitConfirm by remember { mutableStateOf(false) }

    val isRunActive = phase in setOf(WcPhase.COUNTDOWN, WcPhase.VIEW, WcPhase.BLANK, WcPhase.ANSWER, WcPhase.FEEDBACK)

    fun resetToDifficulty() {
        sessionToken++
        phase = WcPhase.DIFFICULTY
    }

    fun startFresh() {
        sessionToken++
        questionIndex = 0
        score = 0
        tappedCell = null
        question = WhatsChangedEngine.generateQuestion(selectedDifficulty)
        countdown = 3
        phase = WcPhase.COUNTDOWN
        scope.launch { container.preferencesRepository.setLastDifficulty(GameId.WHATS_CHANGED, selectedDifficulty) }
    }

    LifecycleBackgroundResetEffect(active = isRunActive) { resetToDifficulty() }
    BackHandler { if (isRunActive) showExitConfirm = true else onExit() }

    LaunchedEffect(phase, sessionToken, questionIndex) {
        val token = sessionToken
        when (phase) {
            WcPhase.COUNTDOWN -> {
                for (c in 3 downTo 1) {
                    if (token != sessionToken) return@LaunchedEffect
                    countdown = c
                    container.soundPlayer.playCountdownTick()
                    delay(700L)
                }
                if (token == sessionToken) phase = WcPhase.VIEW
            }
            WcPhase.VIEW -> {
                delay(WhatsChangedEngine.viewDurationMs(selectedDifficulty))
                if (token == sessionToken) phase = WcPhase.BLANK
            }
            WcPhase.BLANK -> {
                delay(WhatsChangedEngine.BLANK_MS)
                if (token == sessionToken) phase = WcPhase.ANSWER
            }
            WcPhase.FEEDBACK -> {
                delay(750L)
                if (token != sessionToken) return@LaunchedEffect
                if (questionIndex + 1 >= WhatsChangedEngine.TOTAL_QUESTIONS) {
                    container.soundPlayer.playFinish()
                    scope.launch {
                        container.preferencesRepository.recordBestScore(GameId.WHATS_CHANGED, selectedDifficulty, score)
                    }
                    phase = WcPhase.RESULT
                } else {
                    questionIndex++
                    tappedCell = null
                    question = WhatsChangedEngine.generateQuestion(selectedDifficulty)
                    phase = WcPhase.VIEW
                }
            }
            else -> Unit
        }
    }

    val diffRecords = remember(records) {
        Difficulty.entries.mapNotNull { d -> records[RecordKey(GameId.WHATS_CHANGED, d)]?.let { d to it } }.toMap()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        GameTopBar(
            title = "چه چیز عوض شد؟",
            subtitle = if (phase == WcPhase.DIFFICULTY || phase == WcPhase.TUTORIAL) null else selectedDifficulty.labelFa,
            onBack = { if (isRunActive) showExitConfirm = true else onExit() }
        )

        when (phase) {
            WcPhase.TUTORIAL -> FirstTimeTutorialDialog(tutorial) {
                scope.launch { container.preferencesRepository.markTutorialSeen(GameId.WHATS_CHANGED) }
                phase = WcPhase.DIFFICULTY
            }
            WcPhase.DIFFICULTY -> DifficultyPickerView(
                gameId = GameId.WHATS_CHANGED,
                selectedDifficulty = selectedDifficulty,
                descriptions = mapOf(
                    Difficulty.EASY to "۴ شکل · نمایش ۴ ثانیه",
                    Difficulty.MEDIUM to "۷ شکل · نمایش ۳ ثانیه",
                    Difficulty.HARD to "۱۰ شکل · نمایش ۲ ثانیه"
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
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                                AnimatedScoreText(
                                    text = "سؤال ${PersianUtils.toPersianDigits(questionIndex + 1)} از ۱۰",
                                    style = MaterialTheme.typography.labelLarge,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                            Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                                AnimatedScoreText(
                                    text = "درست: ${PersianUtils.toPersianDigits(score)}",
                                    style = MaterialTheme.typography.labelLarge,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        AnimatedScoreText(
                            text = when (phase) {
                                WcPhase.VIEW -> "شکل‌ها را به خاطر بسپارید..."
                                WcPhase.BLANK -> "…"
                                WcPhase.ANSWER -> "کدام شکل تغییر کرد؟ آن را لمس کنید"
                                WcPhase.FEEDBACK -> if (tappedCell == question.changedCell) "درست!" else "شکل تغییرکرده مشخص شد"
                                else -> ""
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.height(18.dp))

                        val shownMap = when (phase) {
                            WcPhase.VIEW -> question.original
                            WcPhase.BLANK -> emptyMap()
                            else -> question.altered
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            for (r in 0 until WhatsChangedEngine.GRID_SIZE) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    for (c in 0 until WhatsChangedEngine.GRID_SIZE) {
                                        val idx = r * WhatsChangedEngine.GRID_SIZE + c
                                        val glyph = shownMap[idx]
                                        val isTarget = phase == WcPhase.FEEDBACK && idx == question.changedCell
                                        val isWrongTap = phase == WcPhase.FEEDBACK && tappedCell == idx && idx != question.changedCell
                                        val borderColor = when {
                                            isTarget -> ThinkThemeExtras.colors.success
                                            isWrongTap -> MaterialTheme.colorScheme.error
                                            else -> MaterialTheme.colorScheme.outlineVariant
                                        }
                                        val cellScale by animateFloatAsState(
                                            targetValue = if (isTarget) 1.08f else 1f,
                                            animationSpec = ThinkMotion.bouncySpring(dampingRatio = 0.5f),
                                            label = "wc_cell_scale"
                                        )
                                        Card(
                                            modifier = Modifier
                                                .weight(1f)
                                                .aspectRatio(1f)
                                                .graphicsLayer {
                                                    scaleX = cellScale
                                                    scaleY = cellScale
                                                }
                                                .thinkBouncePress(pressedScale = 0.89f)
                                                .thinkErrorShake(isWrongTap)
                                                .clickable(enabled = phase == WcPhase.ANSWER) {
                                                    tappedCell = idx
                                                    if (idx == question.changedCell) {
                                                        score++
                                                        container.soundPlayer.playCorrect()
                                                        container.haptics.vibrateCorrect()
                                                    } else {
                                                        container.soundPlayer.playWrong()
                                                        container.haptics.vibrateError()
                                                    }
                                                    phase = WcPhase.FEEDBACK
                                                }
                                                .testTag("wc_cell_$idx"),
                                            shape = RoundedCornerShape(14.dp),
                                            colors = CardDefaults.cardColors(
                                                containerColor = when {
                                                    isTarget -> ThinkThemeExtras.colors.successContainer
                                                    isWrongTap -> MaterialTheme.colorScheme.errorContainer
                                                    else -> MaterialTheme.colorScheme.surface
                                                }
                                            ),
                                            border = BorderStroke(if (isTarget || isWrongTap) 2.5.dp else 1.dp, borderColor)
                                        ) {
                                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                                if (glyph != null) {
                                                    GlyphCanvas(glyph = glyph, modifier = Modifier.size(40.dp))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    if (phase == WcPhase.COUNTDOWN) CountdownOverlay(count = countdown)
                }
            }
        }
    }

    if (phase == WcPhase.RESULT) {
        GameResultDialog(
            title = "پایان ۱۰ سؤال",
            feedbackMessage = "دقت شما در کشف تغییرات بصری ثبت شد.",
            metrics = listOf(
                ResultMetric("سطح", selectedDifficulty.labelFa),
                ResultMetric("پاسخ درست", "${PersianUtils.toPersianDigits(score)} از ۱۰")
            ),
            tone = if (score >= 6) ResultTone.SUCCESS else ResultTone.NEUTRAL,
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
private fun GlyphCanvas(glyph: BoardGlyph, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val color = Color(glyph.color.hex)
        val cx = size.width / 2f
        val cy = size.height / 2f
        val r = size.minDimension * 0.36f
        rotate(degrees = glyph.orientation.degrees, pivot = Offset(cx, cy)) {
            when (glyph.shape) {
                ShapeKind.CIRCLE -> drawCircle(color = color, radius = r, center = Offset(cx, cy))
                ShapeKind.SQUARE -> drawRect(
                    color = color,
                    topLeft = Offset(cx - r * 0.85f, cy - r * 0.85f),
                    size = Size(r * 1.7f, r * 1.7f)
                )
                ShapeKind.TRIANGLE -> {
                    val path = Path().apply {
                        moveTo(cx, cy - r)
                        lineTo(cx + r, cy + r * 0.85f)
                        lineTo(cx - r, cy + r * 0.85f)
                        close()
                    }
                    drawPath(path, color = color)
                }
                ShapeKind.DIAMOND -> {
                    val path = Path().apply {
                        moveTo(cx, cy - r)
                        lineTo(cx + r * 0.85f, cy)
                        lineTo(cx, cy + r)
                        lineTo(cx - r * 0.85f, cy)
                        close()
                    }
                    drawPath(path, color = color)
                }
            }
        }
    }
}
