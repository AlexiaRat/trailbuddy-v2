package ro.pub.cs.systems.eim.trailbuddy.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.ui.unit.dp

object TbSpacing {
    val xxs = 2.dp
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 24.dp
    val xxl = 32.dp
    val xxxl = 48.dp

    val screen = 16.dp

    val section = 20.dp
}

object TbRadius {
    val xs = 8.dp
    val sm = 12.dp
    val md = 20.dp
    val lg = 28.dp
    val xl = 36.dp
}

object TbElevation {
    val none = 0.dp
    val card = 1.dp
    val raised = 3.dp
    val sheet = 6.dp
    val overlay = 8.dp

    val floating = 12.dp
}

object TbSize {
    val minTouch = 48.dp

    val buttonHeight = 48.dp

    val buttonHeightProminent = 52.dp

    val buttonHeightLarge = 64.dp

    val listItemMinHeight = 56.dp

    val holdButtonHeight = 48.dp

    val dockButtonPrimary = 64.dp
    val dockButton = 52.dp

    val floatingButton = 48.dp
    val iconSmall = 18.dp
    val icon = 24.dp
    val avatarSmall = 40.dp
    val avatarMedium = 56.dp
    val avatarLarge = 72.dp
    val sheetHandleWidth = 36.dp
    val sheetHandleHeight = 4.dp
    val trailMarkerWidth = 10.dp
    val trailMarkerHeight = 18.dp

    val tabBarHeight = 64.dp
    val tabItemHeight = 48.dp

    val settingsIcon = 36.dp

    const val MAP_HEADER_FRACTION = 0.42f
}

object TbMotion {
    const val SHORT = 150
    const val MEDIUM = 250
    const val LONG = 400

    const val FADE_THROUGH_OUT = 90
    const val FADE_THROUGH_IN = 210

    const val SHARED_AXIS = 300

    const val FADE_THROUGH_SCALE = 0.92f

    const val SHARED_AXIS_OFFSET_FRACTION = 0.1f

    const val NUMBER = 800

    val Standard: Easing = CubicBezierEasing(0.2f, 0f, 0f, 1f)

    val Enter: Easing = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)

    val Exit: Easing = CubicBezierEasing(0.3f, 0f, 0.8f, 0.15f)

    const val AMBIENT = 6_000

    const val PULSE = 1_400
}
