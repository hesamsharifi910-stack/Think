package com.hesamsharifi.think.feature.games.whereobjects

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.filled.Cake
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.LocalFlorist
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Watch
import androidx.compose.material.icons.filled.WbSunny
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

private enum class WoPhase { TUTORIAL, DIFFICULTY, COUNTDOWN, VIEW, ASK, FEEDBACK, RESULT }

private fun MemoryObject.iconVector(): ImageVector = when (this) {
    MemoryObject.KEY -> Icons.Default.Key
    MemoryObject.STAR -> Icons.Default.Star
    MemoryObject.HEART -> Icons.Default.Favorite
    MemoryObject.MUSIC -> Icons.Default.MusicNote
    MemoryObject.CAMERA -> Icons.Default.CameraAlt
    MemoryObject.FLOWER -> Icons.Default.LocalFlorist
    MemoryObject.PLANE -> Icons.Default.Flight
    MemoryObject.BOOK -> Icons.Default.MenuBook
    MemoryObject.WATCH -> Icons.Default.Watch
    MemoryObject.CAKE -> Icons.Default.Cake
    MemoryObject.LOCK -> Icons.Default.Lock
    MemoryObject.SUN -> Icons.Default.WbSunny
}

@Composable
fun WhereObjectsScreen(
    container: AppContainer,
    settings: AppSettings,
    records: Map<RecordKey, GameRecord>,
    onExit: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val tutorial = remember { GameTutorialRepository.tutorialFor(GameId.WHERE_ARE_OBJECTS) }
    var selectedDifficulty by remember { mutableStateOf(settings.difficultyFor(GameId.WHERE_ARE_OBJECTS)) }
    var phase by remember {
        mutableStateOf(if (settings.hasSeenTutorial(GameId.WHERE_ARE_OBJECTS)) WoPhase.DIFFICULTY else WoPhase.TUTORIAL)
    }
    var sessionToken by remember { mutableIntStateOf(0) }
    var countdown by remember { mutableIntStateOf(3) }
    var round by remember { mutableStateOf(WhereObjectsEngine.generateRound(selectedDifficulty)) }
    var feedbackTargetCell by remember { mutableStateOf<Int?>(null) }
    var feedbackTappedCell by remember { mutableStateOf<Int?>(null) }
    var pendingNextRound by remember { mutableStateOf<WhereObjectsRound?>(null) }
    var feedbackObj by remember { mutableStateOf<MemoryObject?>(null) }
    var showExitConfirm by remember { mutableStateOf(false) }

    val isRunActive = phase in setOf(WoPhase.COUNTDOWN, WoPhase.VIEW, WoPhase.ASK, WoPhase.FEEDBACK)

    fun resetToDifficulty() {
        sessionToken++
        phase = WoPhase.DIFFICULTY
    }

    fun startFresh() {
        sessionToken++
        round = WhereObjectsEngine.generateRound(selectedDifficulty)
        feedbackTargetCell = null
        feedbackTappedCell = null
        pendingNextRound = null
        countdown = 3
        phase = WoPhase.COUNTDOWN
        scope.launch { container.preferencesRepository.setLastDifficulty(GameId.WHERE_ARE_OBJECTS, selectedDifficulty) }
    }

    LifecycleBackgroundResetEffect(active = isRunActive) { resetToDifficulty() }
    BackHandler { if (isRunActive) showExitConfirm = true else onExit() }

    LaunchedEffect(phase, sessionToken) {
        val token = sessionToken
        when (phase) {
            WoPhase.COUNTDOWN -> {
                for (c in 3 downTo 1) {
                    if (token != sessionToken) return@LaunchedEffect
                    countdown = c
                    container.soundPlayer.playCountdownTick()
                    delay(700L)
                }
                if (token == sessionToken) phase = WoPhase.VIEW
            }
            WoPhase.VIEW -> {
                delay(WhereObjectsEngine.viewDurationMs(selectedDifficulty))
                if (token == sessionToken) phase = WoPhase.ASK
            }
            WoPhase.FEEDBACK -> {
                delay(800L)
                if (token != sessionToken) return@LaunchedEffect
                val next = pendingNextRound ?: round
                round = next
                feedbackTargetCell = null
                feedbackTappedCell = null
                feedbackObj = null
                if (next.isFinished) {
                    container.soundPlayer.playFinish()
                    scope.launch {
                        container.preferencesRepository.recordBestScore(
                            GameId.WHERE_ARE_OBJECTS,
                            selectedDifficulty,
                            next.correctCount
                        )
                    }
                    phase = WoPhase.RESULT
                } else {
                    phase = WoPhase.ASK
                }
            }
            else -> Unit
        }
    }

    val diffRecords = remember(records) {
        Difficulty.entries.mapNotNull { d -> records[RecordKey(GameId.WHERE_ARE_OBJECTS, d)]?.let { d to it } }.toMap()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        GameTopBar(
            title = "اشیا کجایند؟",
            subtitle = if (phase == WoPhase.DIFFICULTY || phase == WoPhase.TUTORIAL) null else selectedDifficulty.labelFa,
            onBack = { if (isRunActive) showExitConfirm = true else onExit() }
        )

        when (phase) {
            WoPhase.TUTORIAL -> FirstTimeTutorialDialog(tutorial) {
                scope.launch { container.preferencesRepository.markTutorialSeen(GameId.WHERE_ARE_OBJECTS) }
                phase = WoPhase.DIFFICULTY
            }
            WoPhase.DIFFICULTY -> DifficultyPickerView(
                gameId = GameId.WHERE_ARE_OBJECTS,
                selectedDifficulty = selectedDifficulty,
                descriptions = mapOf(
                    Difficulty.EASY to "۴ شیء · نمایش ۵ ثانیه",
                    Difficulty.MEDIUM to "۶ شیء · نمایش ۴ ثانیه",
                    Difficulty.HARD to "۸ شیء · نمایش ۳ ثانیه"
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
                                    text = "پرسش ${PersianUtils.toPersianDigits((round.queryIndex + 1).coerceAtMost(round.totalQueries))} از ${PersianUtils.toPersianDigits(round.totalQueries)}",
                                    style = MaterialTheme.typography.labelLarge,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                            Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                                AnimatedScoreText(
                                    text = "درست: ${PersianUtils.toPersianDigits(round.correctCount)}",
                                    style = MaterialTheme.typography.labelLarge,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            val prompt = when (phase) {
                                WoPhase.VIEW -> "مکان همه اشیا را به خاطر بسپارید!"
                                WoPhase.ASK -> "${round.currentQuery?.labelFa.orEmpty()} کجا بود؟"
                                WoPhase.FEEDBACK -> if (feedbackTappedCell == feedbackTargetCell) "درست!" else "مکان اصلی ${feedbackObj?.labelFa.orEmpty()} نشان داده شد"
                                else -> ""
                            }
                            AnimatedScoreText(
                                text = prompt,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                            )
                        }
                        Spacer(Modifier.height(18.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            for (r in 0 until WhereObjectsEngine.GRID_SIZE) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    for (c in 0 until WhereObjectsEngine.GRID_SIZE) {
                                        val idx = r * WhereObjectsEngine.GRID_SIZE + c
                                        val placed = round.placements[idx]
                                        val isCorrectCell = phase == WoPhase.FEEDBACK && idx == feedbackTargetCell
                                        val isWrongCell = phase == WoPhase.FEEDBACK && idx == feedbackTappedCell && idx != feedbackTargetCell
                                        val cellScale by animateFloatAsState(
                                            targetValue = if (isCorrectCell) 1.09f else 1f,
                                            animationSpec = ThinkMotion.bouncySpring(dampingRatio = 0.5f),
                                            label = "wo_cell_scale"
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
                                                .thinkErrorShake(isWrongCell)
                                                .clickable(enabled = phase == WoPhase.ASK) {
                                                    val q = round.currentQuery ?: return@clickable
                                                    val (ok, next) = WhereObjectsEngine.answer(round, idx)
                                                    feedbackObj = q
                                                    feedbackTargetCell = round.cellOf(q)
                                                    feedbackTappedCell = idx
                                                    pendingNextRound = next
                                                    if (ok) {
                                                        container.soundPlayer.playCorrect()
                                                        container.haptics.vibrateCorrect()
                                                    } else {
                                                        container.soundPlayer.playWrong()
                                                        container.haptics.vibrateError()
                                                    }
                                                    phase = WoPhase.FEEDBACK
                                                }
                                                .testTag("wo_cell_$idx"),
                                            shape = RoundedCornerShape(14.dp),
                                            colors = CardDefaults.cardColors(
                                                containerColor = when {
                                                    isCorrectCell -> ThinkThemeExtras.colors.successContainer
                                                    isWrongCell -> MaterialTheme.colorScheme.errorContainer
                                                    else -> MaterialTheme.colorScheme.surface
                                                }
                                            ),
                                            border = BorderStroke(
                                                width = if (isCorrectCell || isWrongCell) 2.5.dp else 1.dp,
                                                color = when {
                                                    isCorrectCell -> ThinkThemeExtras.colors.success
                                                    isWrongCell -> MaterialTheme.colorScheme.error
                                                    else -> MaterialTheme.colorScheme.outlineVariant
                                                }
                                            )
                                        ) {
                                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                                when {
                                                    phase == WoPhase.VIEW && placed != null -> {
                                                        Icon(
                                                            imageVector = placed.iconVector(),
                                                            contentDescription = placed.labelFa,
                                                            modifier = Modifier.size(34.dp),
                                                            tint = MaterialTheme.colorScheme.onSurface
                                                        )
                                                    }
                                                    isCorrectCell && feedbackObj != null -> {
                                                        Icon(
                                                            imageVector = feedbackObj!!.iconVector(),
                                                            contentDescription = feedbackObj!!.labelFa,
                                                            modifier = Modifier.size(34.dp),
                                                            tint = ThinkThemeExtras.colors.success
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    if (phase == WoPhase.COUNTDOWN) CountdownOverlay(count = countdown)
                }
            }
        }
    }

    if (phase == WoPhase.RESULT) {
        GameResultDialog(
            title = "پایان پرسش‌ها",
            feedbackMessage = "حافظه مکانی شما برای تمام اشیا سنجیده شد.",
            metrics = listOf(
                ResultMetric("سطح", selectedDifficulty.labelFa),
                ResultMetric("پاسخ درست", "${PersianUtils.toPersianDigits(round.correctCount)} از ${PersianUtils.toPersianDigits(round.totalQueries)}")
            ),
            tone = if (round.correctCount >= round.totalQueries / 2) ResultTone.SUCCESS else ResultTone.NEUTRAL,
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
