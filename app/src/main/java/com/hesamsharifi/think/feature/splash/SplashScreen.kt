package com.hesamsharifi.think.feature.splash

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hesamsharifi.think.R
import com.hesamsharifi.think.core.ui.ThinkMotion
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val SplashTopBlue = Color(0xFF176DC4)
private val SplashMidIndigo = Color(0xFF5A52CD)
private val SplashBottomPurple = Color(0xFF9A36D4)

/**
 * Ultra-fast (~1.1s) branded splash screen featuring an energetic elastic spin-in of the
 * official Think brain icon surrounded by 3 staggered concentric wave rings and twinkling sparkles.
 */
@Composable
fun AnimatedSplashScreen(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val iconScale = remember { Animatable(0.18f) }
    val iconRotation = remember { Animatable(-210f) }
    val waveProgress = remember { Animatable(0f) }
    val titleProgress = remember { Animatable(0f) }
    val exitProgress = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        // Phase 1: Energetic spin-in + wave burst launched concurrently
        launch {
            iconScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = 0.48f,
                    stiffness = 280f
                )
            )
        }
        launch {
            iconRotation.animateTo(
                targetValue = 0f,
                animationSpec = spring(
                    dampingRatio = 0.54f,
                    stiffness = 210f
                )
            )
        }
        launch {
            waveProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 960, easing = LinearOutSlowInEasing)
            )
        }
        launch {
            delay(220L)
            titleProgress.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = 0.62f,
                    stiffness = Spring.StiffnessMedium
                )
            )
        }
        // Hold briefly at peak crispness, then punchy scale-fade exit at ~1.1s total
        delay(860L)
        exitProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing)
        )
        onFinished()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                brush = Brush.linearGradient(
                    colors = listOf(SplashTopBlue, SplashMidIndigo, SplashBottomPurple),
                    start = Offset.Zero,
                    end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
                )
            )
            .graphicsLayer {
                val ex = exitProgress.value
                alpha = 1f - ex
                val sc = 1f + ex * 0.14f
                scaleX = sc
                scaleY = sc
            }
            .testTag("think_splash_screen"),
        contentAlignment = Alignment.Center
    ) {
        // Layered concentric wave rings + twinkling 4-point sparkles painted on Canvas
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height * 0.45f)
            val maxR = size.minDimension * 0.58f
            val baseR = size.minDimension * 0.17f
            val wp = waveProgress.value

            // Ambient soft glow disc directly behind brain artwork
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.30f * (1f - 0.3f * wp)),
                        Color(0xFFA7D8FF).copy(alpha = 0.12f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = baseR * 2.5f
                ),
                radius = baseR * 2.5f,
                center = center
            )

            // 3 staggered energetic wave rings expanding outward
            for (i in 0 until 3) {
                val delayFrac = i * 0.18f
                val local = ((wp - delayFrac) / (1f - delayFrac)).coerceIn(0f, 1f)
                if (local > 0f) {
                    val ringRadius = baseR + (maxR - baseR) * local
                    val ringAlpha = (1f - local) * (0.62f - i * 0.12f)
                    val strokePx = ((7.5f - i * 1.5f) * (1f - local * 0.6f)).dp.toPx()
                    drawCircle(
                        color = Color.White.copy(alpha = ringAlpha.coerceAtLeast(0f)),
                        radius = ringRadius,
                        center = center,
                        style = Stroke(width = strokePx)
                    )
                }
            }

            // Radiating 4-point sparkle bursts synced with wave expansion
            val sparkleAngles = doubleArrayOf(-0.65, -2.4, 0.55, 2.35, -1.55, 1.45, 0.05, 3.05)
            sparkleAngles.forEachIndexed { idx, angle ->
                val local = ((wp - (idx % 3) * 0.1f) / 0.85f).coerceIn(0f, 1f)
                val dist = baseR * 1.15f + (size.minDimension * (0.18f + (idx % 2) * 0.12f)) * local
                val sx = center.x + (cos(angle) * dist).toFloat()
                val sy = center.y + (sin(angle) * dist).toFloat()
                val starSize = ((if (idx % 2 == 0) 11f else 7f) * sin(local * PI).toFloat()).dp.toPx()
                if (starSize > 1f) {
                    val star = Path().apply {
                        moveTo(sx, sy - starSize)
                        quadraticTo(sx, sy, sx + starSize, sy)
                        quadraticTo(sx, sy, sx, sy + starSize)
                        quadraticTo(sx, sy, sx - starSize, sy)
                        quadraticTo(sx, sy, sx, sy - starSize)
                        close()
                    }
                    drawPath(
                        path = star,
                        color = Color.White.copy(alpha = (0.92f * sin(local * PI).toFloat()).coerceIn(0f, 1f))
                    )
                }
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.graphicsLayer {
                translationY = -20.dp.toPx()
            }
        ) {
            // Official provided Think brain icon with energetic elastic spin-in
            Box(
                modifier = Modifier
                    .size(144.dp)
                    .graphicsLayer {
                        scaleX = iconScale.value
                        scaleY = iconScale.value
                        rotationZ = iconRotation.value
                        shadowElevation = 22.dp.toPx()
                        shape = RoundedCornerShape(36.dp)
                        clip = true
                    },
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_think_brand),
                    contentDescription = "نشان رسمی Think",
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(36.dp))
                )
            }

            Spacer(Modifier.height(26.dp))

            val tp = titleProgress.value
            Text(
                text = "Think",
                fontSize = 42.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                modifier = Modifier.graphicsLayer {
                    alpha = tp.coerceIn(0f, 1f)
                    translationY = (1f - tp) * 32f
                    val sc = 0.85f + 0.15f * tp
                    scaleX = sc
                    scaleY = sc
                }
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "تمرین ذهن و حافظه",
                style = MaterialTheme.typography.titleMedium,
                color = Color.White.copy(alpha = 0.88f),
                modifier = Modifier.graphicsLayer {
                    alpha = tp.coerceIn(0f, 1f)
                    translationY = (1f - tp) * 24f
                }
            )
        }
    }
}
