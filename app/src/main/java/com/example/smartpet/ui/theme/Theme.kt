package com.example.smartpet.ui.theme

import android.os.Build
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

@Immutable
data class SmartPetExtendedColors(
    val cardBorder: Color,
    val accentGradientStart: Color,
    val accentGradientMid: Color,
    val accentGradientEnd: Color,
    val connected: Color,
    val connectedContainer: Color,
    val serving: Color,
    val servingContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val emergency: Color,
    val emergencyContainer: Color
)

private val DarkExtendedColors = SmartPetExtendedColors(
    cardBorder = MidnightCardBorder,
    accentGradientStart = CobaltBlue,
    accentGradientMid = ElectricViolet,
    accentGradientEnd = NeonViolet,
    connected = EmeraldConnected,
    connectedContainer = EmeraldContainer,
    serving = CyanServing,
    servingContainer = CyanContainer,
    warning = AmberWarning,
    warningContainer = AmberContainer,
    emergency = CoralEmergency,
    emergencyContainer = CoralContainer
)

private val LightExtendedColors = SmartPetExtendedColors(
    cardBorder = FrostCardBorder,
    accentGradientStart = DeepIndigoBlue,
    accentGradientMid = RoyalPurple,
    accentGradientEnd = ElectricViolet,
    connected = Color(0xFF059669),
    connectedContainer = Color(0xFFD1FAE5),
    serving = Color(0xFF0891B2),
    servingContainer = Color(0xFFCFFAFE),
    warning = Color(0xFFD97706),
    warningContainer = Color(0xFFFEF3C7),
    emergency = Color(0xFFE11D48),
    emergencyContainer = Color(0xFFFFE4E6)
)

val LocalSmartPetColors = staticCompositionLocalOf { DarkExtendedColors }

private val MidnightDarkColorScheme = darkColorScheme(
    primary = ElectricViolet,
    onPrimary = Color.White,
    primaryContainer = ElectricVioletContainer,
    onPrimaryContainer = IceWhiteText,
    secondary = CobaltBlue,
    onSecondary = Color.White,
    secondaryContainer = CobaltBlueContainer,
    onSecondaryContainer = IceWhiteText,
    tertiary = NeonViolet,
    onTertiary = Color.White,
    background = MidnightBg,
    onBackground = IceWhiteText,
    surface = MidnightSurface,
    onSurface = IceWhiteText,
    surfaceVariant = MidnightCard,
    onSurfaceVariant = MutedPeriwinkle,
    outline = MidnightCardBorder,
    error = CoralEmergency,
    onError = Color.White,
    errorContainer = CoralContainer,
    onErrorContainer = IceWhiteText
)

private val FrostLightColorScheme = lightColorScheme(
    primary = RoyalPurple,
    onPrimary = Color.White,
    primaryContainer = RoyalPurpleContainer,
    onPrimaryContainer = DeepNavyText,
    secondary = DeepIndigoBlue,
    onSecondary = Color.White,
    secondaryContainer = DeepIndigoContainer,
    onSecondaryContainer = DeepNavyText,
    tertiary = ElectricViolet,
    onTertiary = Color.White,
    background = FrostBg,
    onBackground = DeepNavyText,
    surface = FrostSurface,
    onSurface = DeepNavyText,
    surfaceVariant = FrostSurfaceVariant,
    onSurfaceVariant = SlateIndigoText,
    outline = FrostCardBorder,
    error = Color(0xFFE11D48),
    onError = Color.White
)

@Composable
fun SmartPetTheme(
    darkTheme: Boolean = true,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }

        darkTheme -> MidnightDarkColorScheme
        else -> FrostLightColorScheme
    }

    val extendedColors = if (darkTheme) DarkExtendedColors else LightExtendedColors

    CompositionLocalProvider(LocalSmartPetColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = SmartPetTypography,
            content = content
        )
    }
}
