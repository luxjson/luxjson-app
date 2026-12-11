package com.luxjson.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.luxjson.R
import com.luxjson.data.AppSettings

private val LightPrimary = Color(0xFF1434CB)
private val LightBackground = Color(0xFFF9F9FF)
private val LightSurface = Color(0xFFF9F9FF)
private val LightCard = Color(0xFFFFFFFF)
private val LightSurfaceVariant = Color(0xFFE2E2EC)
private val LightOnSurface = Color(0xFF1A1B20)
private val LightOnVariant = Color(0xFF45464F)
private val LightOutline = Color(0xFF767780)
private val LightError = Color(0xFFBA1A1A)
private val LightSuccess = Color(0xFF2E6B45)

private val DarkPrimary = Color(0xFFB9C3FF)
private val DarkBackground = Color(0xFF101116)
private val DarkSurface = Color(0xFF101116)
private val DarkCard = Color(0xFF1A1B20)
private val DarkSurfaceVariant = Color(0xFF45464F)
private val DarkOnSurface = Color(0xFFE3E2E8)
private val DarkOnVariant = Color(0xFFC6C6D0)
private val DarkOutline = Color(0xFF90909A)
private val DarkError = Color(0xFFFFB4AB)
private val DarkSuccess = Color(0xFF9DD5AD)

val LuxFont = FontFamily(Font(R.font.lux_firs_neue, FontWeight.Normal))

val AccentColors = mapOf(
    "blue" to Color(0xFF1434CB),
    "violet" to Color(0xFF7C4DFF),
    "cyan" to Color(0xFF00A6C7),
    "pink" to Color(0xFFE84A8A),
    "green" to Color(0xFF22A06B),
    "orange" to Color(0xFFF59E0B)
)

/**
 * Material 3's baseline ColorScheme has no "success" role. Status like "online"/"live" is a
 * real product semantic, so it belongs in the design system as a first-class token instead of
 * being hardcoded per-screen (which breaks dark mode, AMOLED and accent theming).
 */
data class LuxExtendedColors(
    val success: Color,
    val onSuccess: Color
)

val LocalLuxExtendedColors = androidx.compose.runtime.staticCompositionLocalOf {
    LuxExtendedColors(success = LightSuccess, onSuccess = Color.White)
}

val MaterialTheme.luxColors: LuxExtendedColors
    @Composable
    get() = LocalLuxExtendedColors.current

