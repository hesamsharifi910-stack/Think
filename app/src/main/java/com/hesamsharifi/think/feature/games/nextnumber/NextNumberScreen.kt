package com.hesamsharifi.think.feature.games.nextnumber

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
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

private enum class NnPhase { TUTORIAL, READY, COUNTDOWN, PLAYING, FEEDBACK, RESULT }

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NextNumberScreen(
    container: AppContainer,
    settings: AppSettings,
    records: Map<RecordKey, GameRecord>,
    onExit: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val tutorial = remember { GameTutorialRepository.tutorialFor(GameId.NEXT_NUMBER) }
    var phase by remember {
        mutableStateOf(if (settings.hasSeenTutorial(GameId.NEXT_NUMBER)) NnPhase.READY else NnPhase.TUTORIAL)
    }
    var sessionToken by remember { mutableIntStateOf(0) }
    var countdown by remember { mutableIntStateOf(3) }
    var questions by remember { mutableStateOf(NextNumberEngine.generateSession()) }
    var index by remember { mutableIntStateOf(0) }
    var score by remember { mutableIntStateOf(0) }
    var selectedOpt by remember { mutableStateOf<Int?>(null) }
    var showExitConfirm by remember { mutableStateOf(false) }

    val isRunActive = phase in setOf(NnPhase.COUNTDOWN, NnPhase.PLAYING, NnPhase.FEEDBACK)

    fun resetToReady() {
        sessionToken++
        phase = NnPhase.READY
    }

    fun startFresh() {
        sessionToken++
        questions = NextNumberEngine.generateSession()
        index = 0
        score = 0
        selectedOpt = null
        countdown = 3
        phase = NnPhase.COUNTDOWN
    }

    LifecycleBackgroundResetEffect(active = isRunActive) { resetToReady() }
    BackHandler { if (isRunActive) showExitConfirm = true else onExit() }

    LaunchedEffect(phase, sessionToken, index) {
        val token = sessionToken
        when (phase) {
            NnPhase.COUNTDOWN -> {
                for (c in 3 downTo 1) {
                    if (token != sessionToken) return@LaunchedEffect
                    countdown = c
                    container.soundPlayer.playCountdownTick()
                    delay(700L)
                }
                if (token == sessionToken) phase = NnPhase.PLAYING
            }
            NnPhase.FEEDBACK -> {
                delay(850L)
                if (token != sessionToken) return@LaunchedEffect
                if (index + 1 >= questions.size) {
                    container.soundPlayer.playFinish()
                    scope.launch {
                        container.preferencesRepository.recordBestScore(GameId.NEXT_NUMBER, null, score)
                    }
                    phase = NnPhase.RESULT
                } else {
                    index++
                    selectedOpt = null
                    phase = NnPhase.PLAYING
                }
            }
            else -> Unit
        }
    }

    val bestScore = records[RecordKey(GameId.NEXT_NUMBER, null)]?.bestScore

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        GameTopBar(title = "عدد بعدی", onBack = { if (isRunActive) showExitConfirm = true else onExit() })

        when (phase) {
            NnPhase.TUTORIAL -> FirstTimeTutorialDialog(tutorial) {
                scope.launch { container.preferencesRepository.markTutorialSeen(GameId.NEXT_NUMBER) }
                phase = NnPhase.READY
            }
            NnPhase.READY -> ReadyToStartPanel(
                title = "عدد بعدی",
                description = "الگوی ۱۰ دنباله عددی را کشف کنید و ادامه درست را برگزینید.",
                bestSummary = bestScore?.let { "بهترین: ${PersianUtils.toPersianDigits(it)} از ۱۰" },
                onStart = ::startFresh
            )
            else -> {
                val q = questions[index]
                Box(Modifier.fillMaxSize()) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                                Text(
                                    text = "سؤال ${PersianUtils.toPersianDigits(index + 1)} از ۱۰",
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
                        Spacer(Modifier.weight(1f))
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .thinkErrorShake(phase == NnPhase.FEEDBACK && selectedOpt != q.answer),
                            shape = RoundedCornerShape(24.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            ExpressivePopContent(key = index) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 32.dp, horizontal = 14.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                        q.sequence.forEach { num ->
                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = MaterialTheme.colorScheme.surfaceVariant
                                            ) {
                                                Text(
                                                    text = PersianUtils.toPersianDigits(num),
                                                    fontSize = 22.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                                )
                                            }
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = MaterialTheme.colorScheme.primaryContainer
                                        ) {
                                            Text(
                                                text = if (phase == NnPhase.FEEDBACK) PersianUtils.toPersianDigits(q.answer) else "؟",
                                                fontSize = 22.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                            )
                                        }
                                    }
                                }
                                if (phase == NnPhase.FEEDBACK) {
                                    Spacer(Modifier.height(12.dp))
                                        Text(
                                            text = "الگو: ${q.rule.labelFa}",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.weight(1f))
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            q.options.chunked(2).forEach { pair ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    pair.forEach { opt ->
                                        val isCorrect = phase == NnPhase.FEEDBACK && opt == q.answer
                                        val isWrong = phase == NnPhase.FEEDBACK && selectedOpt == opt && opt != q.answer
                                        val colors = when {
                                            isCorrect -> ButtonDefaults.filledTonalButtonColors(
                                                containerColor = ThinkThemeExtras.colors.successContainer,
                                                contentColor = ThinkThemeExtras.colors.success
                                            )
                                            isWrong -> ButtonDefaults.filledTonalButtonColors(
                                                containerColor = MaterialTheme.colorScheme.errorContainer,
                                                contentColor = MaterialTheme.colorScheme.error
                                            )
                                            else -> ButtonDefaults.filledTonalButtonColors()
                                        }
                                        FilledTonalButton(
                                            onClick = {
                                                if (phase != NnPhase.PLAYING) return@FilledTonalButton
                                                selectedOpt = opt
                                                if (opt == q.answer) {
                                                    score++
                                                    container.soundPlayer.playCorrect()
                                                    container.haptics.vibrateCorrect()
                                                } else {
                                                    container.soundPlayer.playWrong()
                                                    container.haptics.vibrateError()
                                                }
                                                phase = NnPhase.FEEDBACK
                                            },
                                            colors = colors,
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(60.dp)
                                                .thinkBouncePress(pressedScale = 0.92f)
                                                .testTag("nn_opt_$opt"),
                                            shape = RoundedCornerShape(16.dp)
                                        ) {
                                            Text(PersianUtils.toPersianDigits(opt), fontSize = 22.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(16.dp))
                    }
                    if (phase == NnPhase.COUNTDOWN) CountdownOverlay(count = countdown)
                }
            }
        }
    }

    if (phase == NnPhase.RESULT) {
        GameResultDialog(
            title = "پایان ۱۰ سؤال",
            feedbackMessage = "توانایی الگویابی عددی شما ارزیابی شد.",
            metrics = listOf(
                ResultMetric("پاسخ درست", "${PersianUtils.toPersianDigits(score)} از ۱۰")
            ),
            tone = if (score >= 6) ResultTone.SUCCESS else ResultTone.NEUTRAL,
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
