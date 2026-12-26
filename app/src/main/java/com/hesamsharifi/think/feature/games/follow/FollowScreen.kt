package com.hesamsharifi.think.feature.games.follow

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.hesamsharifi.think.core.common.AppContainer
import com.hesamsharifi.think.core.common.RandomSource
import com.hesamsharifi.think.core.ui.CountdownOverlay
import com.hesamsharifi.think.core.ui.DifficultyPickerView
import com.hesamsharifi.think.core.ui.ExitConfirmDialog
import com.hesamsharifi.think.core.ui.FirstTimeTutorialDialog
import com.hesamsharifi.think.core.ui.FollowShapePickerView
import com.hesamsharifi.think.core.ui.GameTopBar
import com.hesamsharifi.think.core.ui.KeepScreenOnEffect
import com.hesamsharifi.think.core.ui.LifecycleBackgroundResetEffect
import com.hesamsharifi.think.core.ui.thinkBouncePress
import com.hesamsharifi.think.data.datastore.RecordKey
import com.hesamsharifi.think.data.tutorials.GameTutorialRepository
import com.hesamsharifi.think.domain.model.AppSettings
import com.hesamsharifi.think.domain.model.Difficulty
import com.hesamsharifi.think.domain.model.FollowShape
import com.hesamsharifi.think.domain.model.GameId
import com.hesamsharifi.think.domain.model.GameRecord
import com.hesamsharifi.think.ui.theme.FollowCanvasBg
import com.hesamsharifi.think.ui.theme.FollowDiagonalLine
import com.hesamsharifi.think.ui.theme.FollowDotRed
import com.hesamsharifi.think.ui.theme.FollowPolygonOutline
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class FollowPhase {
    TUTORIAL, DIFFICULTY, SHAPE, COUNTDOWN, RUNNING, PAUSED
}

