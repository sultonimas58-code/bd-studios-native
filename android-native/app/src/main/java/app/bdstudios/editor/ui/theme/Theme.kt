// SPDX-License-Identifier: AGPL-3.0-or-later
// SPDX-FileCopyrightText: 2026 Jareer Abdullah

package app.bdstudios.editor.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.bdstudios.editor.R
import app.bdstudios.editor.api.ClipKind

/*
 * BDApps's identity on the phone: the desktop's dark theme
 * (src/crates/concat/ui/theme/dark.slint) as Compose tokens. One accent,
 * lime, for every primary action, the selection and the playhead.
 */

/** One BD Studios palette: BD Apps' dark and light theme (globals.css). */
data class BdPalette(
    val page: Color, val launchPanel: Color, val launchRaised: Color, val launchField: Color, val fieldActive: Color,
    val panel: Color, val raised: Color, val well: Color, val line: Color, val lineStrong: Color,
    val fg: Color, val fgMuted: Color, val fgDim: Color, val fgHot: Color,
    val accent: Color, val accentHover: Color, val accentSoft: Color, val onAccent: Color,
)

val BdDarkPalette = BdPalette(
    page = Color(0xFF0A0A0A), launchPanel = Color(0xFF111215), launchRaised = Color(0xFF1A1C20),
    launchField = Color(0xFF202228), fieldActive = Color(0xFF2C2F36),
    panel = Color(0xFF111215), raised = Color(0xFF1A1C20), well = Color(0xFF141518),
    line = Color(0xFF25272C), lineStrong = Color(0xFF3A3D44),
    fg = Color(0xFFF5F5F3), fgMuted = Color(0xFF9C9D9C), fgDim = Color(0xFF6B6865), fgHot = Color(0xFFFFFFFF),
    accent = Color(0xFF7C3AED), accentHover = Color(0xFF8B5CF6), accentSoft = Color(0x2E7C3AED), onAccent = Color(0xFFFFFFFF),
)

val BdLightPalette = BdPalette(
    page = Color(0xFFF5F5F3), launchPanel = Color(0xFFFAFAF8), launchRaised = Color(0xFFECEBE7),
    launchField = Color(0xFFECEBE7), fieldActive = Color(0xFFE2E0DA),
    panel = Color(0xFFFAFAF8), raised = Color(0xFFECEBE7), well = Color(0xFFF0EFEB),
    line = Color(0xFFDEDCD6), lineStrong = Color(0xFF8A8682),
    fg = Color(0xFF121211), fgMuted = Color(0xFF535352), fgDim = Color(0xFF6B6865), fgHot = Color(0xFF000000),
    accent = Color(0xFF6D28D9), accentHover = Color(0xFF5B21B6), accentSoft = Color(0x1A6D28D9), onAccent = Color(0xFFFFFFFF),
)

/** BD Apps' theme, picked in Settings; dark unless the user picked light. */
object BdTheme {
    private const val PREFS = "app.bdstudios.theme"
    private const val KEY = "light"
    var palette by androidx.compose.runtime.mutableStateOf(BdDarkPalette)
        private set
    val light get() = palette === BdLightPalette

    fun load(context: android.content.Context) {
        palette = if (context.getSharedPreferences(PREFS, android.content.Context.MODE_PRIVATE).getBoolean(KEY, false)) BdLightPalette else BdDarkPalette
    }

    fun set(context: android.content.Context, light: Boolean) {
        context.getSharedPreferences(PREFS, android.content.Context.MODE_PRIVATE).edit().putBoolean(KEY, light).apply()
        palette = if (light) BdLightPalette else BdDarkPalette
    }
}

/** Surfaces, text, accent and status, from the BD palette in force. */
object ConcatColors {
    val page get() = BdTheme.palette.page
    val launchPanel get() = BdTheme.palette.launchPanel
    val launchRaised get() = BdTheme.palette.launchRaised
    val launchField get() = BdTheme.palette.launchField
    val fieldActive get() = BdTheme.palette.fieldActive
    val panel get() = BdTheme.palette.panel
    val raised get() = BdTheme.palette.raised
    val well get() = BdTheme.palette.well
    val line get() = BdTheme.palette.line
    val lineStrong get() = BdTheme.palette.lineStrong

