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
    onPrimary = Color.White,
    primaryContainer = Color(0xFF3B1A0D),
    onPrimaryContainer = WarmGold,
    secondary = BrandEmerald,
    onSecondary = Color(0xFF101A04),
    secondaryContainer = Color(0xFF1F3108),
    onSecondaryContainer = BrandEmeraldLight,
    tertiary = WarmGold,
    onTertiary = Color(0xFF2A0C02),
    background = ObsidianInk,
    onBackground = ChampagneWhite,
    surface = CharcoalSurface,
    onSurface = ChampagneWhite,
    surfaceVariant = CharcoalElevated,
    onSurfaceVariant = SandMist,
    outline = AmberOutline,
    outlineVariant = Color(0x28FFFFFF),
    error = StatusDanger,
    onError = Color.White
)

private val DayColorScheme = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFE5DB),
    onPrimaryContainer = Color(0xFF7D1F00),
    secondary = BurnishedGold,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE9F5D0),
    onSecondaryContainer = Color(0xFF335205),
    tertiary = BrandOrange,
    onTertiary = Color.White,
    background = CreamBackground,
    onBackground = EspressoText,
    surface = CreamSurface,
    onSurface = EspressoText,
    surfaceVariant = CreamElevated,
    onSurfaceVariant = OliveMuted,
    outline = CreamOutline,
    outlineVariant = Color(0x26211812),
    error = StatusDanger,
    onError = Color.White
)

private val PartyColorScheme = darkColorScheme(
    primary = PartyGold,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF471E0F),
    onPrimaryContainer = PartyGoldSoft,
    secondary = PartyWine,
    onSecondary = Color(0xFF111C04),
    secondaryContainer = Color(0xFF233708),
    onSecondaryContainer = Color(0xFFD5F59A),
    tertiary = BrandEmerald,
    onTertiary = Color(0xFF101A04),
    background = BurgundyInk,
    onBackground = PartyCream,
    surface = BurgundySurface,
    onSurface = PartyCream,
    surfaceVariant = BurgundyElevated,
    onSurfaceVariant = PartyMist,
    outline = PartyOutline,
    outlineVariant = Color(0x28FFFFFF),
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
