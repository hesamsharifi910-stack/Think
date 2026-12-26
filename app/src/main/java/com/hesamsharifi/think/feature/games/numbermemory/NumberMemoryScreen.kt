package com.hesamsharifi.think.feature.games.numbermemory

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hesamsharifi.think.core.common.AppContainer
import com.hesamsharifi.think.core.common.PersianUtils
import com.hesamsharifi.think.core.ui.AnimatedScoreText
import com.hesamsharifi.think.core.ui.CountdownOverlay
import com.hesamsharifi.think.core.ui.DifficultyPickerView
import com.hesamsharifi.think.core.ui.ExitConfirmDialog
import com.hesamsharifi.think.core.ui.ExpressivePopContent
import com.hesamsharifi.think.core.ui.FirstTimeTutorialDialog
import com.hesamsharifi.think.core.ui.GameResultDialog
import com.hesamsharifi.think.core.ui.GameTopBar
import com.hesamsharifi.think.core.ui.LifecycleBackgroundResetEffect
import com.hesamsharifi.think.core.ui.ResultMetric
import com.hesamsharifi.think.core.ui.ResultTone
import com.hesamsharifi.think.core.ui.thinkBouncePress
import com.hesamsharifi.think.data.datastore.RecordKey
import com.hesamsharifi.think.data.tutorials.GameTutorialRepository
import com.hesamsharifi.think.domain.model.AppSettings
import com.hesamsharifi.think.domain.model.Difficulty
import com.hesamsharifi.think.domain.model.GameId
import com.hesamsharifi.think.domain.model.GameRecord
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class NumMemPhase { TUTORIAL, DIFFICULTY, COUNTDOWN, SHOW_NUMBER, INPUT, RESULT }

