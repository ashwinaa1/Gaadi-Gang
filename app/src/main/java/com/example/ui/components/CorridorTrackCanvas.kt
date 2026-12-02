package com.example.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.CorridorWaypoint
import com.example.ui.theme.AmberGlow
import com.example.ui.theme.BrightTeal
import com.example.ui.theme.DeepNavy

@Composable
fun CorridorTrackCanvas(
    originLabel: String,
    destinationLabel: String,
    currentWaypoint: String,
    progress: Double,
    etaMinutes: Long,
    lat: Double,
    lng: Double,
    waypoints: List<CorridorWaypoint>,
    modifier: Modifier = Modifier,
) {
    val clampedProgress = progress.toFloat().coerceIn(0f, 1f)
    val transition = rememberInfiniteTransition(label = "beacon_pulse")
    val pulseRadius by transition.animateFloat(
        initialValue = 12f,
        targetValue = 28f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200),
            repeatMode = RepeatMode.Restart,
        ),
        label = "pulse_radius",
    )
    val pulseAlpha by transition.animateFloat(
        initialValue = 0.55f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200),
            repeatMode = RepeatMode.Restart,
        ),
        label = "pulse_alpha",
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(DeepNavy, Color(0xFF0E3258))
                ),
                shape = RoundedCornerShape(20.dp),
            )
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "LIVE CORRIDOR TELEMETRY",
                    style = MaterialTheme.typography.labelSmall,
                    color = BrightTeal,
                )
                Text(
                    text = currentWaypoint.ifBlank { originLabel },
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = BrightTeal.copy(alpha = 0.18f),
            ) {
                Text(
                    text = if (clampedProgress >= 0.99f) "ARRIVED" else "ETA ${etaMinutes}m",
                    style = MaterialTheme.typography.labelSmall,
                    color = BrightTeal,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
                .background(Color.White.copy(alpha = 0.05f), RoundedCornerShape(16.dp))
                .padding(horizontal = 14.dp, vertical = 12.dp),
        ) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val w = size.width
                val h = size.height
                val startX = 24f
                val endX = w - 24f
                val span = (endX - startX).coerceAtLeast(1f)

                fun pointAt(t: Float): Offset {
                    val x = startX + span * t
                    val wave = kotlin.math.sin(t * Math.PI * 1.5).toFloat() * (h * 0.22f)
                    val y = (h * 0.52f) - wave
                    return Offset(x, y)
                }

                // Subtle grid lines
                for (i in 1..3) {
                    val y = h * (i / 4f)
                    drawLine(
                        color = Color.White.copy(alpha = 0.06f),
                        start = Offset(0f, y),
                        end = Offset(w, y),
                        strokeWidth = 1.5f,
                    )
                }

                // Full corridor base path (dashed)
                val fullPath = Path().apply {
                    val steps = 36
                    for (i in 0..steps) {
                        val pt = pointAt(i / steps.toFloat())
                        if (i == 0) moveTo(pt.x, pt.y) else lineTo(pt.x, pt.y)
                    }
                }
                drawPath(
                    path = fullPath,
                    color = Color.White.copy(alpha = 0.28f),
                    style = Stroke(
                        width = 6f,
                        cap = StrokeCap.Round,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f)),
                    ),
                )

                // Completed path (solid teal)
                val activeSteps = (36 * clampedProgress).toInt().coerceAtLeast(1)
                if (clampedProgress > 0f) {
                    val activePath = Path().apply {
                        for (i in 0..activeSteps) {
                            val t = (i / 36f).coerceAtMost(clampedProgress)
                            val pt = pointAt(t)
                            if (i == 0) moveTo(pt.x, pt.y) else lineTo(pt.x, pt.y)
                        }
                        val endPt = pointAt(clampedProgress)
                        lineTo(endPt.x, endPt.y)
                    }
                    drawPath(
                        path = activePath,
                        color = BrightTeal,
                        style = Stroke(width = 8f, cap = StrokeCap.Round),
                    )
                }

                // Waypoint markers
                waypoints.forEach { wp ->
                    val t = wp.progress.toFloat().coerceIn(0f, 1f)
                    val pt = pointAt(t)
                    val passed = t <= clampedProgress + 0.02f
                    drawCircle(
                        color = if (passed) BrightTeal else Color.White.copy(alpha = 0.45f),
                        radius = 7f,
                        center = pt,
                    )
                }

                // Live vehicle beacon
                val carPt = pointAt(clampedProgress)
                drawCircle(
                    color = AmberGlow.copy(alpha = pulseAlpha),
                    radius = pulseRadius,
                    center = carPt,
                )
                drawCircle(
                    color = Color.White,
                    radius = 12f,
                    center = carPt,
                )
                drawCircle(
                    color = AmberGlow,
                    radius = 8f,
                    center = carPt,
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = originLabel,
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.8f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = String.format("%.3f°N, %.3f°E", lat, lng),
                style = MaterialTheme.typography.labelSmall,
                color = AmberGlow,
                modifier = Modifier.padding(horizontal = 8.dp),
            )
            Text(
                text = destinationLabel,
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.8f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
