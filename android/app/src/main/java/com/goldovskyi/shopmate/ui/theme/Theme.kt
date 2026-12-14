package com.goldovskyi.shopmate.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.goldovskyi.shopmate.R

/*
 * Стилізація інтерфейсу (розділ 3) у стилі Atlassian Design System (Confluence, Jira):
 * шрифт Inter, плоскі поверхні з тонкою рамкою, мінімальні заокруглення 3–4 dp,
 * синій бренд-колір і нейтральні сірі тексти. Градієнтів і тіней немає.
 */

// Нейтральні кольори (тексти, фони, рамки)
val Text = Color(0xFF172B4D)
val TextSubtle = Color(0xFF44546F)
val TextSubtlest = Color(0xFF626F86)
val Border = Color(0xFFDCDFE4)
val BgNeutral = Color(0xFFF7F8F9)
val BgNeutralHover = Color(0xFFF1F2F4)

// Бренд і стани
val Blue = Color(0xFF1868DB)
val BlueText = Color(0xFF0C66E4)
val BlueSubtle = Color(0xFFE9F2FF)
val Green = Color(0xFF1F845A)
val GreenText = Color(0xFF216E4E)
val GreenSubtle = Color(0xFFDCFFF1)
val Red = Color(0xFFC9372C)
val RedText = Color(0xFFAE2E24)
val RedSubtle = Color(0xFFFFECEB)
val Yellow = Color(0xFFE2B203)
val Star = Yellow

private val LightColors = lightColorScheme(
    primary = Blue,
    onPrimary = Color.White,
    primaryContainer = BlueSubtle,
    onPrimaryContainer = BlueText,
    // secondaryContainer Material3 використовує для вибраних чипів і вкладок: робимо його «вибраним синім»
    secondary = Red,
    onSecondary = Color.White,
    secondaryContainer = BlueSubtle,
    onSecondaryContainer = BlueText,
    tertiary = GreenText,
    onTertiary = Color.White,
    tertiaryContainer = GreenSubtle,
    onTertiaryContainer = GreenText,
    error = Red,
    errorContainer = RedSubtle,
    onErrorContainer = RedText,
    background = Color.White,
    onBackground = Text,
    surface = Color.White,
    onSurface = Text,
    surfaceVariant = BgNeutral,
    onSurfaceVariant = TextSubtle,
    surfaceTint = Color.Transparent,
    // Прибираємо тонування поверхонь Material3: панелі, діалоги й картки лишаються білими
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color.White,
    surfaceContainer = Color.White,
    surfaceContainerHigh = Color.White,
    surfaceContainerHighest = BgNeutral,
    outline = Border,
    outlineVariant = Border,
)

/** Inter — відкритий шрифт, найближчий до фірмового шрифту Atlassian. Файли лежать у res/font. */
val Inter = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
    Font(R.font.inter_bold, FontWeight.Bold),
)

private fun style(size: Int, line: Int, weight: FontWeight = FontWeight.Normal, spacing: Float = 0f) =
    TextStyle(fontFamily = Inter, fontSize = size.sp, lineHeight = line.sp, fontWeight = weight, letterSpacing = spacing.sp, color = Color.Unspecified)

val AppTypography = Typography(
    headlineSmall = style(20, 24, FontWeight.SemiBold, -0.2f),
    titleLarge = style(18, 22, FontWeight.SemiBold, -0.1f),
    titleMedium = style(16, 20, FontWeight.SemiBold),
    titleSmall = style(14, 20, FontWeight.SemiBold),
    bodyLarge = style(16, 24),
    bodyMedium = style(14, 20),
    bodySmall = style(12, 16),
    labelLarge = style(14, 20, FontWeight.Medium),
    labelMedium = style(12, 16, FontWeight.Medium),
    labelSmall = style(11, 14, FontWeight.Bold, 0.2f),
)

val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(3.dp),
    small = RoundedCornerShape(3.dp),
    medium = RoundedCornerShape(4.dp),
    large = RoundedCornerShape(4.dp),
    extraLarge = RoundedCornerShape(8.dp),
)

@Composable
fun ShopMateTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LightColors,
        typography = AppTypography,
        shapes = AppShapes,
        content = content,
    )
}
