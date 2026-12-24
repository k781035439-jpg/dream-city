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
    onPrimary = Color(0xFF171104),
    primaryContainer = Color(0xFF2B2214),
    onPrimaryContainer = WarmGold,
    secondary = BrandEmerald,
    onSecondary = Color(0xFF052010),
    secondaryContainer = Color(0xFF12281B),
    onSecondaryContainer = BrandEmeraldLight,
    tertiary = WarmGold,
    onTertiary = Color(0xFF171104),
    background = ObsidianInk,
    onBackground = ChampagneWhite,
    surface = CharcoalSurface,
    onSurface = ChampagneWhite,
    surfaceVariant = CharcoalElevated,
    onSurfaceVariant = SandMist,
    outline = AmberOutline,
    outlineVariant = Color(0x18FFFFFF),
    error = StatusDanger,
    onError = Color.White
)

private val DayColorScheme = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFDF0DF),
    onPrimaryContainer = Color(0xFF6B3A00),
    secondary = BurnishedGold,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFDCFCE7),
    onSecondaryContainer = Color(0xFF14532D),
    tertiary = Color(0xFFD97706),
    onTertiary = Color.White,
    background = CreamBackground,
    onBackground = EspressoText,
    surface = CreamSurface,
    onSurface = EspressoText,
    surfaceVariant = CreamElevated,
    onSurfaceVariant = OliveMuted,
    outline = CreamOutline,
    outlineVariant = Color(0x14111827),
    error = StatusDanger,
    onError = Color.White
)

private val PartyColorScheme = darkColorScheme(
    primary = PartyGold,
    onPrimary = Color(0xFF191304),
    primaryContainer = Color(0xFF2A2418),
    onPrimaryContainer = PartyGoldSoft,
    secondary = PartyWine,
    onSecondary = Color(0xFF04201C),
    secondaryContainer = Color(0xFF102A2B),
    onSecondaryContainer = Color(0xFF99F6E4),
    tertiary = BrandEmerald,
    onTertiary = Color(0xFF052010),
    background = BurgundyInk,
    onBackground = PartyCream,
    surface = BurgundySurface,
    onSurface = PartyCream,
    surfaceVariant = BurgundyElevated,
    onSurfaceVariant = PartyMist,
    outline = PartyOutline,
    outlineVariant = Color(0x1FFFFFFF),
    error = StatusDanger,
    onError = Color.White
)

val DreamCityShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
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
