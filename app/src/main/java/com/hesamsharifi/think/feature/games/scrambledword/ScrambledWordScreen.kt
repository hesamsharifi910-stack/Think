package com.hesamsharifi.think.feature.games.scrambledword

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.LocalContext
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
import com.hesamsharifi.think.core.ui.TimerProgressBar
import com.hesamsharifi.think.core.ui.thinkBouncePress
import com.hesamsharifi.think.core.ui.thinkErrorShake
import com.hesamsharifi.think.data.datastore.RecordKey
import com.hesamsharifi.think.data.tutorials.GameTutorialRepository
import com.hesamsharifi.think.data.words.PersianWordBank
import com.hesamsharifi.think.domain.model.AppSettings
import com.hesamsharifi.think.domain.model.GameId
import com.hesamsharifi.think.domain.model.GameRecord
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class SwPhase { TUTORIAL, READY, COUNTDOWN, PLAYING, RESULT }

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ScrambledWordScreen(
    container: AppContainer,
    settings: AppSettings,
    records: Map<RecordKey, GameRecord>,
    onExit: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val wordBank = remember(context) { PersianWordBank.loadWords(context) }
    val anagramIndex = remember(wordBank) { PersianWordBank.buildAnagramIndex(wordBank) }
    val tutorial = remember { GameTutorialRepository.tutorialFor(GameId.SCRAMBLED_WORD) }

    var phase by remember {
        mutableStateOf(if (settings.hasSeenTutorial(GameId.SCRAMBLED_WORD)) SwPhase.READY else SwPhase.TUTORIAL)
    }
    var sessionToken by remember { mutableIntStateOf(0) }
    var countdown by remember { mutableIntStateOf(3) }
    var remainingMs by remember { mutableLongStateOf(ScrambledWordEngine.SESSION_LIMIT_MS) }
    var elapsedMs by remember { mutableLongStateOf(0L) }
    var puzzles by remember { mutableStateOf(ScrambledWordEngine.generatePuzzles(wordBank)) }
    var puzzleIndex by remember { mutableIntStateOf(0) }
    var solvedCount by remember { mutableIntStateOf(0) }
    var arrangedTileIds by remember { mutableStateOf<List<Int>>(emptyList()) }
    var feedbackMessage by remember { mutableStateOf<String?>(null) }
    var wrongShakeToken by remember { mutableIntStateOf(0) }
    var showExitConfirm by remember { mutableStateOf(false) }

    val isRunActive = phase == SwPhase.COUNTDOWN || phase == SwPhase.PLAYING

    fun resetToReady() {
        sessionToken++
        arrangedTileIds = emptyList()
        phase = SwPhase.READY
    }

    fun startFresh() {
        sessionToken++
        puzzles = ScrambledWordEngine.generatePuzzles(wordBank)
        puzzleIndex = 0
        solvedCount = 0
        arrangedTileIds = emptyList()
        feedbackMessage = null
        remainingMs = ScrambledWordEngine.SESSION_LIMIT_MS
        elapsedMs = 0L
        countdown = 3
        phase = SwPhase.COUNTDOWN
    }

    LifecycleBackgroundResetEffect(active = isRunActive) { resetToReady() }
    BackHandler { if (isRunActive) showExitConfirm = true else onExit() }

    LaunchedEffect(phase, sessionToken) {
        val token = sessionToken
        when (phase) {
            SwPhase.COUNTDOWN -> {
                for (c in 3 downTo 1) {
                    if (token != sessionToken) return@LaunchedEffect
                    countdown = c
                    container.soundPlayer.playCountdownTick()
                    delay(700L)
                }
                if (token == sessionToken) phase = SwPhase.PLAYING
            }
            SwPhase.PLAYING -> {
                val start = container.clock.elapsedRealtimeMs()
                while (token == sessionToken && phase == SwPhase.PLAYING) {
                    val elapsed = container.clock.elapsedRealtimeMs() - start
                    elapsedMs = elapsed
                    val left = (ScrambledWordEngine.SESSION_LIMIT_MS - elapsed).coerceAtLeast(0L)
                    remainingMs = left
                    if (left <= 0L) {
                        container.soundPlayer.playFinish()
                        scope.launch {
                            container.preferencesRepository.recordScrambledWord(solvedCount, ScrambledWordEngine.SESSION_LIMIT_MS)
                        }
                        phase = SwPhase.RESULT
                        return@LaunchedEffect
                    }
                    delay(80L)
                }
            }
            else -> Unit
        }
    }

    val bestScore = records[RecordKey(GameId.SCRAMBLED_WORD, null)]?.bestScore

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        GameTopBar(title = "واژه به‌هم‌ریخته", onBack = { if (isRunActive) showExitConfirm = true else onExit() })

        when (phase) {
            SwPhase.TUTORIAL -> FirstTimeTutorialDialog(tutorial) {
                scope.launch { container.preferencesRepository.markTutorialSeen(GameId.SCRAMBLED_WORD) }
                phase = SwPhase.READY
            }
            SwPhase.READY -> ReadyToStartPanel(
                title = "واژه به‌هم‌ریخته",
                description = "با چیدن کاشی‌های حروف فارسی، ۱۰ معما را در حداکثر ۱۲۰ ثانیه حل کنید.",
                bestSummary = bestScore?.let { "بهترین: ${PersianUtils.toPersianDigits(it)} از ۱۰" },
                onStart = ::startFresh
            )
            else -> {
                val puzzle = puzzles[puzzleIndex]
                val arrangedTiles = arrangedTileIds.mapNotNull { id -> puzzle.tiles.firstOrNull { it.id == id } }
                val remainingTiles = puzzle.tiles.filter { it.id !in arrangedTileIds }
                val candidateWord = arrangedTiles.joinToString(separator = "") { it.char.toString() }

                Box(Modifier.fillMaxSize()) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        TimerProgressBar(remainingMs = remainingMs, totalMs = ScrambledWordEngine.SESSION_LIMIT_MS)
                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AnimatedScoreText("معما ${PersianUtils.toPersianDigits(puzzleIndex + 1)} از ${PersianUtils.toPersianDigits(puzzles.size)}", style = MaterialTheme.typography.titleSmall)
                            AnimatedScoreText("حل‌شده: ${PersianUtils.toPersianDigits(solvedCount)}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.height(20.dp))

                        // Arranged answer area
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 104.dp)
                                .thinkErrorShake(if (wrongShakeToken > 0) wrongShakeToken else null),
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = candidateWord.ifEmpty { "کاشی‌های حروف را لمس کنید" },
                                    fontSize = if (candidateWord.isEmpty()) 16.sp else 30.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (candidateWord.isEmpty()) MaterialTheme.colorScheme.onSurfaceVariant
                                    else MaterialTheme.colorScheme.onSurface
                                )
                                if (arrangedTiles.isNotEmpty()) {
                                    Spacer(Modifier.height(10.dp))
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        arrangedTiles.forEach { tile ->
                                            Surface(
                                                modifier = Modifier
                                                    .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                                    .thinkBouncePress(pressedScale = 0.88f)
                                                    .clickable {
                                                        arrangedTileIds = arrangedTileIds - tile.id
                                                        feedbackMessage = null
                                                    },
                                                shape = RoundedCornerShape(12.dp),
                                                color = MaterialTheme.colorScheme.primaryContainer
                                            ) {
                                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                                    Text(tile.char.toString(), fontSize = 22.sp, fontWeight = FontWeight.Bold)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (!feedbackMessage.isNullOrBlank()) {
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = feedbackMessage!!,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        Spacer(Modifier.height(26.dp))

                        // Pool of unplaced scrambled letter tiles
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            remainingTiles.forEach { tile ->
                                Surface(
                                    modifier = Modifier
                                        .sizeIn(minWidth = 54.dp, minHeight = 54.dp)
                                        .thinkBouncePress(pressedScale = 0.88f)
                                        .clickable(enabled = phase == SwPhase.PLAYING) {
                                            arrangedTileIds = arrangedTileIds + tile.id
                                            feedbackMessage = null
                                            container.soundPlayer.playTap()
                                        }
                                        .testTag("sw_tile_${tile.id}"),
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline)
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                                        Text(tile.char.toString(), fontSize = 24.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.weight(1f))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    arrangedTileIds = emptyList()
                                    feedbackMessage = null
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(52.dp),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text("پاک کردن")
                            }
                            Button(
                                onClick = {
                                    if (arrangedTiles.size != puzzle.tiles.size) return@Button
                                    if (ScrambledWordEngine.isValidAnswer(puzzle, candidateWord, anagramIndex)) {
                                        solvedCount++
                                        container.soundPlayer.playCorrect()
                                        container.haptics.vibrateCorrect()
                                        if (puzzleIndex + 1 >= puzzles.size) {
                                            val dur = elapsedMs.coerceAtLeast(100L)
                                            container.soundPlayer.playFinish()
                                            scope.launch {
                                                container.preferencesRepository.recordScrambledWord(solvedCount, dur)
                                            }
                                            phase = SwPhase.RESULT
                                        } else {
                                            puzzleIndex++
                                            arrangedTileIds = emptyList()
                                            feedbackMessage = "آفرین! معمای بعدی"
                                        }
                                    } else {
                                        wrongShakeToken++
                                        container.soundPlayer.playWrong()
                                        container.haptics.vibrateError()
                                        feedbackMessage = "واژه درستی نیست؛ دوباره امتحان کنید"
                                    }
                                },
                                enabled = arrangedTiles.size == puzzle.tiles.size,
                                modifier = Modifier
                                    .weight(1.4f)
                                    .height(52.dp)
                                    .thinkBouncePress(pressedScale = 0.94f)
                                    .testTag("sw_submit_button"),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text("بررسی واژه")
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                    }
                    if (phase == SwPhase.COUNTDOWN) CountdownOverlay(count = countdown)
                }
            }
        }
    }

    if (phase == SwPhase.RESULT) {
        GameResultDialog(
            title = if (solvedCount == puzzles.size) "همه واژه‌ها حل شدند!" else "پایان زمان",
            feedbackMessage = "توانایی شما در ترکیب حروف فارسی ثبت شد.",
            metrics = listOf(
                ResultMetric("واژه‌های حل‌شده", "${PersianUtils.toPersianDigits(solvedCount)} از ${PersianUtils.toPersianDigits(puzzles.size)}"),
                ResultMetric("مدت زمان", PersianUtils.formatSeconds(elapsedMs, showDecimal = false))
            ),
            tone = if (solvedCount >= 5) ResultTone.SUCCESS else ResultTone.NEUTRAL,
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