@Composable
fun LuxTheme(settings: AppSettings, content: @Composable () -> Unit) {
    val systemDark = isSystemInDarkTheme()
    val dark = when (settings.themeMode) {
        "light" -> false
        "dark" -> true
        else -> systemDark
    }
    val context = LocalContext.current
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            view.context.findActivity()?.window?.let { window ->
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !dark
                controller.isAppearanceLightNavigationBars = !dark
            }
        }
    }
    val baseDensity = LocalDensity.current
    val densityScale = if (settings.density == "compact") 0.9f else 1f
    val dynamic = settings.materialYou && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val base = when {
        settings.amoledMode && dark -> darkColorScheme(
            primary = DarkPrimary,
            onPrimary = Color(0xFF08248D),
            primaryContainer = Color(0xFF0F2FBC),
            onPrimaryContainer = Color(0xFFDDE2FF),
            secondary = Color(0xFFC3C6DD),
            onSecondary = Color(0xFF2D3040),
            secondaryContainer = Color(0xFF30303A),
            onSecondaryContainer = Color(0xFFDFE2F9),
            tertiary = Color(0xFFE6B9D7),
            onTertiary = Color(0xFF44263D),
            background = Color.Black,
            onBackground = DarkOnSurface,
            surface = Color.Black,
            surfaceContainerLow = Color(0xFF050505),
            onSurface = DarkOnSurface,
            surfaceVariant = Color(0xFF1A1A1A),
            onSurfaceVariant = DarkOnVariant,
            outline = DarkOutline,
            error = DarkError
        )
        dynamic && dark -> dynamicDarkColorScheme(context)
        dynamic && !dark -> dynamicLightColorScheme(context)
        dark -> darkColorScheme(
            primary = DarkPrimary,
            onPrimary = Color(0xFF08248D),
            primaryContainer = Color(0xFF0F2FBC),
            onPrimaryContainer = Color(0xFFDDE2FF),
            secondary = Color(0xFFC3C6DD),
            onSecondary = Color(0xFF2D3040),
            secondaryContainer = Color(0xFF454859),
            onSecondaryContainer = Color(0xFFDFE2F9),
            tertiary = Color(0xFFE6B9D7),
            onTertiary = Color(0xFF44263D),
            background = DarkBackground,
            onBackground = DarkOnSurface,
            surface = DarkSurface,
            surfaceContainerLow = DarkCard,
            onSurface = DarkOnSurface,
            surfaceVariant = DarkSurfaceVariant,
            onSurfaceVariant = DarkOnVariant,
            outline = DarkOutline,
            error = DarkError
        )
        else -> lightColorScheme(
            primary = LightPrimary,
            onPrimary = Color.White,
            primaryContainer = Color(0xFFDDE2FF),
            onPrimaryContainer = Color(0xFF00145C),
            secondary = Color(0xFF5B5F71),
            onSecondary = Color.White,
            secondaryContainer = Color(0xFFDFE2F9),
            onSecondaryContainer = Color(0xFF181B2B),
            tertiary = Color(0xFF76546D),
            onTertiary = Color.White,
            background = LightBackground,
            onBackground = LightOnSurface,
            surface = LightSurface,
            surfaceContainerLow = LightCard,
            onSurface = LightOnSurface,
            surfaceVariant = LightSurfaceVariant,
            onSurfaceVariant = LightOnVariant,
            outline = LightOutline,
            error = LightError
        )
    }
    val accent = AccentColors[settings.accent] ?: LightPrimary
    val cardSurface = when {
        dark && settings.amoledMode -> Color(0xFF050505)
        dark -> DarkCard
        else -> LightCard
    }
    val themedBase = base.copy(surfaceContainerLow = cardSurface)
    val scheme = if (!settings.materialYou && settings.accent != "blue") {
        themedBase.copy(
            primary = accent,
            primaryContainer = if (dark) accent.copy(alpha = 0.333f) else accent.copy(alpha = 0.094f)
        )
    } else themedBase
    val typography = androidx.compose.material3.Typography(
        displayLarge = TextStyle(fontFamily = LuxFont, fontWeight = FontWeight.Normal, fontSize = 42.sp, lineHeight = 46.sp),
        displayMedium = TextStyle(fontFamily = LuxFont, fontWeight = FontWeight.Normal, fontSize = 38.sp, lineHeight = 42.sp),
        headlineLarge = TextStyle(fontFamily = LuxFont, fontWeight = FontWeight.Normal, fontSize = 31.sp, lineHeight = 36.sp),
        headlineMedium = TextStyle(fontFamily = LuxFont, fontWeight = FontWeight.Normal, fontSize = 27.sp, lineHeight = 31.sp),
        titleLarge = TextStyle(fontFamily = LuxFont, fontWeight = FontWeight.Normal, fontSize = 22.sp, lineHeight = 27.sp),
        titleMedium = TextStyle(fontFamily = LuxFont, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 21.sp),
        bodyLarge = TextStyle(fontFamily = LuxFont, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 22.sp),
        bodyMedium = TextStyle(fontFamily = LuxFont, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 20.sp),
        bodySmall = TextStyle(fontFamily = LuxFont, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 17.sp),
        labelLarge = TextStyle(fontFamily = LuxFont, fontWeight = FontWeight.Bold, fontSize = 14.sp, lineHeight = 18.sp),
        labelMedium = TextStyle(fontFamily = LuxFont, fontWeight = FontWeight.Bold, fontSize = 11.sp, lineHeight = 15.sp),
        labelSmall = TextStyle(fontFamily = LuxFont, fontWeight = FontWeight.Bold, fontSize = 10.sp, lineHeight = 13.sp)
    )
    val extendedColors = if (dark) {
        LuxExtendedColors(success = DarkSuccess, onSuccess = Color(0xFF0B3A1C))
    } else {
        LuxExtendedColors(success = LightSuccess, onSuccess = Color.White)
    }
    CompositionLocalProvider(
        LocalDensity provides Density(
            density = baseDensity.density * densityScale,
            fontScale = baseDensity.fontScale
        ),
        LocalLuxExtendedColors provides extendedColors
    ) {
        MaterialTheme(colorScheme = scheme, typography = typography, content = content)
    }
}


private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
