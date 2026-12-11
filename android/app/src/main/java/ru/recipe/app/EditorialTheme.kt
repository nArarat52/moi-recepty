package ru.recipe.app

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val EditorialPaper = Color(0xFFFAF3E9)
val EditorialRaised = Color(0xFFFFF9F1)
val EditorialField = Color(0xFFF4EBDD)
val EditorialSoft = Color(0xFFEEECDF)
val EditorialInk = Color(0xFF202E24)
val EditorialPine = Color(0xFF233E2B)
val EditorialMuted = Color(0xFF655B51)
val EditorialRust = Color(0xFF9B4224)
val EditorialBorder = Color(0xFFD5C3AE)
val EditorialRule = Color(0xFFE5D7C8)
val EditorialGreenWash = Color(0xFFE6EBDF)
val EditorialRedWash = Color(0xFFF8E8E0)

@OptIn(ExperimentalTextApi::class)
val EditorialSerif = FontFamily(
    Font(R.font.lora, FontWeight.Normal, variationSettings = FontVariation.Settings(FontVariation.weight(400))),
    Font(R.font.lora, FontWeight.Bold, variationSettings = FontVariation.Settings(FontVariation.weight(700))),
)

private val editorialColors = lightColorScheme(
    primary = EditorialPine,
    onPrimary = EditorialPaper,
    primaryContainer = EditorialGreenWash,
    onPrimaryContainer = EditorialPine,
    secondary = EditorialPine,
    onSecondary = EditorialPaper,
    secondaryContainer = EditorialSoft,
    onSecondaryContainer = EditorialInk,
    tertiary = EditorialRust,
    onTertiary = EditorialPaper,
    background = EditorialPaper,
    onBackground = EditorialInk,
    surface = EditorialPaper,
    onSurface = EditorialInk,
    surfaceContainerLowest = EditorialRaised,
    surfaceContainerLow = EditorialField,
    surfaceContainer = EditorialField,
    surfaceContainerHigh = EditorialSoft,
    surfaceContainerHighest = EditorialGreenWash,
    surfaceVariant = EditorialSoft,
    onSurfaceVariant = EditorialMuted,
    outline = EditorialBorder,
    outlineVariant = EditorialRule,
    error = EditorialRust,
    errorContainer = EditorialRedWash,
    onError = EditorialPaper,
    onErrorContainer = EditorialRust,
)

private fun display(size: Int, line: Int) = TextStyle(
    fontFamily = EditorialSerif,
    fontWeight = FontWeight.Bold,
    fontSize = size.sp,
    lineHeight = line.sp,
)

private val editorialType = Typography(
    displaySmall = display(37, 41),
    headlineLarge = display(30, 36),
    headlineMedium = display(28, 35),
    headlineSmall = display(23, 30),
    titleLarge = display(19, 25),
)

@Composable
fun EditorialTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = editorialColors, typography = editorialType, content = content)
}
