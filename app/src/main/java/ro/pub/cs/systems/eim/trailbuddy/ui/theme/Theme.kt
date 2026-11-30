package ro.pub.cs.systems.eim.trailbuddy.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val Forest = Color(0xFF2E6B4F)
val ForestDark = Color(0xFF8FD1AE)
val TrailOrange = Color(0xFFE8892B)
val AlertRed = Color(0xFFD32F2F)
val SafeGreen = Color(0xFF2E7D32)
val WarnAmber = Color(0xFFF2A541)

val ForestDeep = Color(0xFF173D2C)

val ForestBright = Color(0xFF3F8A64)

val ForestTeal = Color(0xFF1F5A4A)

val LakeBlue = Color(0xFF3A6E8F)

val DeepRed = Color(0xFF5C1010)

val NightInk = Color(0xFF0E1110)

private val LightColors = lightColorScheme(
    primary = Forest,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFC6ECD6),
    onPrimaryContainer = Color(0xFF07291A),
    inversePrimary = ForestDark,

    secondary = TrailOrange,
    onSecondary = Color(0xFF2E1600),
    secondaryContainer = Color(0xFFFFDDB8),
    onSecondaryContainer = Color(0xFF2E1600),
    tertiary = LakeBlue,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFCAE6FF),
    onTertiaryContainer = Color(0xFF001E30),
    error = AlertRed,
    onError = Color.White,
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),

    background = Color(0xFFF3F6F2),
    onBackground = Color(0xFF161D19),
    surface = Color(0xFFF3F6F2),
    onSurface = Color(0xFF161D19),
    surfaceVariant = Color(0xFFDAE5DD),
    onSurfaceVariant = Color(0xFF3F4A43),
    surfaceTint = Forest,
    inverseSurface = Color(0xFF2B322E),
    inverseOnSurface = Color(0xFFEDF2EE),
    outline = Color(0xFF6F7A73),
    outlineVariant = Color(0xFFC9D4CC),
    scrim = Color.Black,
    surfaceBright = Color(0xFFF9FBF8),
    surfaceDim = Color(0xFFD6DDD8),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFEDF2EE),
    surfaceContainer = Color(0xFFE7EDE9),
    surfaceContainerHigh = Color(0xFFE1E8E3),
    surfaceContainerHighest = Color(0xFFDAE2DD),
)

private val DarkColors = darkColorScheme(
    primary = ForestDark,
    onPrimary = Color(0xFF00391F),
    primaryContainer = Color(0xFF1A563D),
    onPrimaryContainer = Color(0xFFC6ECD6),
    inversePrimary = Forest,
    secondary = Color(0xFFFFB86C),
    onSecondary = Color(0xFF4A2800),
    secondaryContainer = Color(0xFF6A3B00),
    onSecondaryContainer = Color(0xFFFFDDB8),
    tertiary = Color(0xFF9CCBEE),
    onTertiary = Color(0xFF00344F),
    tertiaryContainer = Color(0xFF1E4C6A),
    onTertiaryContainer = Color(0xFFCAE6FF),
    error = Color(0xFFFF8A80),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),

    background = Color(0xFF0B100D),
    onBackground = Color(0xFFE0E6E1),
    surface = Color(0xFF0B100D),
    onSurface = Color(0xFFE0E6E1),
    surfaceVariant = Color(0xFF3B4740),
    onSurfaceVariant = Color(0xFFBFCAC2),
    surfaceTint = ForestDark,
    inverseSurface = Color(0xFFE0E6E1),
    inverseOnSurface = Color(0xFF2B312D),
    outline = Color(0xFF89948C),
    outlineVariant = Color(0xFF333E37),
    scrim = Color.Black,
    surfaceBright = Color(0xFF323A35),
    surfaceDim = Color(0xFF0B100D),
    surfaceContainerLowest = Color(0xFF070B09),
    surfaceContainerLow = Color(0xFF131A16),
    surfaceContainer = Color(0xFF18201B),
    surfaceContainerHigh = Color(0xFF212A24),
    surfaceContainerHighest = Color(0xFF2B352F),
)

@Immutable
data class TbStatusColors(
    val success: Color,
    val onSuccess: Color,
    val successContainer: Color,
    val onSuccessContainer: Color,
    val warning: Color,
    val onWarning: Color,
    val warningContainer: Color,
    val onWarningContainer: Color,
    val danger: Color,
    val onDanger: Color,
    val dangerContainer: Color,
    val onDangerContainer: Color,
    val info: Color,
    val onInfo: Color,
    val infoContainer: Color,
    val onInfoContainer: Color,

    val mapControl: Color,
    val onMapControl: Color,

    val track: Color,

    val elevation: Color,

    val card: Color = Color.White,
    val cardBorder: Color = Color(0x0F0B2A1C),
)

private val LightStatus = TbStatusColors(
    success = SafeGreen,
    onSuccess = Color.White,
    successContainer = Color(0xFFD7EFD8),
    onSuccessContainer = Color(0xFF0B3A10),
    warning = Color(0xFF8A5300),
    onWarning = Color.White,
    warningContainer = Color(0xFFFFE3BF),
    onWarningContainer = Color(0xFF2C1700),
    danger = AlertRed,
    onDanger = Color.White,
    dangerContainer = Color(0xFFFFDAD6),
    onDangerContainer = Color(0xFF410002),
    info = LakeBlue,
    onInfo = Color.White,
    infoContainer = Color(0xFFCAE6FF),
    onInfoContainer = Color(0xFF001E30),
    mapControl = Color.White,
    onMapControl = Color(0xFF1A1C19),
    track = TrailOrange,
    elevation = Forest,
    card = Color.White,
    cardBorder = Color(0x140B2A1C),
)

