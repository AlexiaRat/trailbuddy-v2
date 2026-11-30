package ro.pub.cs.systems.eim.trailbuddy.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import ro.pub.cs.systems.eim.trailbuddy.domain.geo.GeoMath
import ro.pub.cs.systems.eim.trailbuddy.domain.model.TrackPoint
import ro.pub.cs.systems.eim.trailbuddy.domain.stats.HikeFormat
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.SafeGreen
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.AlertRed
import kotlin.math.cos
import kotlin.math.max

@Composable
fun TrackCanvas(
    points: List<TrackPoint>,
    modifier: Modifier = Modifier,
    progress: Float = 1f,
    lineColor: Color = MaterialTheme.colorScheme.primary,
) {
    if (points.size < 2) {
        Box(modifier, contentAlignment = Alignment.Center) {
            Text("Inca nu sunt destule puncte GPS", style = MaterialTheme.typography.bodySmall)
        }
        return
    }
    Canvas(modifier) {
        val refLat = Math.toRadians(points.map { it.latitude }.average())
        val xs = points.map { it.longitude * cos(refLat) }
        val ys = points.map { it.latitude }
        val minX = xs.min()
        val maxX = xs.max()
        val minY = ys.min()
        val maxY = ys.max()
        val span = max(maxX - minX, maxY - minY).takeIf { it > 0 } ?: 1e-9
        val padding = 24f
        val scale = (minOf(size.width, size.height) - 2 * padding) / span.toFloat()
        val offsetX = (size.width - (maxX - minX).toFloat() * scale) / 2
        val offsetY = (size.height - (maxY - minY).toFloat() * scale) / 2

        fun project(i: Int) = Offset(
            x = offsetX + ((xs[i] - minX) * scale).toFloat(),

            y = size.height - offsetY - ((ys[i] - minY) * scale).toFloat(),
        )

        val visible = (points.size * progress.coerceIn(0f, 1f)).toInt().coerceAtLeast(2)
        val path = Path().apply {
            val first = project(0)
            moveTo(first.x, first.y)
            for (i in 1 until visible) {
                val p = project(i)
                lineTo(p.x, p.y)
            }
        }
        drawPath(path, lineColor, style = Stroke(width = 8f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawCircle(SafeGreen, radius = 12f, center = project(0))
        drawCircle(if (progress >= 1f) AlertRed else lineColor, radius = 12f, center = project(visible - 1))
    }
}

@Composable
fun ElevationChart(
    points: List<TrackPoint>,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.secondary,
) {
    val samples = remember(points) { elevationProfile(points) }

    if (samples.size < 2 || samples.last().first <= 0.0) {
        Box(modifier, contentAlignment = Alignment.Center) {
            Text("Fara date de altitudine", style = MaterialTheme.typography.bodySmall)
        }
        return
    }
    val minAlt = samples.minOf { it.second }
    val maxAlt = samples.maxOf { it.second }
    val total = samples.last().first
    Box(modifier) {
        Canvas(Modifier.matchParentSize()) {
            val altSpan = (maxAlt - minAlt).takeIf { it > 1 } ?: 1.0
            fun x(d: Double) = (d / total * size.width).toFloat()
            fun y(a: Double) = (size.height - (a - minAlt) / altSpan * size.height * 0.85 - size.height * 0.05).toFloat()
            val line = Path().apply {
                moveTo(x(samples[0].first), y(samples[0].second))
                samples.drop(1).forEach { (d, a) -> lineTo(x(d), y(a)) }
            }
            val fill = Path().apply {
                addPath(line)
                lineTo(size.width, size.height)
                lineTo(0f, size.height)
                close()
            }
            drawPath(fill, color.copy(alpha = 0.18f))
            drawPath(line, color, style = Stroke(width = 5f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
        Text(
            "${HikeFormat.formatElevation(maxAlt)} max · ${HikeFormat.formatElevation(minAlt)} min",
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.align(Alignment.TopStart),
        )
    }
}

private fun elevationProfile(points: List<TrackPoint>): List<Pair<Double, Double>> {
    val result = ArrayList<Pair<Double, Double>>(points.size)
    var distance = 0.0
    var previous: TrackPoint? = null
    for (p in points) {
        previous?.let { distance += GeoMath.distanceMeters(it, p) }
        previous = p
        p.altitude?.let { result += distance to it }
    }
    return result
}
