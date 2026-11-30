package ro.pub.cs.systems.eim.trailbuddy.ui.onboarding

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import ro.pub.cs.systems.eim.trailbuddy.ui.components.rememberReducedMotion
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.ForestDark
import ro.pub.cs.systems.eim.trailbuddy.ui.theme.TrailOrange
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val Line = Color.White.copy(alpha = 0.12f)
private val Soft = Color.White.copy(alpha = 0.85f)

private fun Modifier.contours(cx: Float, cy: Float, rings: Int, reach: Float): Modifier = drawWithCache {
    val center = Offset(size.width * cx, size.height * cy)
    val maxRadius = size.minDimension * reach
    val steps = 64
    val paths = (1..rings).map { ring ->
        val base = maxRadius * ring / rings
        Path().apply {
            for (i in 0..steps) {
                val a = i.toFloat() / steps * 2f * PI.toFloat()
                val r = base * (1f + 0.07f * sin(3f * a + ring) + 0.04f * sin(5f * a - ring * 0.7f))
                val x = center.x + r * cos(a)
                val y = center.y + r * sin(a) * 0.8f
                if (i == 0) moveTo(x, y) else lineTo(x, y)
            }
            close()
        }
    }
    val stroke = Stroke(width = 1.2.dp.toPx())
    onDrawBehind {
        paths.forEach { drawPath(it, Line, style = stroke) }
    }
}

@Composable
fun RouteIllustration(active: Boolean, modifier: Modifier = Modifier) {
    val reduced = rememberReducedMotion()
    val progress = remember { Animatable(if (reduced) 1f else 0f) }
    LaunchedEffect(active, reduced) {
        if (!active || reduced) {
            if (reduced) progress.snapTo(1f)
            return@LaunchedEffect
        }
        while (true) {
            progress.snapTo(0f)
            progress.animateTo(1f, tween(2_400, easing = FastOutSlowInEasing))
            delay(1_600)
        }
    }
    Box(modifier) {
        Spacer(
            Modifier
                .fillMaxSize()
                .contours(cx = 0.55f, cy = 0.45f, rings = 7, reach = 0.62f)
                .drawWithCache {
                    val w = size.width
                    val h = size.height
                    val start = Offset(w * 0.14f, h * 0.82f)
                    val route = Path().apply {
                        moveTo(start.x, start.y)
                        cubicTo(w * 0.30f, h * 0.70f, w * 0.20f, h * 0.48f, w * 0.40f, h * 0.46f)
                        cubicTo(w * 0.60f, h * 0.44f, w * 0.52f, h * 0.24f, w * 0.70f, h * 0.22f)
                        cubicTo(w * 0.80f, h * 0.21f, w * 0.84f, h * 0.15f, w * 0.86f, h * 0.12f)
                    }
                    val measure = PathMeasure().apply { setPath(route, false) }
                    val length = measure.length
                    val segment = Path()
                    val dashed = Stroke(
                        width = 3.dp.toPx(),
                        cap = StrokeCap.Round,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10.dp.toPx(), 12.dp.toPx())),
                    )
                    val solid = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
                    onDrawBehind {
                        drawPath(route, Color.White.copy(alpha = 0.25f), style = dashed)
                        val p = progress.value
                        segment.reset()
                        measure.getSegment(0f, length * p, segment, true)
                        drawPath(segment, TrailOrange, style = solid)

                        drawCircle(ForestDark, radius = 8.dp.toPx(), center = start)
                        drawCircle(Color.White, radius = 3.dp.toPx(), center = start)
                        val head = measure.getPosition(length * p)
                        drawCircle(TrailOrange.copy(alpha = 0.25f), radius = 16.dp.toPx(), center = head)
                        drawCircle(Color.White, radius = 7.dp.toPx(), center = head)
                        drawCircle(TrailOrange, radius = 4.dp.toPx(), center = head)
                    }
                },
        )

        Surface(
            color = Color.Black.copy(alpha = 0.28f),
            contentColor = Color.White,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.align(Alignment.BottomEnd).padding(12.dp),
        ) {
            Text(
                String.format(Locale.forLanguageTag("ro"), "%.1f km", progress.value * 7.4f),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            )
        }
    }
}

