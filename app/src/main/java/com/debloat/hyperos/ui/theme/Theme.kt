package com.debloat.hyperos.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

@Immutable
data class DebloatColors(
    val background: Color,
    val surfaceContainerLow: Color,
    val surfaceContainer: Color,
    val surfaceContainerHigh: Color,
    val surfaceChipMuted: Color,
    val outlineSubtle: Color,
    val dividerSubtle: Color,
    val primaryAccent: Color,
    val primaryAccentContainer: Color,
    val primaryAccentText: Color,
    val onPrimaryAccent: Color,
    val onSurfacePrimary: Color,
    val onSurfaceSecondary: Color,
    val filterChipUnselectedText: Color,
    val checkboxUnchecked: Color,
    val selectAllText: Color,
    val selectedCountText: Color,
    val safeContainer: Color,
    val safeContent: Color,
    val cautionContainer: Color,
    val cautionContent: Color,
    val expertContainer: Color,
    val expertContent: Color,
    val unsafeContainer: Color,
    val unsafeContent: Color,
    val neutralBadgeContainer: Color,
    val neutralBadgeContent: Color
)

private val AmoledDebloatColors = DebloatColors(
    background = AmoledBackground,
    surfaceContainerLow = SurfaceContainerLowDark,
    surfaceContainer = SurfaceContainerDark,
    surfaceContainerHigh = SurfaceContainerHighDark,
    surfaceChipMuted = SurfaceChipMutedDark,
    outlineSubtle = OutlineSubtleDark,
    dividerSubtle = DividerSubtleDark,
    primaryAccent = PrimaryAccent,
    primaryAccentContainer = PrimaryAccentContainer,
    primaryAccentText = PrimaryAccentText,
    onPrimaryAccent = OnPrimaryAccent,
    onSurfacePrimary = OnSurfacePrimaryDark,
    onSurfaceSecondary = OnSurfaceSecondaryDark,
    filterChipUnselectedText = FilterChipUnselectedTextDark,
    checkboxUnchecked = CheckboxUncheckedDark,
    selectAllText = SelectAllTextDark,
    selectedCountText = SelectedCountTextDark,
    safeContainer = SafeBadgeContainerDark,
    safeContent = SafeBadgeContentDark,
    cautionContainer = CautionBadgeContainerDark,
    cautionContent = CautionBadgeContentDark,
    expertContainer = ExpertBadgeContainerDark,
    expertContent = ExpertBadgeContentDark,
    unsafeContainer = UnsafeBadgeContainerDark,
    unsafeContent = UnsafeBadgeContentDark,
    neutralBadgeContainer = NeutralBadgeContainerDark,
    neutralBadgeContent = NeutralBadgeContentDark
)

private val DarkDebloatColors = AmoledDebloatColors.copy(
    background = StandardDarkBackground
)

private val LightDebloatColors = DebloatColors(
    background = LightBackground,
    surfaceContainerLow = SurfaceContainerLowLight,
    surfaceContainer = SurfaceContainerLight,
    surfaceContainerHigh = SurfaceContainerHighLight,
    surfaceChipMuted = SurfaceChipMutedLight,
    outlineSubtle = OutlineSubtleLight,
    dividerSubtle = DividerSubtleLight,
    primaryAccent = PrimaryAccent,
    primaryAccentContainer = Color(0x1FFF6A1A),
    primaryAccentText = Color(0xFFD94E04),
    onPrimaryAccent = Color.White,
    onSurfacePrimary = OnSurfacePrimaryLight,
    onSurfaceSecondary = OnSurfaceSecondaryLight,
    filterChipUnselectedText = FilterChipUnselectedTextLight,
    checkboxUnchecked = CheckboxUncheckedLight,
    selectAllText = SelectAllTextLight,
    selectedCountText = SelectedCountTextLight,
    safeContainer = SafeBadgeContainerLight,
    safeContent = SafeBadgeContentLight,
    cautionContainer = CautionBadgeContainerLight,
    cautionContent = CautionBadgeContentLight,
    expertContainer = ExpertBadgeContainerLight,
    expertContent = ExpertBadgeContentLight,
    unsafeContainer = UnsafeBadgeContainerLight,
    unsafeContent = UnsafeBadgeContentLight,
    neutralBadgeContainer = NeutralBadgeContainerLight,
    neutralBadgeContent = NeutralBadgeContentLight
)

