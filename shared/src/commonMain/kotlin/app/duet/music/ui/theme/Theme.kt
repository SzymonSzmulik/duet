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
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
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

/** The highlight colour: white on the Default dark ground (the prototype's #ececef). */
val LocalAccent = staticCompositionLocalOf { Color(0xFFECECEF) }

/** The one fixed look of the app. */
val LocalStyle = staticCompositionLocalOf { DefaultStyle }

/** The playing song's artwork colour, when something plays. */
val LocalGroundTint = androidx.compose.runtime.compositionLocalOf<Color?> { null }

enum class HomeLayout { Tiles, List, Big }
enum class PlayerBackground { Ground, Blur, Cover }
enum class PlayStyle { Filled, Outline, Icon, Glass }
enum class SeekStyle { Bar, Line, Dots }
enum class MiniSize { Slim, Card, Large }
enum class Spacing(val gap: Int) { Compact(14), Comfy(22), Airy(30) }
enum class BgEffect { Flat, Glow, Aurora, Blur, Grain, Vignette, Dots }
enum class CoverShadow(val dp: Int) { None(0), Soft(12), Deep(28) }
enum class HomeHeader { Greeting, Title, Name, None }
enum class PlaySize(val scale: Float) { Small(0.76f), Medium(1f), Large(1.24f) }
enum class CoverPosition { Top, Center, Bottom }
enum class PlayerBelow { Icons, Lyrics, Next, Nothing }
enum class MiniColor { Song, Glass, Plain }

/**
 * The fixed design tokens of the Default UI, read from design/duet-new-ui/index.html:
 * dark #111114 ground, #18181D surfaces, #222228 raised cards, 19px corners, 1.05 text scale,
 * Satoshi, neutral #ECECEF highlight. The extra fields keep the old screens compiling while the
 * rebuild lands; only DefaultStyle (the values below) is ever used (D82).
 */
data class DuetStyle(
    val id: String = "default",
    val name: String = "Default",
    val isLight: Boolean = false,
    val accent: Long = 0xFFECECEF,
    val onAccent: Color = Color(0xFF111111),
    val ground: Color = Color(0xFF111114),
    val surface: Color = Color(0xFF18181D),
    val surfaceRaised: Color = Color(0xFF222228),
    val line: Color = Color(0x17FFFFFF),
    val text: Color = Color(0xFFF2F2F4),
    val textDim: Color = Color(0xFFA4A4AE),
    val miniPlayerTint: Color = Color(0xEB222228),
    val textDimOnTint: Color = Color(0xFFB0B0BA),
    val roundness: Float = 1f,
    val lookName: String = "Default",
    val capsTitles: Boolean = false,
    val lightTitles: Boolean = false,
    val textScale: Float = 1.05f,
    val songWash: Float = 0f,
    val bgEffect: BgEffect = BgEffect.Flat,
    val accentEverywhere: Boolean = true,
    val home: HomeLayout = HomeLayout.Tiles,
    val miniColor: MiniColor = MiniColor.Plain,
    val miniPrevious: Boolean = false,
    val floatingTabs: Boolean = true,
    val tabLabels: Boolean = true,
    val playerBackground: PlayerBackground = PlayerBackground.Ground,
    val play: PlayStyle = PlayStyle.Filled,
    val seek: SeekStyle = SeekStyle.Bar,
    val playerMargin: Int = 24,
    val miniSize: MiniSize = MiniSize.Card,
    val spacing: Spacing = Spacing.Comfy,
    val coverSize: Float = 0.91f,
    val serviceSwitch: Boolean = true,
    val serviceChips: Boolean = false,
    val miniLike: Boolean = true,
    val coverShadow: CoverShadow = CoverShadow.Deep,
    val homeHeader: HomeHeader = HomeHeader.Greeting,
    val cardScale: Float = 1f,
    val miniProgress: Boolean = true,
    val playSize: PlaySize = PlaySize.Medium,
    val coverPosition: CoverPosition = CoverPosition.Center,
    val playerGap: Int = 22,
    val titleCentred: Boolean = false,
    val playerBelow: PlayerBelow = PlayerBelow.Icons,
    val sidebarWidth: Int = 232,
    val sidebarLabels: Boolean = true,
    val barHeight: Int = 92,
) {
    fun onArt(): DuetStyle = this
}

/** The single built-in Default look from the new HTML; no custom styles exist. */
val DefaultStyle = DuetStyle()

