package com.hesamsharifi.think.core.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import kotlinx.coroutines.delay

/**
 * Shared GPU-accelerated spring and physics motion kit for Think.
 */
object ThinkMotion {
    const val SPLASH_TOTAL_MS = 1120L

    fun <T> bouncySpring(
        dampingRatio: Float = 0.56f,
        stiffness: Float = Spring.StiffnessMediumLow
    ) = spring<T>(dampingRatio = dampingRatio, stiffness = stiffness)

    fun <T> snappySpring() = spring<T>(
        dampingRatio = Spring.DampingRatioMediumBouncy,
        stiffness = Spring.StiffnessMedium
    )
}

/**
 * Tactile spring compression + bouncy rebound for cards, buttons, and tiles.
 * Never consumes pointer events so underlying clickable/ripple continues working normally.
 */
fun Modifier.thinkBouncePress(
    pressedScale: Float = 0.94f,
    interactionSource: MutableInteractionSource? = null
): Modifier = composed {
    if (interactionSource != null) {
        val isPressed by interactionSource.collectIsPressedAsState()
        val scale by animateFloatAsState(
            targetValue = if (isPressed) pressedScale else 1f,
            animationSpec = ThinkMotion.bouncySpring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMedium),
            label = "bounce_press_is"
        )
        this.graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
    } else {
        var pressed by remember { mutableStateOf(false) }
        val scale by animateFloatAsState(
            targetValue = if (pressed) pressedScale else 1f,
            animationSpec = ThinkMotion.bouncySpring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMedium),
            label = "bounce_press_ptr"
        )
        this
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .pointerInput(Unit) {
                while (true) {
                    awaitPointerEventScope {
                        awaitFirstDown(requireUnconsumed = false)
                        pressed = true
                        waitForUpOrCancellation()
                        pressed = false
                    }
                }
            }
    }
}

/**
 * Smooth staggered entrance for list cards/headers using GPU transforms only.
 * Caps stagger delay tightly so fast scrolling stays smooth and responsive.
 */
fun Modifier.thinkStaggeredEntrance(
    index: Int,
    stepDelayMs: Int = 38,
    maxStaggerSteps: Int = 7
): Modifier = composed {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        val waitMs = (index.coerceAtMost(maxStaggerSteps) * stepDelayMs).toLong()
        if (waitMs > 0L) delay(waitMs)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = 0.68f,
                stiffness = Spring.StiffnessMediumLow
            )
        )
    }
    this.graphicsLayer {
        val p = progress.value
        alpha = p.coerceIn(0f, 1f)
        translationY = (1f - p) * 34f
        val sc = 0.93f + 0.07f * p
        scaleX = sc
        scaleY = sc
    }
}

/**
 * Snappy damped horizontal spring shake whenever [trigger] changes to a non-null/true error state.
 */
fun Modifier.thinkErrorShake(trigger: Any?): Modifier = composed {
    val offsetX = remember { Animatable(0f) }
    LaunchedEffect(trigger) {
        if (trigger != null && trigger != false && trigger != -1) {
            offsetX.snapTo(0f)
            val peaks = floatArrayOf(18f, -15f, 11f, -8f, 4f, 0f)
            for (peak in peaks) {
                offsetX.animateTo(peak, tween(durationMillis = 42, easing = FastOutSlowInEasing))
            }
        }
    }
    this.graphicsLayer { translationX = offsetX.value }
}

/**
 * Energetic scale-pop animation when a score, counter, or badge text changes.
 */
@Composable
fun AnimatedScoreText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
    color: Color = Color.Unspecified,
    fontWeight: FontWeight? = null
) {
    AnimatedContent(
        targetState = text,
        modifier = modifier,
        transitionSpec = {
            (scaleIn(ThinkMotion.bouncySpring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMedium)) +
                slideInVertically { -it / 3 } + fadeIn(tween(120)))
                .togetherWith(scaleOut(tween(90), targetScale = 0.8f) + fadeOut(tween(90)))
        },
        label = "score_pop"
    ) { value ->
        Text(
            text = value,
            style = style,
            color = color,
            fontWeight = fontWeight
        )
    }
}

/**
 * Smooth concentric breathing wave rings painted on Canvas behind focal badges/buttons.
 */
@Composable
fun BreathingWaveRings(
    color: Color,
    modifier: Modifier = Modifier,
    ringCount: Int = 2,
    durationMs: Int = 1800
) {
    val transition = rememberInfiniteTransition(label = "wave_rings")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = durationMs, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_phase"
    )
    Box(modifier = modifier) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val baseRadius = size.minDimension * 0.34f
            val maxExtra = size.minDimension * 0.24f
            for (i in 0 until ringCount) {
                val p = (phase + i.toFloat() / ringCount) % 1f
                val alpha = (1f - p) * 0.38f
                val r = baseRadius + maxExtra * p
                drawCircle(
                    color = color.copy(alpha = alpha),
                    radius = r,
                    style = Stroke(width = (3.5f - p * 2f).coerceAtLeast(1f) * density)
                )
            }
        }
    }
}

/**
 * Pop-in entrance container for active game boards, questions, and panels.
 */
@Composable
fun ExpressivePopContent(
    key: Any?,
    modifier: Modifier = Modifier,
    content: @Composable (Any?) -> Unit
) {
    AnimatedContent(
        targetState = key,
        modifier = modifier,
        transitionSpec = {
            (scaleIn(ThinkMotion.snappySpring(), initialScale = 0.86f) + fadeIn(tween(150)))
                .togetherWith(scaleOut(tween(100), targetScale = 1.06f) + fadeOut(tween(100)))
        },
        label = "expressive_pop"
    ) { target ->
        content(target)
    }
}
