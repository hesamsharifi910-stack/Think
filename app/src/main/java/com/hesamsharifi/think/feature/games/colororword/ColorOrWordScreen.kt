package com.hesamsharifi.think.feature.games.colororword

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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

private enum class CowPhase { TUTORIAL, READY, COUNTDOWN, PLAYING, RESULT }

@Composable
fun ColorOrWordScreen(
    container: AppContainer,
    settings: AppSettings,
    records: Map<RecordKey, GameRecord>,
    onExit: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val tutorial = remember { GameTutorialRepository.tutorialFor(GameId.COLOR_OR_WORD) }
    var phase by remember {
        mutableStateOf(if (settings.hasSeenTutorial(GameId.COLOR_OR_WORD)) CowPhase.READY else CowPhase.TUTORIAL)
    }
    var sessionToken by remember { mutableIntStateOf(0) }
    var countdown by remember { mutableIntStateOf(3) }
    var remainingMs by remember { mutableLongStateOf(ColorOrWordEngine.DURATION_MS) }
    var question by remember { mutableStateOf(ColorOrWordEngine.nextQuestion()) }
    var score by remember { mutableIntStateOf(0) }
    var correctCount by remember { mutableIntStateOf(0) }
    var wrongCount by remember { mutableIntStateOf(0) }
    var lastFeedback by remember { mutableStateOf<String?>(null) }
    var wrongShakeToken by remember { mutableIntStateOf(0) }
    var showExitConfirm by remember { mutableStateOf(false) }

    val isRunActive = phase == CowPhase.COUNTDOWN || phase == CowPhase.PLAYING

    fun resetToReady() {
        sessionToken++
        phase = CowPhase.READY
    }

    fun startFresh() {
        sessionToken++
        question = ColorOrWordEngine.nextQuestion()
        score = 0
        correctCount = 0
        wrongCount = 0
        lastFeedback = null
        remainingMs = ColorOrWordEngine.DURATION_MS
        countdown = 3
        phase = CowPhase.COUNTDOWN
    }

    LifecycleBackgroundResetEffect(active = isRunActive) { resetToReady() }
    BackHandler { if (isRunActive) showExitConfirm = true else onExit() }

    LaunchedEffect(phase, sessionToken) {
        val token = sessionToken
        when (phase) {
            CowPhase.COUNTDOWN -> {
                for (c in 3 downTo 1) {
                    if (token != sessionToken) return@LaunchedEffect
                    countdown = c
                    container.soundPlayer.playCountdownTick()
                    delay(700L)
                }
                if (token == sessionToken) phase = CowPhase.PLAYING
            }
            CowPhase.PLAYING -> {
                val start = container.clock.elapsedRealtimeMs()
                while (token == sessionToken && phase == CowPhase.PLAYING) {
                    val left = (ColorOrWordEngine.DURATION_MS - (container.clock.elapsedRealtimeMs() - start)).coerceAtLeast(0L)
                    remainingMs = left
                    if (left <= 0L) {
                        container.soundPlayer.playFinish()
                        scope.launch {
                            container.preferencesRepository.recordBestScore(GameId.COLOR_OR_WORD, null, score)
                        }
                        phase = CowPhase.RESULT
                        return@LaunchedEffect
                    }
                    delay(40L)
                }
            }
            else -> Unit
        }
    }

    val bestScore = records[RecordKey(GameId.COLOR_OR_WORD, null)]?.bestScore

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        GameTopBar(title = "رنگ یا کلمه؟", onBack = { if (isRunActive) showExitConfirm = true else onExit() })

        when (phase) {
            CowPhase.TUTORIAL -> FirstTimeTutorialDialog(tutorial) {
                scope.launch { container.preferencesRepository.markTutorialSeen(GameId.COLOR_OR_WORD) }
                phase = CowPhase.READY
            }
            CowPhase.READY -> ReadyToStartPanel(
                title = "رنگ یا کلمه؟",
                description = "فقط رنگ واقعی حروف را انتخاب کنید، نه معنی کلمه نوشته‌شده را!",
                bestSummary = bestScore?.let { "بهترین امتیاز: ${PersianUtils.toPersianDigits(it)}" },
                onStart = ::startFresh
            )
            else -> {
                Box(Modifier.fillMaxSize()) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 20.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        TimerProgressBar(remainingMs = remainingMs, totalMs = ColorOrWordEngine.DURATION_MS)
                        Spacer(Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AnimatedScoreText(
                                text = "امتیاز: ${PersianUtils.toPersianDigits(score)}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            lastFeedback?.let {
                                Text(it, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = "رنگ حروف این کلمه چیست؟",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.weight(1f))
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .thinkErrorShake(if (wrongShakeToken > 0) wrongShakeToken else null),
                            shape = RoundedCornerShape(24.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            ExpressivePopContent(key = "${question.wordColor.name}_${question.inkColor.name}_${correctCount + wrongCount}") {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 44.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = question.wordColor.labelFa,
                                        fontSize = 48.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(question.inkColor.colorHex)
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.weight(1f))
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            val pairs = question.options.chunked(2)
                            pairs.forEach { rowItems ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    rowItems.forEach { opt ->
                                        Button(
                                            onClick = {
                                                if (phase != CowPhase.PLAYING) return@Button
                                                val delta = ColorOrWordEngine.scoreDelta(question, opt)
                                                score += delta
                                                if (delta > 0) {
                                                    correctCount++
                                                    lastFeedback = "درست +۱"
                                                    container.soundPlayer.playCorrect()
                                                    container.haptics.vibrateLight()
                                                } else {
                                                    wrongCount++
                                                    wrongShakeToken++
                                                    lastFeedback = "نادرست −۱"
                                                    container.soundPlayer.playWrong()
                                                    container.haptics.vibrateError()
                                                }
                                                question = ColorOrWordEngine.nextQuestion()
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(60.dp)
                                                .thinkBouncePress(pressedScale = 0.92f)
                                                .testTag("cow_opt_${opt.name.lowercase()}"),
                                            shape = RoundedCornerShape(16.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = Color(opt.colorHex),
                                                contentColor = Color.White
                                            )
                                        ) {
                                            Text(opt.labelFa, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(16.dp))
                    }
                    if (phase == CowPhase.COUNTDOWN) CountdownOverlay(count = countdown)
                }
            }
        }
    }

    if (phase == CowPhase.RESULT) {
        GameResultDialog(
            title = "پایان زمان",
            feedbackMessage = "تمرکز روی رنگ حروف تمرین عالی برای کنترل توجه است.",
            metrics = listOf(
                ResultMetric("امتیاز خالص", PersianUtils.toPersianDigits(score)),
                ResultMetric("پاسخ درست", PersianUtils.toPersianDigits(correctCount)),
                ResultMetric("پاسخ نادرست", PersianUtils.toPersianDigits(wrongCount))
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