    val fg get() = BdTheme.palette.fg
    val fgMuted get() = BdTheme.palette.fgMuted
    val fgDim get() = BdTheme.palette.fgDim
    val fgHot get() = BdTheme.palette.fgHot

    val accent get() = BdTheme.palette.accent
    val accentHover get() = BdTheme.palette.accentHover
    val accentSoft get() = BdTheme.palette.accentSoft
    val onAccent get() = BdTheme.palette.onAccent

    /** BD Apps' red: the editor's Ekspor button. */
    val exportRed = Color(0xFFF23945)
    val exportRedHover = Color(0xFFFF4D58)

    val green = Color(0xFF30D158)
    val warn = Color(0xFFFFB340)
    val danger = Color(0xFFFF453A)
    val meterLow = Color(0xFF34C759)
    val meterMid = Color(0xFFFFD60A)
    val meterHigh = Color(0xFFFF453A)
}

/** A clip kind's colour and the darker well its body sits in. */
data class KindColor(val color: Color, val well: Color)

object KindColors {
    val video = KindColor(Color(0xFF3373D1), Color(0xFF142238))
    val audio = KindColor(Color(0xFF34C46F), Color(0xFF12301C))
    val image = KindColor(Color(0xFF9F63D6), Color(0xFF2A1E34))
    val text = KindColor(Color(0xFFCF5A99), Color(0xFF321C29))
    val filter = KindColor(Color(0xFF6D63E8), Color(0xFF23204A))
    val effect = KindColor(Color(0xFFF2674F), Color(0xFF3D1913))
    val adjustment = KindColor(Color(0xFFD153E0), Color(0xFF36173B))
    val transition = KindColor(Color(0xFF8FC23A), Color(0xFF24300F))
    val shape = KindColor(Color(0xFFD4A24B), Color(0xFF3A2D14))

    fun of(kind: ClipKind): KindColor = when (kind) {
        ClipKind.Video -> video
        ClipKind.Audio -> audio
        ClipKind.Image -> image
        ClipKind.Text -> text
        ClipKind.Shape -> shape
        ClipKind.Layer -> adjustment
        ClipKind.SoundLayer -> filter
        ClipKind.Transition -> transition
        ClipKind.Other -> shape
    }
}

/** The bundled UI face: Inter, as the desktop ships it. */
val Inter = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_regular, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
    Font(R.font.inter_bold, FontWeight.Bold),
)