/** One soft song-colour gradient, kept for the old branches that still reference it. */
fun songGradient(style: DuetStyle, tint: Color): androidx.compose.ui.graphics.Brush =
    androidx.compose.ui.graphics.Brush.verticalGradient(
        0f to androidx.compose.ui.graphics.lerp(Color.Black, tint, 0.45f),
        1f to androidx.compose.ui.graphics.lerp(Color.Black, tint, 0.14f),
    )

/** Flat ground: just the Default background colour under every screen. */
@Composable
fun Modifier.duetGround(): Modifier = background(LocalStyle.current.ground)

/** The colour at the bottom of the screen (behind the mini player and tabs). */
@Composable
fun groundBottom(): Color = LocalStyle.current.ground

/** Rounded corners in the HTML's 19px system. */
@Composable
@ReadOnlyComposable
fun duetShape(radius: Int): RoundedCornerShape = RoundedCornerShape((radius * LocalStyle.current.roundness).dp)

/** Colors from the Default design tokens. */
object DuetColors {
    val Accent: Color @Composable @ReadOnlyComposable get() = LocalStyle.current.let { Color(it.accent) }
    val OnAccent: Color @Composable @ReadOnlyComposable get() = LocalStyle.current.onAccent
    val Ground: Color @Composable @ReadOnlyComposable get() = LocalStyle.current.ground
    val Surface: Color @Composable @ReadOnlyComposable get() = LocalStyle.current.surface
    val SurfaceRaised: Color @Composable @ReadOnlyComposable get() = LocalStyle.current.surfaceRaised
    val Line: Color @Composable @ReadOnlyComposable get() = LocalStyle.current.line
    val Text: Color @Composable @ReadOnlyComposable get() = LocalStyle.current.text
    val TextDim: Color @Composable @ReadOnlyComposable get() = LocalStyle.current.textDim
    val MiniPlayerTint: Color @Composable @ReadOnlyComposable get() = LocalStyle.current.miniPlayerTint
    val TextDimOnTint: Color @Composable @ReadOnlyComposable get() = LocalStyle.current.textDimOnTint
    val SourceSpotify = Color(0xFF3ECF7A)
    val SourceYouTubeMusic = Color(0xFFFF6B6B)
}

/** Sizes used across screens, in dp. */
object DuetDimens {
    const val ScreenPaddingX = 20
    const val MinTouchTarget = 44
    const val MiniPlayerHeight = 58
    const val TabBarHeight = 56
    const val BottomSpace = 176
    const val RowArt = 48
    const val QuickTile = 52
    const val ShelfCard = 126
    const val RadiusTile = 14
    const val RadiusCard = 19
    const val RadiusChip = 12
    const val RadiusMiniPlayer = 16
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
fun DuetTheme(accent: Color = Color(0xFFECECEF), style: DuetStyle = DefaultStyle, content: @Composable () -> Unit) {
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
            primary = accent, onPrimary = style.onAccent,
            background = style.ground, onBackground = style.text,
            surface = style.ground, onSurface = style.text,
            surfaceVariant = style.surface, onSurfaceVariant = style.textDim,
            outline = style.line,
        ),
        typography = typography,
        shapes = Shapes(
            extraSmall = RoundedCornerShape(6.dp), small = RoundedCornerShape(10.dp), medium = RoundedCornerShape(14.dp),
            large = RoundedCornerShape(19.dp), extraLarge = RoundedCornerShape(24.dp),
        ),
    ) {
        SystemBarIcons(darkIcons = false)
        CompositionLocalProvider(
            LocalAccent provides accent,
            LocalStyle provides style,
            androidx.compose.ui.platform.LocalDensity provides androidx.compose.ui.unit.Density(density.density, density.fontScale * style.textScale),
            LocalContentColor provides style.text,
            LocalTextStyle provides typography.bodyMedium,
            content = content,
        )
    }
}

/** Pages drawn over artwork stay on the dark Default tokens. */
@Composable
fun OnArtTheme(content: @Composable () -> Unit) {
    val style = LocalStyle.current.onArt()
    SystemBarIcons(darkIcons = false)
    CompositionLocalProvider(LocalStyle provides style, LocalContentColor provides style.text, content = content)
}

/** Dark status/navigation bar icons on light styles, light icons on dark ones (no-op off Android). */
@Composable
expect fun SystemBarIcons(darkIcons: Boolean)
