package app.duet.music.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.duet.music.resources.Res
import app.duet.music.resources.satoshi_bold
import app.duet.music.resources.satoshi_medium
import app.duet.music.resources.satoshi_regular
import org.jetbrains.compose.resources.Font

/**
 * The one fixed look of the app, taken from design/duet-new-ui/index.html Default:
 * #111114 ground, #18181D surfaces, #222228 raised cards, white 9% hairline, #F2F2F4 text,
 * #A4A4AE dim text, #ECECEF highlight, 19 px corners, Satoshi, 1.05 text scale, flat ground (D82).
 */
object DuetColors {
    val Accent = Color(0xFFECECEF)
    val OnAccent = Color(0xFF111111)
    val Ground = Color(0xFF111114)
    val Surface = Color(0xFF18181D)
    val SurfaceRaised = Color(0xFF222228)
    val Line = Color(0x17FFFFFF)
    val Text = Color(0xFFF2F2F4)
    val TextDim = Color(0xFFA4A4AE)
    val MiniPlayerTint = Color(0xEB222228)
    val TextDimOnTint = Color(0xFFB0B0BA)
    val SourceSpotify = Color(0xFF1ED760)
    val SourceYouTubeMusic = Color(0xFFFF2D3F)
}

/** Rounded corners in the HTML's 19px system. */
fun duetShape(radius: Int): RoundedCornerShape = RoundedCornerShape(radius.dp)

/** Flat ground: the Default background colour under every screen. */
fun Modifier.duetGround(): Modifier = background(DuetColors.Ground)

/** The colour at the bottom of the screen (behind the mini player and tabs). */
fun groundBottom(): Color = DuetColors.Ground

/** Sizes used across screens, in dp. */
object DuetDimens {
    const val ScreenPaddingX = 20
    const val MinTouchTarget = 44
    const val MiniPlayerHeight = 54
    const val TabBarHeight = 56
    const val BottomSpace = 176
    const val RowArt = 48
    const val QuickTile = 52
    const val ShelfCard = 126
    const val RadiusTile = 14
    const val RadiusCard = 19
    const val RadiusChip = 12
    const val RadiusMiniPlayer = 15
}

/** Satoshi: the prototype's one family, regular, medium and bold files. */
@Composable
fun satoshi(): FontFamily = FontFamily(
    Font(Res.font.satoshi_regular, FontWeight.Normal),
    Font(Res.font.satoshi_medium, FontWeight.Medium),
    Font(Res.font.satoshi_bold, FontWeight.SemiBold),
    Font(Res.font.satoshi_bold, FontWeight.Bold),
    Font(Res.font.satoshi_bold, FontWeight.ExtraBold),
)

/** Named text styles matching the HTML's typography. */
object DuetType {
    val ScreenTitle @Composable get() = display(30)
    val SectionTitle @Composable get() = display(16, tracking = -0.015f)
    @Composable
    fun Display(size: Int): TextStyle = display(size)
    @Composable
    @ReadOnlyComposable
    fun titled(text: String): String = text
    val RowTitle @Composable get() = themed(15, FontWeight.SemiBold)
    val RowSub @Composable get() = themed(11, FontWeight.Normal)
    val Chip @Composable get() = themed(12, FontWeight.SemiBold)

    @Composable
    private fun display(size: Int, tracking: Float = -0.02f): TextStyle =
        MaterialTheme.typography.bodyMedium.merge(
            TextStyle(
                fontFamily = satoshi(),
                fontSize = size.sp, fontWeight = FontWeight.Bold, lineHeight = (size * 1.08).sp,
                letterSpacing = androidx.compose.ui.unit.TextUnit(tracking, androidx.compose.ui.unit.TextUnitType.Em),
            ),
        )

    @Composable
    private fun themed(size: Int, weight: FontWeight): TextStyle =
        MaterialTheme.typography.bodyMedium.merge(
            TextStyle(fontFamily = satoshi(), fontSize = size.sp, fontWeight = weight, lineHeight = (size * 1.3).sp),
        )
}

@Composable
fun DuetTheme(accent: Color = DuetColors.Accent, content: @Composable () -> Unit) {
    val family = satoshi()
    val density = androidx.compose.ui.platform.LocalDensity.current
    val base = Typography()
    val typography = Typography(
        displayLarge = base.displayLarge.copy(fontFamily = family),
        displayMedium = base.displayMedium.copy(fontFamily = family),
        displaySmall = base.displaySmall.copy(fontFamily = family),
        headlineLarge = base.headlineLarge.copy(fontFamily = family),
        headlineMedium = base.headlineMedium.copy(fontFamily = family),
        headlineSmall = base.headlineSmall.copy(fontFamily = family),
        titleLarge = base.titleLarge.copy(fontFamily = family),
        titleMedium = base.titleMedium.copy(fontFamily = family),
        titleSmall = base.titleSmall.copy(fontFamily = family),
        bodyLarge = base.bodyLarge.copy(fontFamily = family),
        bodyMedium = base.bodyMedium.copy(fontFamily = family),
        bodySmall = base.bodySmall.copy(fontFamily = family),
        labelLarge = base.labelLarge.copy(fontFamily = family),
        labelMedium = base.labelMedium.copy(fontFamily = family),
        labelSmall = base.labelSmall.copy(fontFamily = family),
    )
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = accent, onPrimary = DuetColors.OnAccent,
            background = DuetColors.Ground, onBackground = DuetColors.Text,
            surface = DuetColors.Ground, onSurface = DuetColors.Text,
            surfaceVariant = DuetColors.Surface, onSurfaceVariant = DuetColors.TextDim,
            outline = DuetColors.Line,
        ),
        typography = typography,
        shapes = Shapes(
            extraSmall = RoundedCornerShape(6.dp), small = RoundedCornerShape(10.dp), medium = RoundedCornerShape(14.dp),
            large = RoundedCornerShape(19.dp), extraLarge = RoundedCornerShape(24.dp),
        ),
    ) {
        SystemBarIcons(darkIcons = false)
        CompositionLocalProvider(
            androidx.compose.ui.platform.LocalDensity provides androidx.compose.ui.unit.Density(density.density, density.fontScale * 1.05f),
            LocalContentColor provides DuetColors.Text,
            LocalTextStyle provides typography.bodyMedium,
            LocalReduceMotion provides rememberReduceMotion(),
            content = content,
        )
    }
}

/** Pages drawn over artwork stay on the dark Default tokens. */
@Composable
fun OnArtTheme(content: @Composable () -> Unit) {
    SystemBarIcons(darkIcons = false)
    CompositionLocalProvider(LocalContentColor provides DuetColors.Text, content = content)
}

/** Dark status/navigation bar icons on light styles, light icons on dark ones (no-op off Android). */
@Composable
expect fun SystemBarIcons(darkIcons: Boolean)
