package com.cleanfolder.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.cleanfolder.app.R

enum class Appearance { SYSTEM, LIGHT, DARK }

private class Palette(
    val background: Color,
    val card: Color,
    val text: Color,
    val quietText: Color,
    /** Filled things. Text on it is white, in both themes. */
    val main: Color,
    /** Icons and words to press. On a dark page [main] would be too dark for them. */
    val tint: Color,
    val soft: Color,
    /** The part of a button that is not filled yet. */
    val waiting: Color,
    val done: Color,
    val doneSoft: Color,
    val line: Color,
    val error: Color,
)

/** Filled, for what is lost for ever. Text on it is white, in both themes. */
private val Danger = Color(0xFFC5303A)

private val Light =
    Palette(
        background = Color(0xFFFFFFFF),
        card = Color(0xFFF2F5FC),
        text = Color(0xFF141A2E),
        quietText = Color(0xFF5A6380),
        main = Color(0xFF2747D9),
        tint = Color(0xFF2747D9),
        soft = Color(0xFFE6ECFD),
        waiting = Color(0xFF5F6E9E),
        done = Color(0xFF0B7A50),
        doneSoft = Color(0xFFD5F0E3),
        line = Color(0xFFE2E7F3),
        error = Color(0xFFA3162B),
    )

private val Dark =
    Palette(
        background = Color(0xFF0F1220),
        card = Color(0xFF1B2136),
        text = Color(0xFFE8EBF7),
        quietText = Color(0xFFA7B0CE),
        main = Color(0xFF3452E1),
        tint = Color(0xFFAFC0FF),
        soft = Color(0xFF232B47),
        waiting = Color(0xFF3A4470),
        done = Color(0xFF7BDCB0),
        doneSoft = Color(0xFF15392B),
        line = Color(0xFF2C3555),
        error = Color(0xFFFFB3B8),
    )

/** What each color of the app is called in Material: [Palette.tint] is secondary, done is tertiary. */
private fun Palette.colors() =
    lightColorScheme(
        primary = main,
        onPrimary = Color.White,
        primaryContainer = main,
        onPrimaryContainer = Color.White,
        inversePrimary = waiting,
        secondary = tint,
        onSecondary = background,
        secondaryContainer = soft,
        onSecondaryContainer = text,
        tertiary = done,
        onTertiary = background,
        tertiaryContainer = doneSoft,
        onTertiaryContainer = done,
        background = background,
        onBackground = text,
        surface = background,
        onSurface = text,
        surfaceVariant = soft,
        onSurfaceVariant = quietText,
        surfaceTint = main,
        inverseSurface = text,
        inverseOnSurface = background,
        error = error,
        onError = background,
        errorContainer = Danger,
        onErrorContainer = Color.White,
        outline = quietText,
        outlineVariant = line,
        scrim = Color.Black,
        surfaceBright = card,
        surfaceDim = background,
        surfaceContainerLowest = background,
        surfaceContainerLow = card,
        surfaceContainer = card,
        surfaceContainerHigh = card,
        surfaceContainerHighest = card,
        primaryFixed = main,
        primaryFixedDim = main,
        onPrimaryFixed = Color.White,
        onPrimaryFixedVariant = Color.White,
        secondaryFixed = soft,
        secondaryFixedDim = soft,
        onSecondaryFixed = text,
        onSecondaryFixedVariant = text,
        tertiaryFixed = doneSoft,
        tertiaryFixedDim = doneSoft,
        onTertiaryFixed = done,
        onTertiaryFixedVariant = done,
    )

/** One file with every weight, for English and Hebrew. Its digits are equally wide, so a number that counts stands still. */
@OptIn(ExperimentalTextApi::class)
private val Heebo =
    FontFamily(
        listOf(FontWeight.Normal, FontWeight.Medium, FontWeight.SemiBold, FontWeight.Bold).map {
            Font(R.font.heebo, it, variationSettings = FontVariation.Settings(it, FontStyle.Normal))
        },
    )

private fun TextStyle.inHeebo(weight: FontWeight? = fontWeight) =
    copy(fontFamily = Heebo, fontWeight = weight, fontFeatureSettings = "tnum", letterSpacing = 0.sp)

private val AppType =
    Typography().run {
        Typography(
            displayLarge = displayLarge.inHeebo(FontWeight.Bold),
            displayMedium = displayMedium.inHeebo(FontWeight.Bold),
            displaySmall = displaySmall.inHeebo(FontWeight.Bold),
            headlineLarge = headlineLarge.inHeebo(FontWeight.Bold),
            headlineMedium = headlineMedium.inHeebo(FontWeight.SemiBold),
            headlineSmall = headlineSmall.inHeebo(FontWeight.SemiBold),
            titleLarge = titleLarge.inHeebo(FontWeight.SemiBold),
            titleMedium = titleMedium.inHeebo(FontWeight.SemiBold),
            titleSmall = titleSmall.inHeebo(FontWeight.SemiBold),
            bodyLarge = bodyLarge.inHeebo(),
            bodyMedium = bodyMedium.inHeebo(),
            bodySmall = bodySmall.inHeebo(),
            labelLarge = labelLarge.inHeebo(FontWeight.SemiBold),
            labelMedium = labelMedium.inHeebo(),
            labelSmall = labelSmall.inHeebo(),
        )
    }

@Composable
fun AppTheme(
    choice: Appearance,
    content: @Composable () -> Unit,
) {
    val dark =
        when (choice) {
            Appearance.SYSTEM -> isSystemInDarkTheme()
            Appearance.LIGHT -> false
            Appearance.DARK -> true
        }
    MaterialTheme(colorScheme = (if (dark) Dark else Light).colors(), typography = AppType) {
        ClockFor(dark)
        CompositionLocalProvider(LocalInk provides if (dark) DarkInk else LightInk) {
            Surface(Modifier.fillMaxSize(), content = content)
        }
    }
}

/** Under red words, for what cannot be undone but is not the main thing here. */
val ColorScheme.softError get() = error.copy(alpha = SOFT).compositeOver(background)

private const val SOFT = 0.14f
