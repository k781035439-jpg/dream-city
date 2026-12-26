package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.data.model.ThemeMode

private val DayColorScheme = lightColorScheme(
    primary = BrandEmerald,
    onPrimary = Color.White,
    primaryContainer = BrandEmeraldSoft,
    onPrimaryContainer = BrandEmerald,
    secondary = BrandOrange,
    onSecondary = Color.White,
    secondaryContainer = BrandOrangeSoft,
    onSecondaryContainer = BrandOrangeDark,
    tertiary = BrandEmeraldLight,
    onTertiary = Color.White,
    background = CreamBackground,
    onBackground = EspressoText,
    surface = CreamSurface,
    onSurface = EspressoText,
    surfaceVariant = CreamElevated,
    onSurfaceVariant = OliveMuted,
    outline = CreamOutline,
    outlineVariant = Color(0xFFE5E7EB),
    error = StatusDanger,
    onError = Color.White,
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF991B1B)
)

private val NightColorScheme = darkColorScheme(
    primary = RoyalAmber,
    onPrimary = Color(0xFF042116),
    primaryContainer = Color(0xFF0D3326),
    onPrimaryContainer = WarmGold,
    secondary = BrandOrange,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF3A1F0D),
    onSecondaryContainer = Color(0xFFFDBA74),
    tertiary = WarmGold,
    onTertiary = Color(0xFF042116),
    background = ObsidianInk,
    onBackground = ChampagneWhite,
    surface = CharcoalSurface,
    onSurface = ChampagneWhite,
    surfaceVariant = CharcoalElevated,
    onSurfaceVariant = SandMist,
    outline = AmberOutline,
    outlineVariant = Color(0x14FFFFFF),
    error = StatusDanger,
    onError = Color.White
)

private val PartyColorScheme = lightColorScheme(
    primary = PartyGold,
    onPrimary = Color.White,
    primaryContainer = PartyGoldSoft,
    onPrimaryContainer = BrandOrangeDark,
    secondary = PartyWine,
    onSecondary = Color.White,
    secondaryContainer = BrandEmeraldSoft,
    onSecondaryContainer = BrandEmerald,
    tertiary = BrandEmeraldLight,
    onTertiary = Color.White,
    background = BurgundyInk,
    onBackground = PartyCream,
    surface = BurgundySurface,
    onSurface = PartyCream,
    surfaceVariant = BurgundyElevated,
    onSurfaceVariant = PartyMist,
    outline = PartyOutline,
    outlineVariant = Color(0xFFFFEDD5),
    error = StatusDanger,
    onError = Color.White
)

val DreamCityShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun DreamCityTheme(
    themeMode: ThemeMode = ThemeMode.DAY,
    content: @Composable () -> Unit
) {
    val colorScheme = when (themeMode) {
        ThemeMode.DAY -> DayColorScheme
        ThemeMode.NIGHT -> NightColorScheme
        ThemeMode.PARTY -> PartyColorScheme
    }
    val isLight = themeMode != ThemeMode.NIGHT
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = isLight
                    isAppearanceLightNavigationBars = isLight
                }
            }
        }
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = DreamCityShapes,
            content = content
        )
    }
}
