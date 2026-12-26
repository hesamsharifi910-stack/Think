package com.hesamsharifi.think.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.hesamsharifi.think.domain.model.GameCategory
import com.hesamsharifi.think.domain.model.ThemeMode

private val ThinkLightColorScheme = lightColorScheme(
    primary = LightPrimary,
    onPrimary = LightOnPrimary,
    primaryContainer = LightPrimaryContainer,
    onPrimaryContainer = LightOnPrimaryContainer,
    secondary = CategoryFocusLight,
    onSecondary = Color.White,
    secondaryContainer = CategoryFocusBgLight,
    onSecondaryContainer = Color(0xFF063D37),
    tertiary = CategoryLogicLight,
    onTertiary = Color.White,
    tertiaryContainer = CategoryLogicBgLight,
    onTertiaryContainer = Color(0xFF2D194C),
    background = LightBackground,
    onBackground = LightText,
    surface = LightSurface,
    onSurface = LightText,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightTextSecondary,
    outline = LightOutline,
    outlineVariant = LightOutlineVariant,
    error = ErrorRedLight,
    onError = Color.White,
    errorContainer = ErrorContainerLight,
    onErrorContainer = Color(0xFF410002)
)

private val ThinkDarkColorScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = DarkOnPrimaryContainer,
    secondary = CategoryFocusDark,
    onSecondary = Color(0xFF003731),
    secondaryContainer = CategoryFocusBgDark,
    onSecondaryContainer = Color(0xFFA2F2E8),
    tertiary = CategoryLogicDark,
    onTertiary = Color(0xFF2E1257),
    tertiaryContainer = CategoryLogicBgDark,
    onTertiaryContainer = Color(0xFFE7D7FF),
    background = DarkBackground,
    onBackground = DarkText,
    surface = DarkSurface,
    onSurface = DarkText,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkTextSecondary,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,
    error = ErrorRedDark,
    onError = Color(0xFF410002),
    errorContainer = ErrorContainerDark,
    onErrorContainer = Color(0xFFFFDAD6)
)

val ThinkShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Immutable
data class CategoryAccent(
    val content: Color,
    val container: Color
)

@Immutable
data class ThinkExtendedColors(
    val isDark: Boolean,
    val success: Color,
    val successContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val memory: CategoryAccent,
    val focus: CategoryAccent,
    val speed: CategoryAccent,
    val logic: CategoryAccent
) {
    fun accentFor(category: GameCategory): CategoryAccent = when (category) {
        GameCategory.MEMORY -> memory
        GameCategory.FOCUS -> focus
        GameCategory.SPEED -> speed
        GameCategory.LOGIC_AND_WORDS -> logic
    }
}

private val LightExtendedColors = ThinkExtendedColors(
    isDark = false,
    success = SuccessGreenLight,
    successContainer = SuccessContainerLight,
    warning = WarningAmberLight,
    warningContainer = WarningContainerLight,
    memory = CategoryAccent(CategoryMemoryLight, CategoryMemoryBgLight),
    focus = CategoryAccent(CategoryFocusLight, CategoryFocusBgLight),
    speed = CategoryAccent(CategorySpeedLight, CategorySpeedBgLight),
    logic = CategoryAccent(CategoryLogicLight, CategoryLogicBgLight)
)

private val DarkExtendedColors = ThinkExtendedColors(
    isDark = true,
    success = SuccessGreenDark,
    successContainer = SuccessContainerDark,
    warning = WarningAmberDark,
    warningContainer = WarningContainerDark,
    memory = CategoryAccent(CategoryMemoryDark, CategoryMemoryBgDark),
    focus = CategoryAccent(CategoryFocusDark, CategoryFocusBgDark),
    speed = CategoryAccent(CategorySpeedDark, CategorySpeedBgDark),
    logic = CategoryAccent(CategoryLogicDark, CategoryLogicBgDark)
)

val LocalThinkColors = staticCompositionLocalOf { LightExtendedColors }

object ThinkThemeExtras {
    val colors: ThinkExtendedColors
        @Composable get() = LocalThinkColors.current
}

@Composable
fun ThinkTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val colorScheme = if (isDark) ThinkDarkColorScheme else ThinkLightColorScheme
    val extendedColors = if (isDark) DarkExtendedColors else LightExtendedColors

    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl,
        LocalThinkColors provides extendedColors
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = ThinkTypography,
            shapes = ThinkShapes,
            content = content
        )
    }
}