@Composable
fun WatchIllustration(active: Boolean, modifier: Modifier = Modifier) {
    val reduced = rememberReducedMotion()
    val t = remember { Animatable(if (reduced) 0.5f else 0f) }
    LaunchedEffect(active, reduced) {
        if (!active || reduced) return@LaunchedEffect
        while (true) {
            t.snapTo(0f)
            t.animateTo(1f, tween(2_600, easing = LinearEasing))
        }
    }
    Canvas(modifier.contours(cx = 0.5f, cy = 0.5f, rings = 6, reach = 0.62f)) {
        val w = size.width
        val h = size.height

        val phoneW = size.minDimension * 0.26f
        val phoneH = phoneW * 1.9f
        val phoneCenter = Offset(w * 0.28f, h * 0.52f)
        drawRoundRect(
            Color.White,
            topLeft = Offset(phoneCenter.x - phoneW / 2f, phoneCenter.y - phoneH / 2f),
            size = Size(phoneW, phoneH),
            cornerRadius = CornerRadius(phoneW * 0.18f),
        )

        for (i in 0 until 3) {
            val mine = i % 2 == 1
            val rowW = phoneW * (if (mine) 0.5f else 0.62f)
            val x = if (mine) phoneCenter.x + phoneW * 0.36f - rowW else phoneCenter.x - phoneW * 0.36f
            drawRoundRect(
                if (mine) TrailOrange else ForestDark,
                topLeft = Offset(x, phoneCenter.y - phoneH * 0.28f + i * phoneH * 0.18f),
                size = Size(rowW, phoneH * 0.11f),
                cornerRadius = CornerRadius(phoneH * 0.055f),
            )
        }

        val watchCenter = Offset(w * 0.74f, h * 0.48f)
        val face = size.minDimension * 0.15f
        drawRoundRect(
            Color.White.copy(alpha = 0.35f),
            topLeft = Offset(watchCenter.x - face * 0.6f, watchCenter.y - face * 2.1f),
            size = Size(face * 1.2f, face * 4.2f),
            cornerRadius = CornerRadius(face * 0.5f),
        )
        drawCircle(Color.White, radius = face * 1.12f, center = watchCenter)
        drawCircle(Color.Black.copy(alpha = 0.85f), radius = face, center = watchCenter)
        drawCircle(ForestDark, radius = face * 0.82f, center = watchCenter, style = Stroke(width = 3.dp.toPx()))

        fun flying(progress: Float, from: Offset, to: Offset, color: Color) {
            if (progress <= 0f || progress >= 1f) return
            val x = from.x + (to.x - from.x) * progress
            val arc = -sin(progress * PI.toFloat()) * h * 0.18f
            val y = from.y + (to.y - from.y) * progress + arc
            val bw = size.minDimension * 0.12f
            val bh = bw * 0.62f
            drawRoundRect(
                color.copy(alpha = sin(progress * PI.toFloat()).coerceIn(0f, 1f)),
                topLeft = Offset(x - bw / 2f, y - bh / 2f),
                size = Size(bw, bh),
                cornerRadius = CornerRadius(bh / 2f),
            )
        }
        val p = t.value
        val phoneEdge = Offset(phoneCenter.x + phoneW / 2f, phoneCenter.y - phoneH * 0.1f)
        val watchEdge = Offset(watchCenter.x - face, watchCenter.y)
        flying((p * 2f).coerceIn(0f, 1f), phoneEdge, watchEdge, TrailOrange)
        flying(((p - 0.5f) * 2f).coerceIn(0f, 1f), watchEdge, phoneEdge.copy(y = phoneEdge.y + phoneH * 0.25f), ForestDark)

        val pulse = ((p - 0.45f) / 0.2f).coerceIn(0f, 1f)
        if (pulse > 0f && pulse < 1f) {
            drawCircle(Soft.copy(alpha = 0.5f * (1f - pulse)), radius = face * (1.2f + 0.8f * pulse), center = watchCenter, style = Stroke(width = 2.dp.toPx()))
        }
    }
}
