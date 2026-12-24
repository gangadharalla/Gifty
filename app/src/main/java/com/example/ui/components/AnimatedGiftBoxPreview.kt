package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlin.math.sin

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AnimatedGiftBoxPreview(
    wrapName: String,
    boxBaseColor: Color,
    ribbonName: String,
    ribbonColor: Color,
    occasion: String,
    items: List<String>,
    isLidOpen: Boolean,
    onToggleLid: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val animatedBox by animateColorAsState(boxBaseColor, tween(420), label = "box_color")
    val animatedRibbon by animateColorAsState(ribbonColor, tween(420), label = "ribbon_color")

    val lidLift by animateFloatAsState(
        targetValue = if (isLidOpen) 1f else 0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "lid_lift"
    )

    val infinite = rememberInfiniteTransition(label = "box_idle")
    val bob by infinite.animateFloat(
        initialValue = -3f,
        targetValue = 3f,
        animationSpec = infiniteRepeatable(tween(2000, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "bob"
    )
    val shimmer by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 6.28318f,
        animationSpec = infiniteRepeatable(tween(2800, easing = FastOutSlowInEasing), RepeatMode.Restart),
        label = "shimmer"
    )

    val sideShadow = lerp(animatedBox, Color.Black, 0.18f)
    val lidHighlight = lerp(animatedBox, Color.White, 0.18f)
    val ribbonLight = lerp(animatedRibbon, Color.White, 0.28f)
    val ribbonDark = lerp(animatedRibbon, Color.Black, 0.2f)

    Surface(
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .clickable { onToggleLid() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            animatedBox.copy(alpha = 0.22f),
                            MaterialTheme.colorScheme.surfaceContainerLow
                        )
                    )
                )
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = wrapName,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "$ribbonName ribbon · $occasion",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    shape = RoundedCornerShape(100.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = if (isLidOpen) Icons.Outlined.Lock else Icons.Filled.LockOpen,
                            contentDescription = if (isLidOpen) "Close lid" else "Open lid",
                            modifier = Modifier.size(14.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = if (isLidOpen) "Close lid" else "Open box",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(190.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cx = size.width / 2f
                    val baseY = size.height * 0.66f + bob
                    val boxW = minOf(size.width * 0.56f, 220.dp.toPx())
                    val boxH = 86.dp.toPx()
                    val lidH = 26.dp.toPx()
                    val frontLeft = cx - boxW / 2f
                    val bodyTop = baseY - boxH / 2f

                    // Soft floor shadow
                    drawOval(
                        color = Color.Black.copy(alpha = 0.16f - 0.04f * lidLift),
                        topLeft = Offset(cx - boxW * 0.56f, bodyTop + boxH - 4.dp.toPx()),
                        size = Size(boxW * 1.12f, 20.dp.toPx())
                    )

                    // Inner velvet glow when lid opens
                    if (lidLift > 0.05f) {
                        drawOval(
                            brush = Brush.radialGradient(
                                colors = listOf(Color(0xFFFFE9BA).copy(alpha = 0.72f * lidLift), Color.Transparent),
                                center = Offset(cx, bodyTop),
                                radius = boxW * 0.55f
                            ),
                            topLeft = Offset(cx - boxW * 0.55f, bodyTop - 42.dp.toPx()),
                            size = Size(boxW * 1.1f, 84.dp.toPx())
                        )
                    }

                    // Box interior cavity when open
                    drawRoundRect(
                        color = lerp(animatedBox, Color.Black, 0.35f),
                        topLeft = Offset(frontLeft + 6.dp.toPx(), bodyTop - 8.dp.toPx()),
                        size = Size(boxW - 12.dp.toPx(), 18.dp.toPx()),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                    )

                    // Box body main face with gradient shading
                    drawRoundRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(sideShadow, animatedBox, lidHighlight, animatedBox, sideShadow),
                            startX = frontLeft,
                            endX = frontLeft + boxW
                        ),
                        topLeft = Offset(frontLeft, bodyTop),
                        size = Size(boxW, boxH),
                        cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx())
                    )

                    // Subtle side fold highlight
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.08f),
                        topLeft = Offset(frontLeft + 10.dp.toPx(), bodyTop + 6.dp.toPx()),
                        size = Size(boxW * 0.14f, boxH - 12.dp.toPx()),
                        cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                    )

                    // Vertical satin ribbon band on body
                    val ribbonW = 24.dp.toPx()
                    drawRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(ribbonDark, animatedRibbon, ribbonLight, animatedRibbon, ribbonDark),
                            startX = cx - ribbonW / 2f,
                            endX = cx + ribbonW / 2f
                        ),
                        topLeft = Offset(cx - ribbonW / 2f, bodyTop),
                        size = Size(ribbonW, boxH)
                    )

                    // Horizontal satin ribbon band on body
                    val hRibbonH = 14.dp.toPx()
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(ribbonLight, animatedRibbon, ribbonDark),
                            startY = bodyTop + boxH * 0.45f,
                            endY = bodyTop + boxH * 0.45f + hRibbonH
                        ),
                        topLeft = Offset(frontLeft, bodyTop + boxH * 0.45f),
                        size = Size(boxW, hRibbonH)
                    )

                    // Animated Lid + Sculpted Double Bow
                    val lidOffsetY = -lidLift * 54.dp.toPx()
                    val lidOffsetX = lidLift * 18.dp.toPx()
                    val lidAngle = -lidLift * 16f
                    val lidLeft = frontLeft - 8.dp.toPx() + lidOffsetX
                    val lidW = boxW + 16.dp.toPx()
                    val lidTop = bodyTop - lidH + 6.dp.toPx() + lidOffsetY

                    rotate(degrees = lidAngle, pivot = Offset(cx + lidOffsetX, lidTop + lidH / 2f)) {
                        // Lid shadow under rim
                        drawRoundRect(
                            color = Color.Black.copy(alpha = 0.22f * (1f - lidLift * 0.5f)),
                            topLeft = Offset(lidLeft + 4.dp.toPx(), lidTop + lidH - 2.dp.toPx()),
                            size = Size(lidW - 8.dp.toPx(), 7.dp.toPx()),
                            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                        )

                        // Lid slab
                        drawRoundRect(
                            brush = Brush.horizontalGradient(
                                colors = listOf(sideShadow, lidHighlight, animatedBox, sideShadow),
                                startX = lidLeft,
                                endX = lidLeft + lidW
                            ),
                            topLeft = Offset(lidLeft, lidTop),
                            size = Size(lidW, lidH),
                            cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
                        )

                        // Lid center ribbon
                        drawRect(
                            brush = Brush.horizontalGradient(
                                colors = listOf(ribbonDark, ribbonLight, animatedRibbon, ribbonDark),
                                startX = cx + lidOffsetX - ribbonW / 2f,
                                endX = cx + lidOffsetX + ribbonW / 2f
                            ),
                            topLeft = Offset(cx + lidOffsetX - ribbonW / 2f, lidTop),
                            size = Size(ribbonW, lidH)
                        )

                        // Sculpted left & right bow loops
                        val bowCenterX = cx + lidOffsetX
                        val bowBaseY = lidTop + 2.dp.toPx()
                        val leftLoop = Path().apply {
                            moveTo(bowCenterX, bowBaseY)
                            cubicTo(
                                bowCenterX - 36.dp.toPx(), bowBaseY - 38.dp.toPx(),
                                bowCenterX - 58.dp.toPx(), bowBaseY - 4.dp.toPx(),
                                bowCenterX - 6.dp.toPx(), bowBaseY
                            )
                            close()
                        }
                        val rightLoop = Path().apply {
                            moveTo(bowCenterX, bowBaseY)
                            cubicTo(
                                bowCenterX + 36.dp.toPx(), bowBaseY - 38.dp.toPx(),
                                bowCenterX + 58.dp.toPx(), bowBaseY - 4.dp.toPx(),
                                bowCenterX + 6.dp.toPx(), bowBaseY
                            )
                            close()
                        }
                        drawPath(leftLoop, brush = Brush.linearGradient(listOf(ribbonLight, animatedRibbon, ribbonDark)))
                        drawPath(rightLoop, brush = Brush.linearGradient(listOf(ribbonLight, animatedRibbon, ribbonDark)))

                        // Center knot
                        drawRoundRect(
                            brush = Brush.verticalGradient(listOf(ribbonLight, animatedRibbon)),
                            topLeft = Offset(bowCenterX - 10.dp.toPx(), bowBaseY - 12.dp.toPx()),
                            size = Size(20.dp.toPx(), 16.dp.toPx()),
                            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                        )
                    }

                    // Twinkling golden sparkles around box
                    val sparkles = listOf(
                        Offset(cx - boxW * 0.62f, bodyTop - 16.dp.toPx()),
                        Offset(cx + boxW * 0.60f, bodyTop - 24.dp.toPx()),
                        Offset(cx + boxW * 0.66f, bodyTop + 24.dp.toPx()),
                        Offset(cx - boxW * 0.58f, bodyTop + 34.dp.toPx()),
                    )
                    sparkles.forEachIndexed { idx, pt ->
                        val pulse = 0.45f + 0.55f * ((sin(shimmer + idx * 1.4f) + 1f) / 2f)
                        val r = (3.5.dp.toPx() + (idx % 2) * 2.dp.toPx()) * pulse
                        drawCircle(Color(0xFFE9C893).copy(alpha = (0.35f + 0.5f * lidLift) * pulse), r, pt)
                    }
                }
            }

            // Selected items displayed right on / inside the gift box preview
            AnimatedVisibility(
                visible = items.isNotEmpty(),
                enter = fadeIn(tween(260)) + scaleIn(initialScale = 0.92f)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = if (isLidOpen) "Inside your box (${items.size}):" else "Packed inside (${items.size} items):",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.SemiBold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items.take(8).forEach { title ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                border = BorderStroke(1.dp, animatedRibbon.copy(alpha = 0.45f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(animatedRibbon)
                                    )
                                    Icon(
                                        Icons.Filled.CardGiftcard,
                                        contentDescription = null,
                                        modifier = Modifier.size(13.dp),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = title.take(24),
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (items.isEmpty()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "Tap the box to open or close · Add items below to see them packed inside",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