@Composable
fun FollowScreen(
    container: AppContainer,
    settings: AppSettings,
    records: Map<RecordKey, GameRecord>,
    onExit: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val tutorial = remember { GameTutorialRepository.tutorialFor(GameId.FOLLOW) }
    var selectedDifficulty by remember { mutableStateOf(settings.difficultyFor(GameId.FOLLOW)) }
    var selectedShape by remember {
        mutableStateOf(FollowShape.fromId(settings.lastFollowShape.id, selectedDifficulty))
    }
    var phase by remember {
        mutableStateOf(if (settings.hasSeenTutorial(GameId.FOLLOW)) FollowPhase.DIFFICULTY else FollowPhase.TUTORIAL)
    }
    var sessionToken by remember { mutableIntStateOf(0) }
    var countdown by remember { mutableIntStateOf(3) }
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    val graph = remember(selectedShape) { FollowGraph.buildNormalized(selectedShape) }
    var walker by remember(selectedShape) { mutableStateOf(FollowWalker.initial(graph, RandomSource.Default)) }
    var showExitConfirm by remember { mutableStateOf(false) }

    val isRunActive = phase in setOf(FollowPhase.COUNTDOWN, FollowPhase.RUNNING, FollowPhase.PAUSED)

    // Keep display awake strictly while Follow is actively running (NOT paused, NOT home/other screens)
    KeepScreenOnEffect(enabled = phase == FollowPhase.RUNNING)

    fun startFollow() {
        sessionToken++
        walker = FollowWalker.initial(graph, RandomSource.Default)
        countdown = 3
        phase = FollowPhase.COUNTDOWN
        scope.launch {
            container.preferencesRepository.setLastFollowSelection(selectedDifficulty, selectedShape)
        }
    }

    // Backgrounding cancels active round and resets to pre-countdown state (distinct from manual Pause)
    LifecycleBackgroundResetEffect(active = isRunActive) {
        sessionToken++
        walker = FollowWalker.initial(graph, RandomSource.Default)
        phase = FollowPhase.SHAPE
    }

    BackHandler {
        if (isRunActive) showExitConfirm = true else onExit()
    }

    LaunchedEffect(phase, sessionToken) {
        val token = sessionToken
        when (phase) {
            FollowPhase.COUNTDOWN -> {
                for (c in 3 downTo 1) {
                    if (token != sessionToken) return@LaunchedEffect
                    countdown = c
                    delay(700L)
                }
                if (token == sessionToken) phase = FollowPhase.RUNNING
            }
            FollowPhase.RUNNING -> {
                var lastFrameNanos = 0L
                val speedPxPerSec = with(density) { FollowGraph.speedDpPerSec(selectedDifficulty).dp.toPx() }
                while (token == sessionToken && phase == FollowPhase.RUNNING) {
                    val nowNanos = withFrameNanos { it }
                    if (lastFrameNanos != 0L && canvasSize.width > 0 && canvasSize.height > 0) {
                        val dtSec = ((nowNanos - lastFrameNanos) / 1_000_000_000.0).toFloat().coerceIn(0f, 0.05f)
                        val radiusPx = (minOf(canvasSize.width, canvasSize.height) * 0.42f).coerceAtLeast(1f)
                        val distGraphUnits = (speedPxPerSec * dtSec) / radiusPx
                        walker = walker.advance(graph, distGraphUnits, RandomSource.Default)
                    }
                    lastFrameNanos = nowNanos
                }
            }
            else -> Unit
        }
    }

    val diffRecords = remember(records) {
        Difficulty.entries.mapNotNull { d -> records[RecordKey(GameId.FOLLOW, d)]?.let { d to it } }.toMap()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                if (phase in setOf(FollowPhase.RUNNING, FollowPhase.PAUSED, FollowPhase.COUNTDOWN))
                    FollowCanvasBg
                else MaterialTheme.colorScheme.background
            )
    ) {
        if (phase in setOf(FollowPhase.TUTORIAL, FollowPhase.DIFFICULTY, FollowPhase.SHAPE)) {
            GameTopBar(
                title = "دنبال‌کردن",
                onBack = {
                    if (phase == FollowPhase.SHAPE) phase = FollowPhase.DIFFICULTY else onExit()
                }
            )
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Button(
                    onClick = { if (isRunActive) showExitConfirm = true else onExit() },
                    modifier = Modifier
                        .thinkBouncePress(pressedScale = 0.92f)
                        .testTag("follow_back_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("خروج")
                }
                Text(
                    text = selectedShape.labelFa,
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White.copy(alpha = 0.85f)
                )
                Button(
                    onClick = {
                        phase = when (phase) {
                            FollowPhase.RUNNING -> FollowPhase.PAUSED
                            FollowPhase.PAUSED -> FollowPhase.RUNNING
                            else -> phase
                        }
                    },
                    enabled = phase == FollowPhase.RUNNING || phase == FollowPhase.PAUSED,
                    modifier = Modifier
                        .thinkBouncePress(pressedScale = 0.92f)
                        .testTag("follow_pause_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(
                        imageVector = if (phase == FollowPhase.PAUSED) Icons.Default.PlayArrow else Icons.Default.Pause,
                        contentDescription = if (phase == FollowPhase.PAUSED) "ادامه" else "توقف"
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(if (phase == FollowPhase.PAUSED) "ادامه" else "توقف")
                }
            }
        }

        when (phase) {
            FollowPhase.TUTORIAL -> {
                FirstTimeTutorialDialog(tutorial = tutorial) {
                    scope.launch { container.preferencesRepository.markTutorialSeen(GameId.FOLLOW) }
                    phase = FollowPhase.DIFFICULTY
                }
            }
            FollowPhase.DIFFICULTY -> {
                DifficultyPickerView(
                    gameId = GameId.FOLLOW,
                    selectedDifficulty = selectedDifficulty,
                    descriptions = mapOf(
                        Difficulty.EASY to "مثلث، مربع، مستطیل · سرعت خیلی سریع",
                        Difficulty.MEDIUM to "لوزی، پنج‌ضلعی، شش‌ضلعی · سرعت فوق‌سریع",
                        Difficulty.HARD to "هفت‌ضلعی، هشت‌ضلعی، ده‌ضلعی · حداکثر سرعت"
                    ),
                    recordsByDifficulty = diffRecords,
                    onSelect = { diff ->
                        selectedDifficulty = diff
                        selectedShape = FollowShape.fromId(selectedShape.id, diff)
                    },
                    onContinue = { phase = FollowPhase.SHAPE },
                    continueLabel = "انتخاب شکل"
                )
            }
            FollowPhase.SHAPE -> {
                FollowShapePickerView(
                    difficulty = selectedDifficulty,
                    selectedShape = selectedShape,
                    onSelectShape = { selectedShape = it },
                    onStart = ::startFollow
                )
            }
            else -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp)
                        .onSizeChanged { canvasSize = it },
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val radius = minOf(size.width, size.height) * 0.42f
                        fun map(pt: Point2D) = Offset(center.x + pt.x * radius, center.y + pt.y * radius)

                        // Faded internal diagonals
                        for ((a, b) in graph.diagonalSegments) {
                            drawLine(
                                color = FollowDiagonalLine,
                                start = map(a),
                                end = map(b),
                                strokeWidth = 2.dp.toPx()
                            )
                        }

                        // Bright outer polygon outline
                        val path = Path().apply {
                            val first = map(graph.outerVertices.first())
                            moveTo(first.x, first.y)
                            for (i in 1 until graph.outerVertices.size) {
                                val v = map(graph.outerVertices[i])
                                lineTo(v.x, v.y)
                            }
                            close()
                        }
                        drawPath(path, color = FollowPolygonOutline, style = Stroke(width = 3.5.dp.toPx()))

                        // Moving flat solid red dot (no glow, halo, or shine)
                        val dotPos = map(walker.position(graph))
                        drawCircle(color = FollowDotRed, radius = 11.dp.toPx(), center = dotPos)
                    }
                    if (phase == FollowPhase.COUNTDOWN) {
                        CountdownOverlay(count = countdown)
                    }
                }
            }
        }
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
