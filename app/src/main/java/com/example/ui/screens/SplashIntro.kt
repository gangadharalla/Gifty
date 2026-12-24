package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun SplashIntro(
    onFinished: () -> Unit,
) {
    val logoScale = remember { Animatable(0.35f) }
    val logoAlpha = remember { Animatable(0f) }
    val titleAlpha = remember { Animatable(0f) }
    val titleOffsetY = remember { Animatable(32f) }
    val taglineAlpha = remember { Animatable(0f) }
    val ringExpand = remember { Animatable(0.6f) }

    val infinite = rememberInfiniteTransition(label = "splash_shimmer")
    val twinkle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 6.28318f,
        animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Restart),
        label = "twinkle"
    )
    val floatY by infinite.animateFloat(
        initialValue = -6f,
        targetValue = 6f,
        animationSpec = infiniteRepeatable(tween(1500, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "float"
    )

    LaunchedEffect(Unit) {
        launch { logoAlpha.animateTo(1f, tween(380)) }
        launch {
            logoScale.animateTo(
                1f,
                spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow)
            )
        }
        launch { ringExpand.animateTo(1.55f, tween(1350, easing = FastOutSlowInEasing)) }
        delay(320)
        launch { titleAlpha.animateTo(1f, tween(480)) }
        launch { titleOffsetY.animateTo(0f, tween(520, easing = FastOutSlowInEasing)) }
        delay(280)
        launch { taglineAlpha.animateTo(1f, tween(520)) }
        delay(1250)
        onFinished()
    }

    val gold = Color(0xFFE9C893)
    val deepPlum = Color(0xFF2B0D1B)
    val richBerry = Color(0xFF561D35)
    val roseGlow = Color(0xFF8B3B58)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(roseGlow.copy(alpha = 0.72f), richBerry, deepPlum),
                    radius = 900f
                )
            )
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() }
            ) { onFinished() },
        contentAlignment = Alignment.Center
    ) {
        // Animated sparkles & expanding halo rings
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height / 2f - 40f

            drawCircle(
                color = gold.copy(alpha = (0.35f * (1.6f - ringExpand.value)).coerceIn(0f, 0.35f)),
                radius = 150.dp.toPx() * ringExpand.value,
                center = Offset(cx, cy),
                style = Stroke(width = 2.5f)
            )
            drawCircle(
                color = Color(0xFFF5C4D0).copy(alpha = (0.28f * (1.6f - ringExpand.value)).coerceIn(0f, 0.28f)),
                radius = 115.dp.toPx() * ringExpand.value,
                center = Offset(cx, cy),
                style = Stroke(width = 2f)
            )

            // Twinkling four-point golden stars orbiting the gift box
            val starAngles = listOf(0.3f, 1.15f, 2.05f, 2.9f, 3.8f, 4.75f, 5.55f)
            val starRadii = listOf(122f, 146f, 118f, 150f, 128f, 142f, 132f)
            starAngles.forEachIndexed { idx, baseAngle ->
                val dist = starRadii[idx].dp.toPx()
                val angle = baseAngle + twinkle * 0.06f * if (idx % 2 == 0) 1f else -1f
                val sx = cx + cos(angle) * dist
                val sy = cy + sin(angle) * dist * 0.88f
                val pulse = 0.45f + 0.55f * ((sin(twinkle * 2f + idx * 1.1f) + 1f) / 2f)
                val arm = (6.dp.toPx() + (idx % 3) * 3.dp.toPx()) * pulse
                val path = Path().apply {
                    moveTo(sx, sy - arm)
                    quadraticTo(sx, sy, sx + arm, sy)
                    quadraticTo(sx, sy, sx, sy + arm)
                    quadraticTo(sx, sy, sx - arm, sy)
                    quadraticTo(sx, sy, sx, sy - arm)
                    close()
                }
                drawPath(path, color = gold.copy(alpha = 0.4f + 0.6f * pulse))
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 32.dp)
        ) {
            // Animated luxury gift crest
            Box(
                modifier = Modifier
                    .scale(logoScale.value)
                    .alpha(logoAlpha.value)
                    .graphicsLayer { translationY = floatY },
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(38.dp),
                    color = Color(0xFF421627),
                    shadowElevation = 24.dp,
                    modifier = Modifier.size(144.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.gifty_rich_icon_clean),
                        contentDescription = "GIFTY logo animation",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(38.dp))
                    )
                }
            }

            Spacer(Modifier.height(28.dp))

            // Wordmark kinetic reveal
            Text(
                text = "GIFTY",
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = 48.sp,
                    letterSpacing = 10.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = Color(0xFFFFF4EA),
                modifier = Modifier
                    .alpha(titleAlpha.value)
                    .graphicsLayer { translationY = titleOffsetY.value }
            )

            Spacer(Modifier.height(10.dp))

            // Golden divider shimmer line
            Box(
                modifier = Modifier
                    .alpha(taglineAlpha.value)
                    .fillMaxWidth(0.45f)
                    .height(1.5.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color.Transparent, gold, Color.Transparent)
                        )
                    )
            )

            Spacer(Modifier.height(12.dp))

            Text(
                text = "DESCRIBE  •  CHECK  •  BUY",
                style = MaterialTheme.typography.labelLarge.copy(
                    letterSpacing = 3.sp,
                    fontWeight = FontWeight.Medium
                ),
                color = gold.copy(alpha = 0.94f),
                modifier = Modifier.alpha(taglineAlpha.value)
            )

            Spacer(Modifier.height(48.dp))

            Text(
                text = "Tap to skip",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.45f * taglineAlpha.value)
            )
        }
    }
}
