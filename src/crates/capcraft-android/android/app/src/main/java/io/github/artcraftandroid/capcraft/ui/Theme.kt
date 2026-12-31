package io.github.artcraftandroid.capcraft.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/** EmoCut's midnight-violet editor palette. */
object Palette {
    val Black = Color(0xFF0C0B12)
    /** The editor's chrome: top bar, timeline and dock. */
    val Chrome = Color(0xFF12111B)
    /** Panels and sheets over the editor. */
    val Panel = Color(0xFF201B2E)
    /** Cards and raised rows. */
    val Card = Color(0xFF292338)
    val CardPressed = Color(0xFF382D4B)
    val Divider = Color(0xFF352B48)
    val Accent = Color(0xFFC3A2FF)
    val Rose = Color(0xFFF19BC9)
    val Mint = Color(0xFF61E2C9)
    val Gold = Color(0xFFFFDFA3)
    val ActionGradient = Brush.horizontalGradient(listOf(Accent, Rose))
    val StudioGradient = Brush.horizontalGradient(listOf(Color(0xFF3B2D61), Color(0xFF553563)))
    /** Words on the accent: the Export button's dark ink. */
    val OnAccent = Color(0xFF190D35)
    /** The editor's top part: top bar, preview surround and play bar. */
    val EditorTop = Color(0xFF16131F)
    /** The timeline and the bottom bar under it. */
    val Timeline = Color(0xFF1B1726)
    /** The bottom bar while a clip is selected, and the panels. */
    val DockSelected = Color(0xFF2D2441)
    /** The back button of a bottom bar level. */
    val DockBack = Color(0xFF45385E)
    /** Labels and icons in the bottom bar. */
    val DockText = Color(0xFFE5DDF5)
    /** The resolution chip in the top bar. */
    val Chip = Color(0xFF342B4A)
    /** The "add audio" / "add text" rows and their tiles. */
    val HintRow = Color(0xFF2D2441)
    val HintIcon = Color(0xFFB1A1C7)
    val Text = Color(0xFFFFFFFF)
    val TextSecondary = Color(0xFFC7B9DE)
    val TextTertiary = Color(0xFF9988B5)
    val Disabled = Color(0xFF676078)
    /** Timeline clip colours by row. */
    val TextClip = Color(0xFFE67300)
    /** Captions, a lighter amber than titles. */
    val CaptionClip = Color(0xFFDA9208)
    val EffectClip = Color(0xFFA77BFF)
    val FilterClip = Color(0xFFF47DBF)
    val StickerClip = Color(0xFFDCB108)
    val AudioClip = Color(0xFF285359)
    /** Beat marks on sound clips. */
    val Beat = Color(0xFFFFD60A)
    val AudioWave = Color(0xFF61E2C9)
    val OverlayClip = Color(0xFF362B4D)
    val Danger = Color(0xFFFF4D4F)
}

object Type {
    val Title = TextStyle(color = Palette.Text, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
    val Body = TextStyle(color = Palette.Text, fontSize = 14.sp)
    val BodyStrong = TextStyle(color = Palette.Text, fontSize = 14.sp, fontWeight = FontWeight.Medium)
    val Small = TextStyle(color = Palette.TextSecondary, fontSize = 12.sp)
    val Tiny = TextStyle(color = Palette.TextSecondary, fontSize = 10.sp)
    val DockLabel = TextStyle(color = Palette.Text, fontSize = 10.sp)
}

@Composable
fun CapCraftTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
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
        ),
        content = content,
    )
}
