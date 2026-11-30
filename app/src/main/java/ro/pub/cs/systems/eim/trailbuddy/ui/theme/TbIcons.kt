package ro.pub.cs.systems.eim.trailbuddy.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

object TbIcons {
    private fun icon(name: String, block: androidx.compose.ui.graphics.vector.PathBuilder.() -> Unit): ImageVector =
        ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f)
            .path(fill = SolidColor(Color.Black), pathBuilder = block)
            .build()

    private fun outline(name: String, block: androidx.compose.ui.graphics.vector.PathBuilder.() -> Unit): ImageVector =
        ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f)
            .path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
                pathBuilder = block,
            )
            .build()

    private fun androidx.compose.ui.graphics.vector.PathBuilder.circle(cx: Float, cy: Float, r: Float) {
        moveTo(cx - r, cy)
        arcTo(r, r, 0f, false, true, cx + r, cy)
        arcTo(r, r, 0f, false, true, cx - r, cy)
        close()
    }

    val Pause: ImageVector by lazy {
        icon("Pause") {
            moveTo(6f, 5f); horizontalLineTo(10f); verticalLineTo(19f); horizontalLineTo(6f); close()
            moveTo(14f, 5f); horizontalLineTo(18f); verticalLineTo(19f); horizontalLineTo(14f); close()
        }
    }

    val Stop: ImageVector by lazy {
        icon("Stop") {
            moveTo(6f, 6f); horizontalLineTo(18f); verticalLineTo(18f); horizontalLineTo(6f); close()
        }
    }

    val Mountain: ImageVector by lazy {
        icon("Mountain") {
            moveTo(2f, 20f); lineTo(9f, 7f); lineTo(13f, 14f); lineTo(15.5f, 10.5f); lineTo(22f, 20f); close()
        }
    }

    val History: ImageVector by lazy {
        icon("History") {
            moveTo(4f, 6f); horizontalLineTo(20f); verticalLineTo(8f); horizontalLineTo(4f); close()
            moveTo(4f, 11f); horizontalLineTo(20f); verticalLineTo(13f); horizontalLineTo(4f); close()
            moveTo(4f, 16f); horizontalLineTo(14f); verticalLineTo(18f); horizontalLineTo(4f); close()
        }
    }

    val Group: ImageVector by lazy {
        icon("Group") {
            moveTo(9f, 11f); arcToRelative(3f, 3f, 0f, true, true, 0.01f, 0f); close()
            moveTo(16.5f, 11f); arcToRelative(2.5f, 2.5f, 0f, true, true, 0.01f, 0f); close()
            moveTo(3f, 19f); curveTo(3f, 15.5f, 6f, 14f, 9f, 14f); curveTo(12f, 14f, 15f, 15.5f, 15f, 19f); close()
            moveTo(15.5f, 19f); curveTo(15.5f, 17f, 15f, 15.6f, 14.2f, 14.6f); curveTo(17.5f, 14.2f, 21f, 15.5f, 21f, 19f); close()
        }
    }

    val Clock: ImageVector by lazy {
        outline("Clock") {
            circle(12f, 12f, 9f)
            moveTo(12f, 7f); lineTo(12f, 12f); lineTo(15.5f, 14f)
        }
    }

    val Route: ImageVector by lazy {
        outline("Route") {
            circle(6f, 18f, 2f)
            circle(18f, 6f, 2f)
            moveTo(8f, 18f); horizontalLineTo(15f); curveTo(17.5f, 18f, 17.5f, 13f, 15f, 13f)
            horizontalLineTo(9f); curveTo(6.5f, 13f, 6.5f, 6f, 9f, 6f); horizontalLineTo(16f)
        }
    }

    val ElevationGain: ImageVector by lazy {
        outline("ElevationGain") {
            moveTo(3f, 18f); lineTo(9f, 12f); lineTo(13f, 15f); lineTo(21f, 7f)
            moveTo(15f, 7f); horizontalLineTo(21f); verticalLineTo(13f)
        }
    }

    val Gauge: ImageVector by lazy {
        outline("Gauge") {
            moveTo(4.5f, 17f); arcTo(8.5f, 8.5f, 0f, true, true, 19.5f, 17f)
            moveTo(12f, 14f); lineTo(16f, 9.5f)
        }
    }

    val Crosshair: ImageVector by lazy {
        outline("Crosshair") {
            circle(12f, 12f, 7f)
            circle(12f, 12f, 2f)
            moveTo(12f, 2f); verticalLineTo(5f)
            moveTo(12f, 19f); verticalLineTo(22f)
            moveTo(2f, 12f); horizontalLineTo(5f)
            moveTo(19f, 12f); horizontalLineTo(22f)
        }
    }

    val Shield: ImageVector by lazy {
        outline("Shield") {
            moveTo(12f, 3f); lineTo(19f, 6f); verticalLineTo(11f)
            curveTo(19f, 15.5f, 16f, 19.2f, 12f, 21f)
            curveTo(8f, 19.2f, 5f, 15.5f, 5f, 11f)
            verticalLineTo(6f); close()
            moveTo(9f, 12f); lineTo(11f, 14f); lineTo(15f, 10f)
        }
    }

    val Watch: ImageVector by lazy {
        outline("Watch") {
            moveTo(9f, 6f); lineTo(9.5f, 2.5f); horizontalLineTo(14.5f); lineTo(15f, 6f)
            moveTo(9f, 18f); lineTo(9.5f, 21.5f); horizontalLineTo(14.5f); lineTo(15f, 18f)
            moveTo(8f, 6f); horizontalLineTo(16f); curveTo(17.1f, 6f, 18f, 6.9f, 18f, 8f)
            verticalLineTo(16f); curveTo(18f, 17.1f, 17.1f, 18f, 16f, 18f)
            horizontalLineTo(8f); curveTo(6.9f, 18f, 6f, 17.1f, 6f, 16f)
            verticalLineTo(8f); curveTo(6f, 6.9f, 6.9f, 6f, 8f, 6f); close()
            moveTo(12f, 9.5f); verticalLineTo(12f); lineTo(13.5f, 13f)
        }
    }

    val Cloud: ImageVector by lazy {
        outline("Cloud") {
            moveTo(7f, 18f); horizontalLineTo(17.5f)
            curveTo(19.4f, 18f, 21f, 16.4f, 21f, 14.5f)
            curveTo(21f, 12.7f, 19.6f, 11.2f, 17.8f, 11f)
            curveTo(17.3f, 8.2f, 14.9f, 6f, 12f, 6f)
            curveTo(9.6f, 6f, 7.6f, 7.5f, 6.8f, 9.6f)
            curveTo(4.6f, 9.9f, 3f, 11.7f, 3f, 14f)
            curveTo(3f, 16.2f, 4.8f, 18f, 7f, 18f); close()
        }
    }

    val Flag: ImageVector by lazy {
        outline("Flag") {
            moveTo(5f, 21f); verticalLineTo(4f)
            moveTo(5f, 4f); horizontalLineTo(17f); lineTo(14.5f, 8f); lineTo(17f, 12f); horizontalLineTo(5f)
        }
    }

    val Signal: ImageVector by lazy {
        icon("Signal") {
            moveTo(4f, 15f); horizontalLineTo(7f); verticalLineTo(20f); horizontalLineTo(4f); close()
            moveTo(10.5f, 10f); horizontalLineTo(13.5f); verticalLineTo(20f); horizontalLineTo(10.5f); close()
            moveTo(17f, 4f); horizontalLineTo(20f); verticalLineTo(20f); horizontalLineTo(17f); close()
        }
    }

    val ChevronRight: ImageVector by lazy {
        outline("ChevronRight") {
            moveTo(9.5f, 6f); lineTo(15.5f, 12f); lineTo(9.5f, 18f)
        }
    }
}
