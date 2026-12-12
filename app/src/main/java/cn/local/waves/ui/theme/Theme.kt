package cn.local.waves.ui.theme

import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cn.local.waves.R

// bot 卡片实测配色：底 #0F1115、金 #D4B163、字 #F3F3F3/#9AA0AA/#6D717A、描边白 8%/5%。
val Bg = Color(0xFF0B0D11)
val BgTop = Color(0xFF12151B)
val Panel = Color(0xFF101318)
val Panel2 = Color(0xFF171B22)
val Tile = Color(0xFF1C212A)

val Stroke = Color(0x14FFFFFF)
val StrokeStrong = Color(0x33FFFFFF)

val TextMain = Color(0xFFF3F3F3)
val TextSub = Color(0xFF9AA0AA)
val TextDim = Color(0xFF6D717A)

// 金色是 bot 卡片的主调；青色只做交互/状态辅色，避免整屏发黄。
val Gold = Color(0xFFD4B163)
val GoldBright = Color(0xFFF1CF7C)
val Accent = Gold
val AccentDeep = Color(0xFFA9822F)
val Accent2 = AccentDeep
val Cyan = Color(0xFF5BD6CE)

val Rarity5 = Gold
val Rarity4 = Color(0xFFB272E8)
val Rarity3 = Color(0xFF6F93C9)

val Success = Color(0xFF63D39B)
val Danger = Color(0xFFF07171)

// 数字/英文标签：Oswald（condensed，接近 bot 的数值排版）；UID/时间可用 MonoFont。
val TechFont = FontFamily(Font(R.font.oswald_variable, weight = FontWeight.Normal))
val MonoFont = FontFamily(Font(R.font.jetbrains_mono, weight = FontWeight.Normal))

private val scheme = darkColorScheme(
    primary = Accent,
    onPrimary = Color(0xFF141005),
    secondary = Cyan,
    onSecondary = Color(0xFF03110F),
    tertiary = Rarity4,
    background = Bg,
    onBackground = TextMain,
    surface = Panel,
    onSurface = TextMain,
    surfaceVariant = Panel2,
    onSurfaceVariant = TextSub,
    outline = Color(0xFF333A45),
    outlineVariant = Stroke,
    error = Danger,
)

private val typography = Typography(
    headlineMedium = TextStyle(fontSize = 26.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.3.sp),
    headlineSmall = TextStyle(fontSize = 21.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.2.sp),
    titleLarge = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.SemiBold),
    titleMedium = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Medium),
    titleSmall = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.2.sp),
    bodyLarge = TextStyle(fontSize = 14.sp),
    bodyMedium = TextStyle(fontSize = 13.sp),
    bodySmall = TextStyle(fontSize = 12.sp),
    labelLarge = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.4.sp),
    labelMedium = TextStyle(fontSize = 11.sp, letterSpacing = 0.6.sp),
    labelSmall = TextStyle(fontSize = 10.sp, letterSpacing = 0.4.sp),
)

private val shapes = Shapes(
    extraSmall = CutCornerShape(4.dp),
    small = CutCornerShape(8.dp),
    medium = CutCornerShape(12.dp),
    large = CutCornerShape(16.dp),
    extraLarge = CutCornerShape(20.dp),
)

@Composable
fun WavesTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = scheme, typography = typography, shapes = shapes, content = content)
}