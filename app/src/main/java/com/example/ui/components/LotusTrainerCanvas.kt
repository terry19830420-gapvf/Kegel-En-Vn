package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.PracticePhase
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Animated Lotus Pelvic Floor Visualizer.
 * - SQUEEZE: Petals softly gather inward & rise upward (warm terracotta glow + upward wave arcs).
 * - HOLD: Luminous steady bloom lifted high (warm honey-gold shimmer).
 * - RELAX: Petals gracefully bloom wide & soften downward (calm sage glow + downward wave arcs).
 */
@Composable
fun LotusTrainerCanvas(
    phase: PracticePhase,
    phaseProgress: Float,
    secondsRemaining: Int,
    centerSubtitle: String,
    isRunning: Boolean,
    accessibilityLabel: String,
    modifier: Modifier = Modifier
) {
    val terracotta = MaterialTheme.colorScheme.primary
    val honey = MaterialTheme.colorScheme.tertiary
    val sage = MaterialTheme.colorScheme.secondary
    val surfaceTrack = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
    val cream = MaterialTheme.colorScheme.surface

    val targetColor = when (phase) {
        PracticePhase.READY -> sage.copy(alpha = 0.85f)
        PracticePhase.SQUEEZE -> terracotta
        PracticePhase.HOLD -> honey
        PracticePhase.RELAX -> sage
        PracticePhase.COMPLETE -> honey
    }

    val phaseColor by animateColorAsState(
        targetValue = targetColor,
        animationSpec = tween(550, easing = FastOutSlowInEasing),
        label = "lotus_phase_color"
    )

    // Elevation: 0f = fully softened down (RELAX), 1f = gently lifted up (SQUEEZE / HOLD)
    val targetLift = when (phase) {
        PracticePhase.READY -> 0.25f
        PracticePhase.SQUEEZE -> (0.15f + phaseProgress * 0.85f).coerceIn(0f, 1f)
        PracticePhase.HOLD -> 1f
        PracticePhase.RELAX -> (1f - phaseProgress).coerceIn(0f, 1f)
        PracticePhase.COMPLETE -> 0.5f
    }

    val animatedLift by animateFloatAsState(
        targetValue = targetLift,
        animationSpec = tween(durationMillis = if (isRunning) 180 else 500, easing = FastOutSlowInEasing),
        label = "lotus_lift"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "lotus_shimmer")
    val ambientPulse by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ambient_pulse"
    )

    val holdBreath by infiniteTransition.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "hold_breath"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 320.dp)
            .aspectRatio(1f)
            .semantics { contentDescription = accessibilityLabel }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val maxR = size.minDimension / 2f
            val strokePx = maxR * 0.045f

            // Outer ambient halo glow
            val haloScale = 0.82f + (1f - animatedLift) * 0.14f + holdBreath * 0.025f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        phaseColor.copy(alpha = 0.24f),
                        phaseColor.copy(alpha = 0.07f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = maxR * haloScale
                ),
                radius = maxR * haloScale,
                center = center
            )

            // Outer progress ring track
            val trackRadius = maxR * 0.88f
            drawCircle(
                color = surfaceTrack,
                radius = trackRadius,
                center = center,
                style = Stroke(width = strokePx)
            )

            // Active progress arc
            val sweep = when (phase) {
                PracticePhase.READY -> 0f
                PracticePhase.COMPLETE -> 360f
                else -> (phaseProgress.coerceIn(0f, 1f)) * 360f
            }
            if (sweep > 0f) {
                drawArc(
                    color = phaseColor,
                    startAngle = -90f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = Offset(center.x - trackRadius, center.y - trackRadius),
                    size = Size(trackRadius * 2f, trackRadius * 2f),
                    style = Stroke(width = strokePx * 1.15f, cap = StrokeCap.Round)
                )
            }

            // Flowing wave guides indicating direction (upward on Lift, downward on Release)
            if (phase == PracticePhase.SQUEEZE || phase == PracticePhase.RELAX) {
                val upward = phase == PracticePhase.SQUEEZE
                for (i in 0..1) {
                    val t = (ambientPulse + i * 0.5f) % 1f
                    val yOffset = if (upward) {
                        maxR * 0.50f - t * maxR * 0.92f
                    } else {
                        -maxR * 0.42f + t * maxR * 0.92f
                    }
                    val arcAlpha = sin(t * PI).toFloat() * 0.40f
                    val waveWidth = maxR * (0.42f + (1f - t) * 0.14f)
                    val arcPath = Path().apply {
                        val y = center.y + yOffset
                        val curve = if (upward) -maxR * 0.10f else maxR * 0.10f
                        moveTo(center.x - waveWidth, y)
                        quadraticTo(center.x, y + curve, center.x + waveWidth, y)
                    }
                    drawPath(
                        path = arcPath,
                        color = phaseColor.copy(alpha = arcAlpha),
                        style = Stroke(width = strokePx * 0.55f, cap = StrokeCap.Round)
                    )
                }
            }

            // Lotus blossom center shifts softly upward when lifted, downward when softened
            val verticalShift = (0.5f - animatedLift) * maxR * 0.13f
            val lotusCenter = Offset(center.x, center.y + verticalShift)

            // Petal spread angle tightens gracefully on Lift and blooms open on Release
            val petalSpread = 1f - animatedLift * 0.34f
            val outerLength = maxR * (0.46f + (1f - animatedLift) * 0.08f)
            val outerWidth = maxR * (0.19f + (1f - animatedLift) * 0.03f)

            // Back petal layer (7 softly fanning petals)
            val backAngles = listOf(-68f, -45f, -22f, 0f, 22f, 45f, 68f)
            backAngles.forEach { baseAngle ->
                val angle = baseAngle * petalSpread
                rotate(degrees = angle, pivot = lotusCenter) {
                    drawLotusPetal(
                        base = lotusCenter.copy(y = lotusCenter.y + maxR * 0.16f),
                        length = outerLength * (1f - kotlin.math.abs(baseAngle) / 240f),
                        width = outerWidth * 0.92f,
                        fill = phaseColor.copy(alpha = 0.22f + animatedLift * 0.14f),
                        stroke = phaseColor.copy(alpha = 0.42f)
                    )
                }
            }

            // Front petal layer (5 luminous sculpted petals)
            val frontAngles = listOf(-42f, -21f, 0f, 21f, 42f)
            frontAngles.forEach { baseAngle ->
                val angle = baseAngle * petalSpread
                rotate(degrees = angle, pivot = lotusCenter) {
                    drawLotusPetal(
                        base = lotusCenter.copy(y = lotusCenter.y + maxR * 0.14f),
                        length = outerLength * 0.88f * (1f - kotlin.math.abs(baseAngle) / 180f),
                        width = outerWidth,
                        fill = cream.copy(alpha = 0.72f),
                        stroke = phaseColor.copy(alpha = 0.78f)
                    )
                }
            }

            // Glowing inner sanctuary orb holding the countdown
            val orbRadius = maxR * (0.31f + (if (phase == PracticePhase.HOLD) holdBreath * 0.015f else 0f))
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        cream,
                        cream.copy(alpha = 0.95f),
                        phaseColor.copy(alpha = 0.18f)
                    ),
                    center = lotusCenter,
                    radius = orbRadius * 1.15f
                ),
                radius = orbRadius,
                center = lotusCenter
            )
            drawCircle(
                color = phaseColor.copy(alpha = 0.55f),
                radius = orbRadius,
                center = lotusCenter,
                style = Stroke(width = strokePx * 0.45f)
            )
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = when (phase) {
                    PracticePhase.READY -> "•"
                    PracticePhase.COMPLETE -> "✓"
                    else -> secondsRemaining.coerceAtLeast(1).toString()
                },
                style = MaterialTheme.typography.displayLarge.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontFeatureSettings = "tnum"
                ),
                color = phaseColor
            )
            if (centerSubtitle.isNotBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = centerSubtitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

private fun DrawScope.drawLotusPetal(
    base: Offset,
    length: Float,
    width: Float,
    fill: Color,
    stroke: Color
) {
    val tip = Offset(base.x, base.y - length)
    val path = Path().apply {
        moveTo(base.x, base.y)
        cubicTo(
            base.x - width, base.y - length * 0.28f,
            base.x - width * 0.85f, base.y - length * 0.78f,
            tip.x, tip.y
        )
        cubicTo(
            base.x + width * 0.85f, base.y - length * 0.78f,
            base.x + width, base.y - length * 0.28f,
            base.x, base.y
        )
        close()
    }
    drawPath(path = path, color = fill)
    drawPath(
        path = path,
        color = stroke,
        style = Stroke(width = 2.5f, cap = StrokeCap.Round)
    )
}