val LocalDebloatColors = staticCompositionLocalOf { AmoledDebloatColors }

private val AmoledColorScheme = darkColorScheme(
    primary = PrimaryAccent,
    onPrimary = OnPrimaryAccent,
    primaryContainer = PrimaryAccentContainer,
    onPrimaryContainer = PrimaryAccentText,
    secondary = PrimaryAccentText,
    background = AmoledBackground,
    onBackground = OnSurfacePrimaryDark,
    surface = SurfaceContainerLowDark,
    onSurface = OnSurfacePrimaryDark,
    surfaceVariant = SurfaceContainerHighDark,
    onSurfaceVariant = OnSurfaceSecondaryDark,
    surfaceContainerLow = SurfaceContainerLowDark,
    surfaceContainer = SurfaceContainerDark,
    surfaceContainerHigh = SurfaceContainerHighDark,
    error = UnsafeBadgeContentDark,
    onError = OnPrimaryAccent,
    outline = OutlineSubtleDark
)

private val DarkColorScheme = AmoledColorScheme.copy(
    background = StandardDarkBackground
)

private val LightColorScheme = lightColorScheme(
    primary = PrimaryAccent,
    onPrimary = Color.White,
    primaryContainer = Color(0x1FFF6A1A),
    onPrimaryContainer = Color(0xFFD94E04),
    secondary = PrimaryAccentText,
    background = LightBackground,
    onBackground = OnSurfacePrimaryLight,
    surface = SurfaceContainerLowLight,
    onSurface = OnSurfacePrimaryLight,
    surfaceVariant = SurfaceContainerHighLight,
    onSurfaceVariant = OnSurfaceSecondaryLight,
    surfaceContainerLow = SurfaceContainerLowLight,
    surfaceContainer = SurfaceContainerLight,
    surfaceContainerHigh = SurfaceContainerHighLight,
    error = UnsafeBadgeContentLight,
    onError = Color.White,
    outline = OutlineSubtleLight
)

enum class ThemeOption {
    AMOLED, DARK, LIGHT, SYSTEM
}

object DebloatTheme {
    val colors: DebloatColors
        @Composable
        get() = LocalDebloatColors.current
}

@Composable
fun DebloatHyperOSTheme(
    themeOption: ThemeOption = ThemeOption.AMOLED,
    content: @Composable () -> Unit
) {
    val isSystemDark = isSystemInDarkTheme()
    val isDark = when (themeOption) {
        ThemeOption.SYSTEM -> isSystemDark
        ThemeOption.LIGHT -> false
        ThemeOption.DARK, ThemeOption.AMOLED -> true
    }

    val colorScheme = when (themeOption) {
        ThemeOption.AMOLED -> AmoledColorScheme
        ThemeOption.DARK -> DarkColorScheme
        ThemeOption.LIGHT -> LightColorScheme
        ThemeOption.SYSTEM -> if (isSystemDark) AmoledColorScheme else LightColorScheme
    }

    val debloatColors = when (themeOption) {
        ThemeOption.AMOLED -> AmoledDebloatColors
        ThemeOption.DARK -> DarkDebloatColors
        ThemeOption.LIGHT -> LightDebloatColors
        ThemeOption.SYSTEM -> if (isSystemDark) AmoledDebloatColors else LightDebloatColors
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = !isDark
            insetsController.isAppearanceLightNavigationBars = !isDark
        }
    }

    CompositionLocalProvider(LocalDebloatColors provides debloatColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = DebloatTypography,
            content = content
        )
    }
}
