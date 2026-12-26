package com.hesamsharifi.think.feature.games.pairs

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Anchor
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Cake
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.LocalFlorist
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.hesamsharifi.think.ui.theme.ThinkThemeExtras
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class PairsPhase { TUTORIAL, DIFFICULTY, COUNTDOWN, PLAYING, RESULT }

private val PairIcons: List<ImageVector> = listOf(
    Icons.Default.Star, Icons.Default.Favorite, Icons.Default.Key, Icons.Default.Eco,
    Icons.Default.Flight, Icons.Default.MusicNote, Icons.Default.Pets, Icons.Default.Cake,
    Icons.Default.Diamond, Icons.Default.AcUnit, Icons.Default.Anchor, Icons.Default.CameraAlt,
    Icons.Default.Headphones, Icons.Default.LocalFlorist, Icons.Default.AutoAwesome
)

@Composable
fun PairsScreen(
    container: AppContainer,
    settings: AppSettings,
    records: Map<RecordKey, GameRecord>,
    onExit: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val tutorial = remember { GameTutorialRepository.tutorialFor(GameId.PAIRS) }
    var selectedDifficulty by remember { mutableStateOf(settings.difficultyFor(GameId.PAIRS)) }
    var phase by remember {
        mutableStateOf(if (settings.hasSeenTutorial(GameId.PAIRS)) PairsPhase.DIFFICULTY else PairsPhase.TUTORIAL)
    }
    var sessionToken by remember { mutableIntStateOf(0) }
    var countdown by remember { mutableIntStateOf(3) }
    var state by remember { mutableStateOf(PairsEngine.generateBoard(selectedDifficulty)) }
    var elapsedMs by remember { mutableLongStateOf(0L) }
    var showExitConfirm by remember { mutableStateOf(false) }

    val isRunActive = phase == PairsPhase.COUNTDOWN || phase == PairsPhase.PLAYING

    fun resetToDifficulty() {
        sessionToken++
        phase = PairsPhase.DIFFICULTY
    }

    fun startFresh() {
        sessionToken++
        state = PairsEngine.generateBoard(selectedDifficulty)
        elapsedMs = 0L
        countdown = 3
        phase = PairsPhase.COUNTDOWN
        scope.launch { container.preferencesRepository.setLastDifficulty(GameId.PAIRS, selectedDifficulty) }
    }

    LifecycleBackgroundResetEffect(active = isRunActive) { resetToDifficulty() }
    BackHandler { if (isRunActive) showExitConfirm = true else onExit() }

    LaunchedEffect(phase, sessionToken) {
        val token = sessionToken
        when (phase) {
            PairsPhase.COUNTDOWN -> {
                for (c in 3 downTo 1) {
                    if (token != sessionToken) return@LaunchedEffect
                    countdown = c
                    container.soundPlayer.playCountdownTick()
                    delay(700L)
                }
                if (token == sessionToken) phase = PairsPhase.PLAYING
            }
            PairsPhase.PLAYING -> {
                val start = container.clock.elapsedRealtimeMs()
                while (token == sessionToken && phase == PairsPhase.PLAYING) {
                    elapsedMs = (container.clock.elapsedRealtimeMs() - start).coerceAtLeast(0L)
                    delay(100L)
                }
            }
            else -> Unit
        }
    }

    LaunchedEffect(state.isLockedForMismatch, sessionToken) {
        if (state.isLockedForMismatch) {
            val token = sessionToken
            delay(PairsEngine.MISMATCH_HOLD_MS)
            if (token == sessionToken) {
                state = PairsEngine.clearMismatch(state)
            }
        }
    }

    val diffRecords = remember(records) {
        Difficulty.entries.mapNotNull { d -> records[RecordKey(GameId.PAIRS, d)]?.let { d to it } }.toMap()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        GameTopBar(
            title = "جفت‌ها",
            subtitle = if (phase == PairsPhase.DIFFICULTY || phase == PairsPhase.TUTORIAL) null else selectedDifficulty.labelFa,
            onBack = { if (isRunActive) showExitConfirm = true else onExit() }
        )

        when (phase) {
            PairsPhase.TUTORIAL -> FirstTimeTutorialDialog(tutorial) {
                scope.launch { container.preferencesRepository.markTutorialSeen(GameId.PAIRS) }
                phase = PairsPhase.DIFFICULTY
            }
            PairsPhase.DIFFICULTY -> DifficultyPickerView(
                gameId = GameId.PAIRS,
                selectedDifficulty = selectedDifficulty,
                descriptions = mapOf(
                    Difficulty.EASY to "۴×۳ · ۱۲ کارت (۶ جفت)",
                    Difficulty.MEDIUM to "۴×۴ · ۱۶ کارت (۸ جفت)",
                    Difficulty.HARD to "۵×۶ · ۳۰ کارت (۱۵ جفت)"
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
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                                Text(
                                    text = "زمان: ${PersianUtils.formatSeconds(elapsedMs, showDecimal = false)}",
                                    style = MaterialTheme.typography.labelLarge,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                            Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                                AnimatedScoreText(
                                    text = "حرکت: ${PersianUtils.toPersianDigits(state.moves)}",
                                    style = MaterialTheme.typography.labelLarge,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                            Surface(shape = RoundedCornerShape(10.dp), color = ThinkThemeExtras.colors.successContainer) {
                                AnimatedScoreText(
                                    text = "${PersianUtils.toPersianDigits(state.matchedPairs)}/${PersianUtils.toPersianDigits(state.config.totalPairs)}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = ThinkThemeExtras.colors.success,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                        val spacing = if (state.config.cols >= 5) 6.dp else 10.dp
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(spacing)
                        ) {
                            for (r in 0 until state.config.rows) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(spacing)
                                ) {
                                    for (c in 0 until state.config.cols) {
                                        val card = state.cards[r * state.config.cols + c]
                                        val bg by animateColorAsState(
                                            targetValue = when {
                                                card.isMatched -> ThinkThemeExtras.colors.successContainer
                                                card.isFaceUp -> MaterialTheme.colorScheme.surface
                                                else -> MaterialTheme.colorScheme.primaryContainer
                                            },
                                            label = "pair_bg"
                                        )
                                        val revealed = card.isFaceUp || card.isMatched
                                        val flipRot by animateFloatAsState(
                                            targetValue = if (revealed) 0f else 180f,
                                            animationSpec = ThinkMotion.snappySpring(),
                                            label = "pair_flip"
                                        )
                                        val matchScale by animateFloatAsState(
                                            targetValue = if (card.isMatched) 0.94f else if (card.isFaceUp) 1.04f else 1f,
                                            animationSpec = ThinkMotion.bouncySpring(dampingRatio = 0.5f),
                                            label = "pair_scale"
                                        )
                                        Card(
                                            modifier = Modifier
                                                .weight(1f)
                                                .aspectRatio(if (state.config.rows >= 6) 0.92f else 0.95f)
                                                .graphicsLayer {
                                                    rotationY = flipRot
                                                    scaleX = matchScale
                                                    scaleY = matchScale
                                                    cameraDistance = 12f * density
                                                }
                                                .thinkBouncePress(pressedScale = 0.9f)
                                                .clickable(enabled = phase == PairsPhase.PLAYING && !card.isMatched && !card.isFaceUp && !state.isLockedForMismatch) {
                                                    when (val outcome = PairsEngine.onCardTap(state, card.id)) {
                                                        PairsTapOutcome.Ignored -> Unit
                                                        is PairsTapOutcome.FirstRevealed -> {
                                                            state = outcome.updated
                                                            container.soundPlayer.playTap()
                                                        }
                                                        is PairsTapOutcome.Matched -> {
                                                            state = outcome.updated
                                                            container.soundPlayer.playCorrect()
                                                            container.haptics.vibrateCorrect()
                                                            if (outcome.gameComplete) {
                                                                val finalTime = elapsedMs.coerceAtLeast(100L)
                                                                container.soundPlayer.playFinish()
                                                                scope.launch {
                                                                    container.preferencesRepository.recordPairsResult(
                                                                        selectedDifficulty,
                                                                        finalTime,
                                                                        outcome.updated.moves
                                                                    )
                                                                }
                                                                phase = PairsPhase.RESULT
                                                            }
                                                        }
                                                        is PairsTapOutcome.Mismatched -> {
                                                            state = outcome.updated
                                                            container.soundPlayer.playWrong()
                                                            container.haptics.vibrateLight()
                                                        }
                                                    }
                                                }
                                                .testTag("pair_card_${card.id}"),
                                            shape = RoundedCornerShape(12.dp),
                                            colors = CardDefaults.cardColors(containerColor = bg),
                                            border = BorderStroke(
                                                width = if (card.isMatched || card.isFaceUp) 1.5.dp else 1.dp,
                                                color = if (card.isMatched) ThinkThemeExtras.colors.success
                                                else MaterialTheme.colorScheme.outlineVariant
                                            )
                                        ) {
                                            Box(
                                                Modifier
                                                    .fillMaxSize()
                                                    .graphicsLayer {
                                                        // Keep back face glyph upright when rotated 180 degrees
                                                        if (flipRot > 90f) rotationY = 180f
                                                    },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                if (flipRot <= 90f) {
                                                    Icon(
                                                        imageVector = PairIcons[card.symbolId % PairIcons.size],
                                                        contentDescription = null,
                                                        modifier = Modifier.size(if (state.config.cols >= 5) 24.dp else 30.dp),
                                                        tint = if (card.isMatched) ThinkThemeExtras.colors.success
                                                        else MaterialTheme.colorScheme.onSurface
                                                    )
                                                } else {
                                                    Text(
                                                        text = "؟",
                                                        style = MaterialTheme.typography.titleMedium,
                                                        fontWeight = FontWeight.Bold,
                                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    if (phase == PairsPhase.COUNTDOWN) CountdownOverlay(count = countdown)
                }
            }
        }
    }

    if (phase == PairsPhase.RESULT) {
        GameResultDialog(
            title = "همه جفت‌ها پیدا شدند!",
            feedbackMessage = "عملکرد عالی در به‌خاطرسپردن موقعیت کارت‌ها.",
            metrics = listOf(
                ResultMetric("سطح", selectedDifficulty.labelFa),
                ResultMetric("زمان", PersianUtils.formatSeconds(elapsedMs)),
                ResultMetric("تعداد حرکت", PersianUtils.toPersianDigits(state.moves))
            ),
            tone = ResultTone.SUCCESS,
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
