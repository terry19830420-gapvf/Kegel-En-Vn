package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

/**
 * Respectful, educational animated torso mechanics diagram illustrating how
 * the Diaphragm (upper dome) and Pelvic Floor (lower hammock) move in harmony
 * with breath:
 *   cycle = 0f -> Exhale & Gentle Lift (both curves lift upward)
 *   cycle = 1f -> Inhale & Full Release (both curves soften downward & belly expands)
 */
@Composable
fun AnatomyMechanicsCanvas(
    playing: Boolean,
    slowMotion: Boolean,
    diaphragmLabel: String,
    pelvicFloorLabel: String,
    inhaleLabel: String,
    exhaleLabel: String,
    modifier: Modifier = Modifier
) {
    val terracotta = MaterialTheme.colorScheme.primary
    val sage = MaterialTheme.colorScheme.secondary
    val outline = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
    val bgTint = MaterialTheme.colorScheme.surfaceContainerLow

    val durationMs = if (slowMotion) 4600 else 2800
    val infinite = rememberInfiniteTransition(label = "anatomy_cycle")
    val animCycle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMs, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breath_wave"
    )
    val t = if (playing) animCycle else 0.5f
    val isInhaling = t > 0.5f
    val activeColor = if (isInhaling) sage else terracotta

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = bgTint,
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .padding(16.dp)
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(178.dp)
                        .align(Alignment.Center)
                ) {
                    val cx = size.width / 2f
                    val topY = size.height * 0.14f
                    val bottomY = size.height * 0.86f
                    val bodyHalfWidth = (size.width * 0.24f).coerceAtMost(105.dp.toPx())
                    val breathExpand = t * bodyHalfWidth * 0.18f

                    // Soft inner torso cavity pill
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                sage.copy(alpha = 0.08f + t * 0.09f),
                                terracotta.copy(alpha = 0.08f + (1f - t) * 0.11f)
                            )
                        ),
                        topLeft = Offset(cx - bodyHalfWidth - breathExpand, topY),
                        size = Size((bodyHalfWidth + breathExpand) * 2f, bottomY - topY),
                        cornerRadius = CornerRadius(bodyHalfWidth * 0.72f, bodyHalfWidth * 0.72f)
                    )

                    // Torso outline contour
                    drawRoundRect(
                        color = outline,
                        topLeft = Offset(cx - bodyHalfWidth - breathExpand, topY),
                        size = Size((bodyHalfWidth + breathExpand) * 2f, bottomY - topY),
                        cornerRadius = CornerRadius(bodyHalfWidth * 0.72f, bodyHalfWidth * 0.72f),
                        style = Stroke(width = 3f)
                    )

                    // Subtle side expansion arrows on inhale / gather on exhale
                    val arrowY = (topY + bottomY) * 0.50f
                    val sideOffset = bodyHalfWidth + breathExpand + 18.dp.toPx()
                    val arrowLen = 16.dp.toPx()
                    val dir = if (isInhaling) 1f else -1f
                    listOf(-1f, 1f).forEach { side ->
                        val startX = cx + side * sideOffset
                        val endX = startX + side * dir * arrowLen * 0.7f
                        drawLine(
                            color = activeColor.copy(alpha = 0.55f),
                            start = Offset(startX, arrowY),
                            end = Offset(endX, arrowY),
                            strokeWidth = 4f,
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            color = activeColor.copy(alpha = 0.55f),
                            start = Offset(startX, arrowY - 14.dp.toPx()),
                            end = Offset(endX, arrowY - 14.dp.toPx()),
                            strokeWidth = 3f,
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            color = activeColor.copy(alpha = 0.55f),
                            start = Offset(startX, arrowY + 14.dp.toPx()),
                            end = Offset(endX, arrowY + 14.dp.toPx()),
                            strokeWidth = 3f,
                            cap = StrokeCap.Round
                        )
                    }

                    // Upper Dome: DIAPHRAGM
                    // Lowers & flattens on Inhale (t=1), rises higher into dome on Exhale (t=0)
                    val diaphragmBaseY = topY + (bottomY - topY) * (0.27f + t * 0.08f)
                    val diaphragmArch = (1f - t * 0.45f) * 26.dp.toPx()
                    val dLeft = cx - bodyHalfWidth * 0.85f - breathExpand * 0.5f
                    val dRight = cx + bodyHalfWidth * 0.85f + breathExpand * 0.5f
                    val diaphragmPath = Path().apply {
                        moveTo(dLeft, diaphragmBaseY + 6.dp.toPx())
                        quadraticTo(cx, diaphragmBaseY - diaphragmArch, dRight, diaphragmBaseY + 6.dp.toPx())
                    }
                    drawPath(
                        path = diaphragmPath,
                        color = sage,
                        style = Stroke(width = 10f, cap = StrokeCap.Round)
                    )

                    // Lower Hammock: PELVIC FLOOR
                    // Softens downward on Inhale (t=1), lifts smoothly upward on Exhale (t=0)
                    val floorBaseY = bottomY - (bottomY - topY) * (0.14f + (1f - t) * 0.09f)
                    val floorDip = (t * 0.85f - 0.15f) * 26.dp.toPx()
                    val fLeft = cx - bodyHalfWidth * 0.78f
                    val fRight = cx + bodyHalfWidth * 0.78f
                    val floorPath = Path().apply {
                        moveTo(fLeft, floorBaseY - 4.dp.toPx())
                        quadraticTo(cx, floorBaseY + floorDip, fRight, floorBaseY - 4.dp.toPx())
                    }
                    drawPath(
                        path = floorPath,
                        color = terracotta,
                        style = Stroke(width = 12f, cap = StrokeCap.Round)
                    )

                    // Central harmony vertical dashed/glowing connector dots
                    val topMidY = diaphragmBaseY - diaphragmArch * 0.4f + 12.dp.toPx()
                    val botMidY = floorBaseY + floorDip * 0.4f - 12.dp.toPx()
                    val count = 4
                    for (i in 0..count) {
                        val frac = i.toFloat() / count
                        val y = topMidY + (botMidY - topMidY) * frac
                        drawCircle(
                            color = activeColor.copy(alpha = 0.35f + (1f - frac) * 0.25f),
                            radius = 4.dp.toPx(),
                            center = Offset(cx, y)
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = activeColor.copy(alpha = 0.15f),
                    modifier = Modifier.align(Alignment.BottomCenter)
                ) {
                    Text(
                        text = if (isInhaling) inhaleLabel else exhaleLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = activeColor,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SmallPhaseDot(color = sage, label = diaphragmLabel)
            Box(modifier = Modifier.padding(horizontal = 12.dp))
            SmallPhaseDot(color = terracotta, label = pelvicFloorLabel)
        }
    }
}