private val DarkStatus = TbStatusColors(
    success = Color(0xFF7FD68A),
    onSuccess = Color(0xFF00390C),
    successContainer = Color(0xFF1B4D22),
    onSuccessContainer = Color(0xFFC6F0CA),
    warning = WarnAmber,
    onWarning = Color(0xFF2C1700),
    warningContainer = Color(0xFF5A3A00),
    onWarningContainer = Color(0xFFFFE3BF),
    danger = Color(0xFFFF8A80),
    onDanger = Color(0xFF690005),
    dangerContainer = Color(0xFF93000A),
    onDangerContainer = Color(0xFFFFDAD6),
    info = Color(0xFF9CCBEE),
    onInfo = Color(0xFF00344F),
    infoContainer = Color(0xFF1E4C6A),
    onInfoContainer = Color(0xFFCAE6FF),
    mapControl = Color(0xFF212A24),
    onMapControl = Color(0xFFE0E6E1),
    track = Color(0xFFFFB86C),
    elevation = ForestDark,
    card = Color(0xFF151C18),
    cardBorder = Color(0x1AC6ECD6),
)

private val LocalTbStatusColors = staticCompositionLocalOf { LightStatus }

object TbTheme {
    val status: TbStatusColors
        @Composable
        @ReadOnlyComposable
        get() = LocalTbStatusColors.current
}

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(TbRadius.xs),
    small = RoundedCornerShape(TbRadius.sm),
    medium = RoundedCornerShape(TbRadius.md),
    large = RoundedCornerShape(TbRadius.lg),
    extraLarge = RoundedCornerShape(TbRadius.xl),
)

private val AppTypography = Typography().let { base ->
    base.copy(
        displayLarge = base.displayLarge.copy(fontWeight = FontWeight.Bold, letterSpacing = (-1).sp),
        displayMedium = base.displayMedium.copy(fontWeight = FontWeight.Bold, letterSpacing = (-0.75).sp),
        displaySmall = base.displaySmall.copy(fontWeight = FontWeight.SemiBold, letterSpacing = (-0.5).sp),
        headlineLarge = base.headlineLarge.copy(fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp),
        headlineMedium = base.headlineMedium.copy(fontWeight = FontWeight.Bold, letterSpacing = (-0.4).sp),
        headlineSmall = base.headlineSmall.copy(fontWeight = FontWeight.SemiBold, letterSpacing = (-0.25).sp),
        titleLarge = base.titleLarge.copy(fontWeight = FontWeight.SemiBold, letterSpacing = (-0.2).sp),
        titleMedium = base.titleMedium.copy(fontWeight = FontWeight.SemiBold, letterSpacing = (-0.1).sp),
        titleSmall = base.titleSmall.copy(fontWeight = FontWeight.SemiBold),
        bodyLarge = base.bodyLarge.copy(letterSpacing = 0.2.sp),
        bodyMedium = base.bodyMedium.copy(letterSpacing = 0.15.sp),
        labelLarge = base.labelLarge.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 0.1.sp),
        labelMedium = base.labelMedium.copy(fontWeight = FontWeight.SemiBold),
    )
}

val StatNumberStyle = TextStyle(
    fontFamily = FontFamily.Default,
    fontWeight = FontWeight.SemiBold,
    fontSize = 26.sp,
    lineHeight = 30.sp,
    fontFeatureSettings = "tnum",
)

val HeroNumberStyle = TextStyle(
    fontFamily = FontFamily.Default,
    fontWeight = FontWeight.Bold,
    fontSize = 56.sp,
    lineHeight = 60.sp,
    letterSpacing = (-1).sp,
    fontFeatureSettings = "tnum",
)

val StatNumberLargeStyle = TextStyle(
    fontFamily = FontFamily.Default,
    fontWeight = FontWeight.Bold,
    fontSize = 34.sp,
    lineHeight = 38.sp,
    letterSpacing = (-0.5).sp,
    fontFeatureSettings = "tnum",
)

val StatNumberSmallStyle = TextStyle(
    fontFamily = FontFamily.Default,
    fontWeight = FontWeight.SemiBold,
    fontSize = 18.sp,
    lineHeight = 22.sp,
    fontFeatureSettings = "tnum",
)

val StatUnitStyle = TextStyle(
    fontFamily = FontFamily.Default,
    fontWeight = FontWeight.Medium,
    fontSize = 14.sp,
    lineHeight = 18.sp,
)

val OverlineStyle = TextStyle(
    fontFamily = FontFamily.Default,
    fontWeight = FontWeight.SemiBold,
    fontSize = 11.sp,
    lineHeight = 16.sp,
    letterSpacing = 1.sp,
)

@Composable
fun TrailBuddyTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalTbStatusColors provides if (darkTheme) DarkStatus else LightStatus) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColors else LightColors,
            typography = AppTypography,
            shapes = AppShapes,
            content = content,
        )
    }
}