@Composable
fun NumberMemoryScreen(
    container: AppContainer,
    settings: AppSettings,
    records: Map<RecordKey, GameRecord>,
    onExit: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val tutorial = remember { GameTutorialRepository.tutorialFor(GameId.NUMBER_MEMORY) }
    var selectedDifficulty by remember { mutableStateOf(settings.difficultyFor(GameId.NUMBER_MEMORY)) }
    var phase by remember {
        mutableStateOf(if (settings.hasSeenTutorial(GameId.NUMBER_MEMORY)) NumMemPhase.DIFFICULTY else NumMemPhase.TUTORIAL)
    }
    var sessionToken by remember { mutableIntStateOf(0) }
    var countdown by remember { mutableIntStateOf(3) }
    var currentLength by remember { mutableIntStateOf(NumberMemoryEngine.INITIAL_DIGITS) }
    var bestCompletedLength by remember { mutableIntStateOf(0) }
    var displayedNumber by remember { mutableStateOf("") }
    var userInput by remember { mutableStateOf("") }
    var showExitConfirm by remember { mutableStateOf(false) }

    val isRunActive = phase in setOf(NumMemPhase.COUNTDOWN, NumMemPhase.SHOW_NUMBER, NumMemPhase.INPUT)

    fun resetToDifficulty() {
        sessionToken++
        userInput = ""
        phase = NumMemPhase.DIFFICULTY
    }

    fun startFresh() {
        sessionToken++
        currentLength = NumberMemoryEngine.INITIAL_DIGITS
        bestCompletedLength = 0
        displayedNumber = NumberMemoryEngine.generateNumber(currentLength)
        userInput = ""
        countdown = 3
        phase = NumMemPhase.COUNTDOWN
        scope.launch { container.preferencesRepository.setLastDifficulty(GameId.NUMBER_MEMORY, selectedDifficulty) }
    }

    LifecycleBackgroundResetEffect(active = isRunActive) { resetToDifficulty() }
    BackHandler { if (isRunActive) showExitConfirm = true else onExit() }

    LaunchedEffect(phase, sessionToken, displayedNumber) {
        val token = sessionToken
        when (phase) {
            NumMemPhase.COUNTDOWN -> {
                for (c in 3 downTo 1) {
                    if (token != sessionToken) return@LaunchedEffect
                    countdown = c
                    container.soundPlayer.playCountdownTick()
                    delay(700L)
                }
                if (token == sessionToken) phase = NumMemPhase.SHOW_NUMBER
            }
            NumMemPhase.SHOW_NUMBER -> {
                delay(NumberMemoryEngine.displayDurationMs(selectedDifficulty))
                if (token == sessionToken) {
                    userInput = ""
                    phase = NumMemPhase.INPUT
                }
            }
            else -> Unit
        }
    }

    val diffRecords = remember(records) {
        Difficulty.entries.mapNotNull { d -> records[RecordKey(GameId.NUMBER_MEMORY, d)]?.let { d to it } }.toMap()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        GameTopBar(
            title = "حافظه اعداد",
            subtitle = if (phase == NumMemPhase.DIFFICULTY || phase == NumMemPhase.TUTORIAL) null else selectedDifficulty.labelFa,
            onBack = { if (isRunActive) showExitConfirm = true else onExit() }
        )

        when (phase) {
            NumMemPhase.TUTORIAL -> FirstTimeTutorialDialog(tutorial) {
                scope.launch { container.preferencesRepository.markTutorialSeen(GameId.NUMBER_MEMORY) }
                phase = NumMemPhase.DIFFICULTY
            }
            NumMemPhase.DIFFICULTY -> DifficultyPickerView(
                gameId = GameId.NUMBER_MEMORY,
                selectedDifficulty = selectedDifficulty,
                descriptions = mapOf(
                    Difficulty.EASY to "نمایش ۳ ثانیه · ورود عادی",
                    Difficulty.MEDIUM to "نمایش ۲ ثانیه · ورود عادی",
                    Difficulty.HARD to "نمایش ۱.۵ ثانیه · ورود معکوس!"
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
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        AnimatedScoreText(
                            text = "${PersianUtils.toPersianDigits(currentLength)} رقم" +
                                if (NumberMemoryEngine.requiresReverse(selectedDifficulty)) " · به صورت معکوس!" else "",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(16.dp))
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            ExpressivePopContent(key = "${phase.name}_${if (phase == NumMemPhase.SHOW_NUMBER) displayedNumber else userInput.length}") {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 32.dp, horizontal = 12.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = when (phase) {
                                            NumMemPhase.SHOW_NUMBER -> PersianUtils.toPersianDigits(displayedNumber)
                                            NumMemPhase.INPUT -> if (userInput.isEmpty()) "…" else PersianUtils.toPersianDigits(userInput)
                                            else -> ""
                                        },
                                        fontSize = 36.sp,
                                        fontWeight = FontWeight.Bold,
                                        textAlign = TextAlign.Center,
                                        letterSpacing = 2.sp
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.weight(1f))
                        if (phase == NumMemPhase.INPUT) {
                            val rows = listOf(
                                listOf("1", "2", "3"),
                                listOf("4", "5", "6"),
                                listOf("7", "8", "9"),
                                listOf("CLEAR", "0", "DEL")
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                rows.forEach { row ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        row.forEach { key ->
                                            FilledTonalButton(
                                                onClick = {
                                                    when (key) {
                                                        "CLEAR" -> userInput = ""
                                                        "DEL" -> if (userInput.isNotEmpty()) userInput = userInput.dropLast(1)
                                                        else -> if (userInput.length < currentLength) {
                                                            userInput += key
                                                            container.soundPlayer.playTap()
                                                        }
                                                    }
                                                },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(54.dp)
                                                    .thinkBouncePress(pressedScale = 0.89f)
                                                    .testTag("num_pad_$key"),
                                                shape = RoundedCornerShape(14.dp)
                                            ) {
                                                when (key) {
                                                    "DEL" -> Icon(Icons.AutoMirrored.Filled.Backspace, contentDescription = "پاک کردن")
                                                    "CLEAR" -> Text("پاک", style = MaterialTheme.typography.labelLarge)
                                                    else -> Text(PersianUtils.toPersianDigits(key), fontSize = 22.sp, fontWeight = FontWeight.Bold)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            Spacer(Modifier.height(12.dp))
                            Button(
                                onClick = {
                                    if (userInput.length < currentLength) return@Button
                                    if (NumberMemoryEngine.isCorrect(displayedNumber, userInput, selectedDifficulty)) {
                                        container.soundPlayer.playCorrect()
                                        container.haptics.vibrateCorrect()
                                        bestCompletedLength = currentLength
                                        currentLength++
                                        displayedNumber = NumberMemoryEngine.generateNumber(currentLength)
                                        userInput = ""
                                        phase = NumMemPhase.SHOW_NUMBER
                                    } else {
                                        container.soundPlayer.playWrong()
                                        container.haptics.vibrateError()
                                        if (bestCompletedLength > 0) {
                                            scope.launch {
                                                container.preferencesRepository.recordBestLength(
                                                    GameId.NUMBER_MEMORY,
                                                    selectedDifficulty,
                                                    bestCompletedLength
                                                )
                                            }
                                        }
                                        phase = NumMemPhase.RESULT
                                    }
                                },
                                enabled = userInput.length == currentLength,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                                    .thinkBouncePress(pressedScale = 0.94f)
                                    .testTag("num_mem_submit"),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Text("تأیید (${PersianUtils.toPersianDigits(userInput.length)}/${PersianUtils.toPersianDigits(currentLength)})")
                            }
                        }
                    }
                    if (phase == NumMemPhase.COUNTDOWN) CountdownOverlay(count = countdown)
                }
            }
        }
    }

    if (phase == NumMemPhase.RESULT) {
        val expected = NumberMemoryEngine.expectedAnswer(displayedNumber, selectedDifficulty)
        GameResultDialog(
            title = "پایان بازی",
            feedbackMessage = "پاسخ درست عدد ${PersianUtils.toPersianDigits(expected)} بود.",
            metrics = listOf(
                ResultMetric("سطح", selectedDifficulty.labelFa),
                ResultMetric("بیشترین طول موفق", "${PersianUtils.toPersianDigits(bestCompletedLength)} رقم")
            ),
            tone = if (bestCompletedLength >= 4) ResultTone.SUCCESS else ResultTone.NEUTRAL,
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
