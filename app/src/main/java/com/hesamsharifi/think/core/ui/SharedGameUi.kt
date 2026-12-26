package com.hesamsharifi.think.core.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SentimentDissatisfied
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.hesamsharifi.think.core.common.PersianUtils
import com.hesamsharifi.think.core.common.RecordFormatter
import com.hesamsharifi.think.domain.model.Difficulty
import com.hesamsharifi.think.domain.model.FollowShape
import com.hesamsharifi.think.domain.model.GameId
import com.hesamsharifi.think.domain.model.GameRecord
import com.hesamsharifi.think.ui.theme.ThinkThemeExtras
import kotlinx.coroutines.launch

@Composable
fun GameTopBar(
    title: String,
    subtitle: String? = null,
    onBack: () -> Unit,
    trailingContent: @Composable (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onBack,
            modifier = Modifier
                .thinkBouncePress(pressedScale = 0.86f)
                .testTag("game_back_button")
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "بازگشت",
                tint = MaterialTheme.colorScheme.onBackground
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
        if (trailingContent != null) {
            trailingContent()
        }
    }
}

@Composable
fun TimerProgressBar(
    remainingMs: Long,
    totalMs: Long,
    modifier: Modifier = Modifier,
    showNumericTime: Boolean = true,
    tint: Color = MaterialTheme.colorScheme.primary
) {
    val rawProgress = if (totalMs > 0L) (remainingMs.toFloat() / totalMs.toFloat()).coerceIn(0f, 1f) else 0f
    val progress by animateFloatAsState(
        targetValue = rawProgress,
        animationSpec = tween(durationMillis = 80, easing = FastOutSlowInEasing),
        label = "timer_progress_smooth"
    )
    val secs = ((remainingMs + 999L) / 1000L).toInt().coerceAtLeast(0)
    Column(modifier = modifier.fillMaxWidth()) {
        if (showNumericTime) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Timer,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = if (secs <= 5) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "${PersianUtils.formatClock(secs)} ثانیه",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (secs <= 5) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
        }
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp)),
            color = if (showNumericTime && secs <= 5) MaterialTheme.colorScheme.error else tint,
            trackColor = MaterialTheme.colorScheme.surfaceVariant
        )
    }
}

@Composable
fun CountdownOverlay(
    count: Int,
    modifier: Modifier = Modifier
) {
    val ringProgress = remember { Animatable(0f) }
    LaunchedEffect(count) {
        ringProgress.snapTo(0f)
        ringProgress.animateTo(1f, tween(durationMillis = 620, easing = FastOutSlowInEasing))
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background.copy(alpha = 0.88f)),
        contentAlignment = Alignment.Center
    ) {
        // Energetic expanding ripple ring synced to every 3-2-1 tick
        val ringColor = MaterialTheme.colorScheme.primary
        Canvas(modifier = Modifier.size(260.dp)) {
            val p = ringProgress.value
            val r = size.minDimension * (0.26f + 0.24f * p)
            drawCircle(
                color = ringColor.copy(alpha = (1f - p) * 0.65f),
                radius = r,
                style = Stroke(width = ((10f - p * 8f).coerceAtLeast(2f)).dp.toPx())
            )
            if (p > 0.15f) {
                val p2 = ((p - 0.15f) / 0.85f).coerceIn(0f, 1f)
                drawCircle(
                    color = ringColor.copy(alpha = (1f - p2) * 0.35f),
                    radius = size.minDimension * (0.22f + 0.20f * p2),
                    style = Stroke(width = 3.dp.toPx())
                )
            }
        }

        AnimatedContent(
            targetState = count,
            transitionSpec = {
                (scaleIn(ThinkMotion.bouncySpring(dampingRatio = 0.44f, stiffness = Spring.StiffnessMedium), initialScale = 0.45f) + fadeIn(tween(120)))
                    .togetherWith(scaleOut(tween(120), targetScale = 1.35f) + fadeOut(tween(120)))
            },
            label = "countdown_anim"
        ) { value ->
            val rot = remember(value) { Animatable(-28f) }
            LaunchedEffect(value) {
                rot.snapTo(-28f)
                rot.animateTo(0f, spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMedium))
            }
            Surface(
                modifier = Modifier
                    .size(140.dp)
                    .graphicsLayer { rotationZ = rot.value },
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                tonalElevation = 8.dp
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = if (value > 0) PersianUtils.toPersianDigits(value) else "شروع!",
                        fontSize = if (value > 0) 58.sp else 28.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }
    }
}

