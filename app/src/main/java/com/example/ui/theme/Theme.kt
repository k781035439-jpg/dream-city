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

private val NightColorScheme = darkColorScheme(
    primary = RoyalAmber,
    onPrimary = Color(0xFF141008),
    primaryContainer = Color(0xFF2A2214),
    onPrimaryContainer = WarmGold,
    secondary = BrandEmerald,
    onSecondary = Color(0xFF042111),
    secondaryContainer = Color(0xFF11291B),
    onSecondaryContainer = BrandEmeraldLight,
    tertiary = WarmGold,
    onTertiary = Color(0xFF141008),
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

private val DayColorScheme = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFF6ECD8),
    onPrimaryContainer = Color(0xFF5A3B08),
    secondary = BurnishedGold,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFDCFCE7),
    onSecondaryContainer = Color(0xFF14532D),
    tertiary = Color(0xFFC9912E),
    onTertiary = Color.White,
    background = CreamBackground,
    onBackground = EspressoText,
    surface = CreamSurface,
    onSurface = EspressoText,
    surfaceVariant = CreamElevated,
    onSurfaceVariant = OliveMuted,
    outline = CreamOutline,
    outlineVariant = Color(0x0F000000),
    error = StatusDanger,
    onError = Color.White
)

private val PartyColorScheme = darkColorScheme(
    primary = PartyGold,
    onPrimary = Color(0xFF1A1406),
    primaryContainer = Color(0xFF2E2418),
    onPrimaryContainer = PartyGoldSoft,
    secondary = PartyWine,
    onSecondary = Color(0xFF04201C),
    secondaryContainer = Color(0xFF112A2A),
    onSecondaryContainer = Color(0xFF99F6E4),
    tertiary = BrandEmerald,
    onTertiary = Color(0xFF042111),
    background = BurgundyInk,
    onBackground = PartyCream,
    surface = BurgundySurface,
    onSurface = PartyCream,
    surfaceVariant = BurgundyElevated,
    onSurfaceVariant = PartyMist,
    outline = PartyOutline,
    outlineVariant = Color(0x14F5E6C8),
    error = StatusDanger,
    onError = Color.White
)

val DreamCityShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(26.dp)
)

@Composable
fun DreamCityTheme(
    themeMode: ThemeMode = ThemeMode.NIGHT,
    content: @Composable () -> Unit
) {
    val colorScheme = when (themeMode) {
        ThemeMode.NIGHT -> NightColorScheme
        ThemeMode.DAY -> DayColorScheme
        ThemeMode.PARTY -> PartyColorScheme
    }
    val isLight = themeMode == ThemeMode.DAY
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
