package io.github.artcraftandroid.capcraft.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/** EmoCut Studio’s dark editing workspace and clear cyan action palette. */
object Palette {
    val Black = Color(0xFF101214)
    /** The editor's chrome: top bar, timeline and dock. */
    val Chrome = Color(0xFF15181A)
    /** Panels and sheets over the editor. */
    val Panel = Color(0xFF1B1E20)
    /** Cards and raised rows. */
    val Card = Color(0xFF23272A)
    val CardPressed = Color(0xFF2D3235)
    val Divider = Color(0xFF34393D)
    val Accent = Color(0xFF46DAEF)
    val Rose = Color(0xFFF0A78D)
    val Mint = Color(0xFF46DAEF)
    val Gold = Color(0xFFF4D49B)
    // Legacy brush names retained for callers; flat fills avoid decorative gradient drawing.
    val ActionGradient = SolidColor(Accent)
    val StudioGradient = SolidColor(Card)
    /** Words on the accent: the Export button's dark ink. */
    val OnAccent = Color(0xFF101922)
    /** The editor's top part: top bar, preview surround and play bar. */
    val EditorTop = Color(0xFF181B1D)
    /** The timeline and the bottom bar under it. */
    val Timeline = Color(0xFF1B1E20)
    /** The bottom bar while a clip is selected, and the panels. */
    val DockSelected = Color(0xFF262B2E)
    /** The back button of a bottom bar level. */
    val DockBack = Color(0xFF353C40)
    /** Labels and icons in the bottom bar. */
    val DockText = Color(0xFFE1E6E7)
    /** The resolution chip in the top bar. */
    val Chip = Color(0xFF2B3033)
    /** The "add audio" / "add text" rows and their tiles. */
    val HintRow = Color(0xFF272C2F)
    val HintIcon = Color(0xFFB5C1C3)
    val Text = Color(0xFFF5F8F8)
    val TextSecondary = Color(0xFFC0C9CB)
    val TextTertiary = Color(0xFFA0ABAE)
    val Disabled = Color(0xFF788588)
    /** Timeline clip colours by row. */
    val TextClip = Color(0xFF87502C)
    /** Captions, a lighter amber than titles. */
    val CaptionClip = Color(0xFF82652B)
    val EffectClip = Color(0xFF2D665C)
    val FilterClip = Color(0xFF315B77)
    val StickerClip = Color(0xFF77632B)
    val AudioClip = Color(0xFF2C555B)
    /** Beat marks on sound clips. */
    val Beat = Color(0xFFF4D49B)
    val AudioWave = Color(0xFF46DAEF)
    val OverlayClip = Color(0xFF394A50)
    val Danger = Color(0xFFFF8184)
}

object Type {
    val Title = TextStyle(color = Palette.Text, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
    val Body = TextStyle(color = Palette.Text, fontSize = 14.sp)
    val BodyStrong = TextStyle(color = Palette.Text, fontSize = 14.sp, fontWeight = FontWeight.Medium)
    val Small = TextStyle(color = Palette.TextSecondary, fontSize = 12.sp)
    val Tiny = TextStyle(color = Palette.TextSecondary, fontSize = 10.sp)
    val DockLabel = TextStyle(color = Palette.Text, fontSize = 10.sp)
}

private val EditorScheme = darkColorScheme(
            primary = Palette.Accent,
            onPrimary = Palette.OnAccent,
            secondary = Palette.Mint,
            tertiary = Palette.Rose,
            surfaceVariant = Palette.Card,
            onSurfaceVariant = Palette.TextSecondary,
            outline = Palette.Divider,
            background = Palette.Black,
            surface = Palette.Panel,
            onSurface = Palette.Text,
            onBackground = Palette.Text,
            primaryContainer = Palette.CardPressed,
            onPrimaryContainer = Palette.Text,
            secondaryContainer = Palette.Card,
            onSecondaryContainer = Palette.Text,
            error = Palette.Danger,
            onError = Palette.Black,
            onSecondary = Palette.OnAccent,
            onTertiary = Palette.OnAccent,
            tertiaryContainer = Palette.Card,
            onTertiaryContainer = Palette.Text,
            errorContainer = Palette.Card,
            onErrorContainer = Palette.Danger,
            surfaceTint = Palette.Panel,
            outlineVariant = Palette.Divider,
            surfaceBright = Palette.CardPressed,
            surfaceDim = Palette.Chrome,
            surfaceContainer = Palette.Panel,
            surfaceContainerHigh = Palette.Card,
            surfaceContainerHighest = Palette.CardPressed,
            surfaceContainerLow = Palette.Chrome,
            surfaceContainerLowest = Palette.Black,
            inverseSurface = Palette.Text,
            inverseOnSurface = Palette.Black,
            inversePrimary = Palette.OnAccent,
        )

@Composable
fun CapCraftTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = EditorScheme, content = content)
}