@Composable
fun DifficultyPickerView(
    gameId: GameId,
    selectedDifficulty: Difficulty,
    descriptions: Map<Difficulty, String>,
    recordsByDifficulty: Map<Difficulty, GameRecord>,
    onSelect: (Difficulty) -> Unit,
    onContinue: () -> Unit,
    continueLabel: String = "شروع بازی"
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "سطح دشواری را انتخاب کنید",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.thinkStaggeredEntrance(0)
        )
        Difficulty.entries.forEachIndexed { idx, diff ->
            val selected = diff == selectedDifficulty
            val recText = RecordFormatter.difficultyBadge(gameId, recordsByDifficulty[diff])
            val cardScale by animateFloatAsState(
                targetValue = if (selected) 1.02f else 1f,
                animationSpec = ThinkMotion.bouncySpring(dampingRatio = 0.55f),
                label = "diff_select_scale"
            )
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .thinkStaggeredEntrance(idx + 1, stepDelayMs = 55)
                    .graphicsLayer {
                        scaleX = cardScale
                        scaleY = cardScale
                    }
                    .thinkBouncePress(pressedScale = 0.96f)
                    .clickable { onSelect(diff) }
                    .testTag("difficulty_${diff.id}"),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.surface
                ),
                border = BorderStroke(
                    width = if (selected) 2.dp else 1.dp,
                    color = if (selected) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.outlineVariant
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = diff.labelFa,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        descriptions[diff]?.let { desc ->
                            Text(
                                text = desc,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                    ) {
                        Text(
                            text = recText,
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
        Spacer(Modifier.weight(1f))
        Button(
            onClick = onContinue,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .thinkStaggeredEntrance(4, stepDelayMs = 55)
                .thinkBouncePress(pressedScale = 0.95f)
                .testTag("difficulty_start_button"),
            shape = RoundedCornerShape(16.dp)
        ) {
            Icon(Icons.Default.PlayArrow, contentDescription = null)
            Spacer(Modifier.width(6.dp))
            Text(continueLabel, style = MaterialTheme.typography.titleMedium)
        }
    }
}

@Composable
fun FollowShapePickerView(
    difficulty: Difficulty,
    selectedShape: FollowShape,
    onSelectShape: (FollowShape) -> Unit,
    onStart: () -> Unit
) {
    val shapes = FollowShape.forDifficulty(difficulty)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "شکل مسیر را انتخاب کنید (${difficulty.labelFa})",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.thinkStaggeredEntrance(0)
        )
        shapes.forEachIndexed { idx, shape ->
            val selected = shape == selectedShape
            val cardScale by animateFloatAsState(
                targetValue = if (selected) 1.02f else 1f,
                animationSpec = ThinkMotion.bouncySpring(dampingRatio = 0.55f),
                label = "shape_select_scale"
            )
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .thinkStaggeredEntrance(idx + 1, stepDelayMs = 55)
                    .graphicsLayer {
                        scaleX = cardScale
                        scaleY = cardScale
                    }
                    .thinkBouncePress(pressedScale = 0.96f)
                    .clickable { onSelectShape(shape) }
                    .testTag("follow_shape_${shape.id}"),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.surface
                ),
                border = BorderStroke(
                    width = if (selected) 2.dp else 1.dp,
                    color = if (selected) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.outlineVariant
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = shape.labelFa,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${PersianUtils.toPersianDigits(shape.sides)} ضلع",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        Spacer(Modifier.weight(1f))
        Button(
            onClick = onStart,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .thinkStaggeredEntrance(4, stepDelayMs = 55)
                .thinkBouncePress(pressedScale = 0.95f)
                .testTag("follow_start_button"),
            shape = RoundedCornerShape(16.dp)
        ) {
            Icon(Icons.Default.PlayArrow, contentDescription = null)
            Spacer(Modifier.width(6.dp))
            Text("شروع دنبال‌کردن", style = MaterialTheme.typography.titleMedium)
        }
    }
}

@Composable
fun ReadyToStartPanel(
    title: String,
    description: String,
    bestSummary: String? = null,
    onStart: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(148.dp)
                .thinkStaggeredEntrance(0),
            contentAlignment = Alignment.Center
        ) {
            BreathingWaveRings(
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.fillMaxSize(),
                ringCount = 2,
                durationMs = 1700
            )
            Surface(
                modifier = Modifier
                    .size(86.dp)
                    .thinkBouncePress(pressedScale = 0.9f)
                    .clickable(onClick = onStart),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                tonalElevation = 6.dp
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = "شروع",
                        modifier = Modifier.size(46.dp),
                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.thinkStaggeredEntrance(1, stepDelayMs = 45)
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = description,
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.thinkStaggeredEntrance(2, stepDelayMs = 45)
        )
        if (!bestSummary.isNullOrBlank()) {
            Spacer(Modifier.height(14.dp))
            Surface(
                modifier = Modifier.thinkStaggeredEntrance(3, stepDelayMs = 45),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant
            ) {
                Text(
                    text = bestSummary,
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
        Spacer(Modifier.height(28.dp))
        Button(
            onClick = onStart,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .thinkStaggeredEntrance(4, stepDelayMs = 45)
                .thinkBouncePress(pressedScale = 0.95f)
                .testTag("game_start_button"),
            shape = RoundedCornerShape(16.dp)
        ) {
            Text("شروع", style = MaterialTheme.typography.titleMedium)
        }
    }
}

data class ResultMetric(val label: String, val value: String)

enum class ResultTone { SUCCESS, NEUTRAL, FAILURE }

@Composable
fun GameResultDialog(
    title: String,
    feedbackMessage: String,
    metrics: List<ResultMetric>,
    tone: ResultTone = ResultTone.SUCCESS,
    onRetry: () -> Unit,
    onExit: () -> Unit
) {
    val icon = when (tone) {
        ResultTone.SUCCESS -> Icons.Default.EmojiEvents
        ResultTone.NEUTRAL -> Icons.Default.CheckCircle
        ResultTone.FAILURE -> Icons.Default.SentimentDissatisfied
    }
    val iconTint = when (tone) {
        ResultTone.SUCCESS -> ThinkThemeExtras.colors.success
        ResultTone.NEUTRAL -> MaterialTheme.colorScheme.primary
        ResultTone.FAILURE -> MaterialTheme.colorScheme.error
    }
    val iconBg = when (tone) {
        ResultTone.SUCCESS -> ThinkThemeExtras.colors.successContainer
        ResultTone.NEUTRAL -> MaterialTheme.colorScheme.primaryContainer
        ResultTone.FAILURE -> MaterialTheme.colorScheme.errorContainer
    }

    val dialogScale = remember { Animatable(0.76f) }
    val dialogAlpha = remember { Animatable(0f) }
    val iconSpin = remember { Animatable(if (tone == ResultTone.SUCCESS) -180f else 0f) }
    val iconScale = remember { Animatable(0.4f) }

    LaunchedEffect(Unit) {
        launch { dialogAlpha.animateTo(1f, tween(180)) }
        launch {
            dialogScale.animateTo(
                1f,
                spring(dampingRatio = 0.56f, stiffness = Spring.StiffnessMedium)
            )
        }
        launch {
            iconScale.animateTo(
                1f,
                spring(dampingRatio = 0.42f, stiffness = Spring.StiffnessMediumLow)
            )
        }
        if (tone == ResultTone.SUCCESS) {
            launch {
                iconSpin.animateTo(
                    0f,
                    spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessLow)
                )
            }
        }
    }

    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    scaleX = dialogScale.value
                    scaleY = dialogScale.value
                    alpha = dialogAlpha.value
                }
                .then(
                    if (tone == ResultTone.FAILURE) Modifier.thinkErrorShake(title)
                    else Modifier
                )
                .testTag("game_result_dialog"),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 8.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier.size(104.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (tone == ResultTone.SUCCESS) {
                        BreathingWaveRings(
                            color = iconTint,
                            modifier = Modifier.fillMaxSize(),
                            ringCount = 2,
                            durationMs = 1500
                        )
                    }
                    Surface(
                        modifier = Modifier
                            .size(66.dp)
                            .graphicsLayer {
                                scaleX = iconScale.value
                                scaleY = iconScale.value
                                rotationZ = iconSpin.value
                            },
                        shape = CircleShape,
                        color = iconBg
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(icon, contentDescription = null, modifier = Modifier.size(34.dp), tint = iconTint)
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineMedium,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = feedbackMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(16.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    metrics.forEachIndexed { idx, metric ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .thinkStaggeredEntrance(idx, stepDelayMs = 45),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = metric.label,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = metric.value,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
                Spacer(Modifier.height(20.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onExit,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .thinkBouncePress(pressedScale = 0.94f)
                            .testTag("result_exit_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("خروج")
                    }
                    Button(
                        onClick = onRetry,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .thinkBouncePress(pressedScale = 0.94f)
                            .testTag("result_retry_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("تلاش دوباره")
                    }
                }
            }
        }
    }
}

@Composable
fun ExitConfirmDialog(
    onConfirmExit: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("خروج از بازی؟") },
        text = { Text("در صورت خروج، پیشرفت این دور ذخیره نخواهد شد.") },
        confirmButton = {
            Button(
                onClick = onConfirmExit,
                modifier = Modifier
                    .thinkBouncePress(pressedScale = 0.94f)
                    .testTag("confirm_exit_button")
            ) {
                Text("خروج")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .thinkBouncePress(pressedScale = 0.94f)
                    .testTag("cancel_exit_button")
            ) {
                Text("ادامه بازی")
            }
        }
    )
}