/** The type scale. Timecode uses tabular figures so it does not jitter. */
object ConcatType {
    val display = TextStyle(fontFamily = Inter, fontWeight = FontWeight.Bold, fontSize = 28.sp, letterSpacing = (-0.4).sp)
    val title = TextStyle(fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
    val heading = TextStyle(fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
    val body = TextStyle(fontFamily = Inter, fontWeight = FontWeight.Normal, fontSize = 14.sp)
    val label = TextStyle(fontFamily = Inter, fontWeight = FontWeight.Medium, fontSize = 12.sp)
    val caption = TextStyle(fontFamily = Inter, fontWeight = FontWeight.Medium, fontSize = 11.sp)
    val badge = TextStyle(fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 10.sp)
    val timecode = TextStyle(
        fontFamily = Inter,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        fontFeatureSettings = "tnum",
    )
}

/** Spacing on a 4dp grid. */
object Spacing {
    val xxs = 2.dp
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 24.dp
    val xxl = 32.dp
}

/** Corner radii. */
object Radii {
    val xs = 4.dp
    val sm = 6.dp
    val md = 10.dp
    val lg = 14.dp
    val xl = 20.dp
}

/** The editor's fixed measurements (MOBILE_DESIGN.md). */
object Dimens {
    val topBar = 48.dp
    val transport = 44.dp
    val toolbar = 72.dp
    val mainTrack = 56.dp
    val overlayLane = 32.dp
    val emptyLane = 20.dp
    val ruler = 28.dp
    const val PREVIEW_SHARE = 0.42f

    // On its side: from this wide, and a tablet rather than a phone from this tall.
    const val WIDE_FROM = 600
    const val TALL_FROM = 600
    const val BESIDE_SHARE = 0.45f
    const val DESK_PREVIEW_SHARE = 0.46f
    val sidePanel = 400.dp
}

/** 200-250ms standard easing; springs for the playhead knob. */
object Motion {
    val standard = CubicBezierEasing(0.2f, 0f, 0f, 1f)
    const val SHORT = 200
    const val MEDIUM = 240
    fun <T> tweenShort(): FiniteAnimationSpec<T> = tween(SHORT, easing = standard)
    fun <T> tweenMedium(): FiniteAnimationSpec<T> = tween(MEDIUM, easing = standard)
    fun <T> knob(): FiniteAnimationSpec<T> = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium)
}

private val typography = Typography().let { base ->
    Typography(
        displaySmall = ConcatType.display,
        headlineSmall = ConcatType.title.copy(fontSize = 20.sp),
        titleLarge = ConcatType.title,
        titleMedium = ConcatType.heading,
        titleSmall = ConcatType.label.copy(fontSize = 13.sp),
        bodyLarge = ConcatType.body.copy(fontSize = 15.sp),
        bodyMedium = ConcatType.body,
        bodySmall = ConcatType.label,
        labelLarge = ConcatType.label.copy(fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
        labelMedium = ConcatType.label,
        labelSmall = ConcatType.caption,
        displayLarge = base.displayLarge.copy(fontFamily = Inter),
        displayMedium = base.displayMedium.copy(fontFamily = Inter),
        headlineLarge = base.headlineLarge.copy(fontFamily = Inter),
        headlineMedium = base.headlineMedium.copy(fontFamily = Inter),
    )
}

private val shapes = Shapes(
    extraSmall = RoundedCornerShape(Radii.xs),
    small = RoundedCornerShape(Radii.sm),
    medium = RoundedCornerShape(Radii.md),
    large = RoundedCornerShape(Radii.lg),
    extraLarge = RoundedCornerShape(Radii.xl),
)

@Composable
fun ConcatTheme(content: @Composable () -> Unit) {
    val scheme = if (BdTheme.light) lightColorScheme(
        primary = ConcatColors.accent,
        onPrimary = ConcatColors.onAccent,
        primaryContainer = ConcatColors.accentSoft,
        onPrimaryContainer = ConcatColors.accent,
        secondary = ConcatColors.accent,
        onSecondary = ConcatColors.onAccent,
        secondaryContainer = ConcatColors.raised,
        onSecondaryContainer = ConcatColors.fg,
        tertiary = ConcatColors.accent,
        background = ConcatColors.page,
        onBackground = ConcatColors.fg,
        surface = ConcatColors.launchPanel,
        onSurface = ConcatColors.fg,
        surfaceVariant = ConcatColors.raised,
        onSurfaceVariant = ConcatColors.fgMuted,
        surfaceContainerLowest = ConcatColors.page,
        surfaceContainerLow = ConcatColors.launchPanel,
        surfaceContainer = ConcatColors.panel,
        surfaceContainerHigh = ConcatColors.launchRaised,
        surfaceContainerHighest = ConcatColors.raised,
        outline = ConcatColors.lineStrong,
        outlineVariant = ConcatColors.line,
        error = ConcatColors.danger,
    ) else darkColorScheme(
        primary = ConcatColors.accent,
        onPrimary = ConcatColors.onAccent,
        primaryContainer = ConcatColors.accentSoft,
        onPrimaryContainer = ConcatColors.accent,
        secondary = ConcatColors.accent,
        onSecondary = ConcatColors.onAccent,
        secondaryContainer = ConcatColors.raised,
        onSecondaryContainer = ConcatColors.fg,
        tertiary = ConcatColors.accent,
        background = ConcatColors.page,
        onBackground = ConcatColors.fg,
        surface = ConcatColors.launchPanel,
        onSurface = ConcatColors.fg,
        surfaceVariant = ConcatColors.raised,
        onSurfaceVariant = ConcatColors.fgMuted,
        surfaceContainerLowest = ConcatColors.page,
        surfaceContainerLow = ConcatColors.launchPanel,
        surfaceContainer = ConcatColors.panel,
        surfaceContainerHigh = ConcatColors.launchRaised,
        surfaceContainerHighest = ConcatColors.raised,
        outline = ConcatColors.lineStrong,
        outlineVariant = ConcatColors.line,
        error = ConcatColors.danger,
    )
    MaterialTheme(
        colorScheme = scheme,
        typography = typography,
        shapes = shapes,
        content = content,
    )
}