/** Soft daylight home palette, separate from the dark editing and media workspace. */
object HomePalette {
    val Background = Color(0xFFFEFEFF)
    val Ink = Color(0xFF151C2B)
    val Muted = Color(0xFF526174)
    val Tertiary = Color(0xFF68778A)
    val Divider = Color(0xFFE0E6EF)
    val Tile = Color(0xFFF3F6FC)
    val Card = Color(0xFFF8FAFF)
    val Field = Color(0xFFEEF3FA)
    val Ring = Color(0xFF8393A8)
    val Grabber = Color(0xFFBAC6D5)
    val More = Color(0xFFE5EEFB)
    val Round = Color(0xFFEAF2FD)
    val Accent = Color(0xFF075F86)
    val OnAccent = Color.White
    val ActionFill = Color(0xFFE0E6FC)
    val ActionInk = Color(0xFF10243E)
    val HeroTop = Color(0xFF426CD4)
    val HeroMiddle = Color(0xFF6059D7)
    val HeroBottom = Color(0xFFD6DDF7)
    val HeroNav = Color(0xFF3B4FA6)
    val HeroCaption = Color(0xFFFFFFFF)
    val HeroActionEnd = Color(0xFF9CAAF2)
    val HeroRight = Color(0xFF6349DD)
    val HeroFade = Color(0xFFE1E4FB)
    val Danger = Color(0xFFB52838)
    val Warm = Color(0xFF80501A)
}

private val HomeScheme = lightColorScheme(
    primary = HomePalette.Accent, onPrimary = HomePalette.OnAccent,
    primaryContainer = HomePalette.ActionFill, onPrimaryContainer = HomePalette.ActionInk,
    secondary = HomePalette.Accent, onSecondary = HomePalette.OnAccent,
    secondaryContainer = HomePalette.More, onSecondaryContainer = HomePalette.Ink,
    tertiary = HomePalette.Warm, onTertiary = Color.White,
    tertiaryContainer = HomePalette.Field, onTertiaryContainer = HomePalette.Ink,
    background = HomePalette.Background, onBackground = HomePalette.Ink,
    surface = HomePalette.Background, onSurface = HomePalette.Ink,
    surfaceVariant = HomePalette.Tile, onSurfaceVariant = HomePalette.Muted,
    surfaceTint = HomePalette.Background, outline = HomePalette.Ring,
    outlineVariant = HomePalette.Divider, surfaceBright = HomePalette.Background,
    surfaceDim = HomePalette.Field, surfaceContainer = HomePalette.Card,
    surfaceContainerHigh = HomePalette.Tile, surfaceContainerHighest = HomePalette.Field,
    surfaceContainerLow = HomePalette.Background, surfaceContainerLowest = HomePalette.Background,
    error = HomePalette.Danger, onError = Color.White, errorContainer = HomePalette.Field,
    onErrorContainer = HomePalette.Danger,
)

@Composable
fun CapCraftHomeTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = HomeScheme, content = content)
}
