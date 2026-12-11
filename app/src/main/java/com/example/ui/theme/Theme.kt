package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val BalticNightColorScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = DarkOnPrimaryContainer,
    secondary = DarkSecondary,
    onSecondary = DarkOnSecondary,
    secondaryContainer = DarkSecondaryContainer,
    onSecondaryContainer = DarkOnSecondaryContainer,
    tertiary = DarkTertiary,
    background = DarkBackground,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkTextSecondary,
    outline = DarkOutline,
    error = DarkError,
    errorContainer = DarkErrorContainer,
    onErrorContainer = DarkOnErrorContainer
)

private val ConstitutionIvoryColorScheme = lightColorScheme(
    primary = LightPrimary,
    onPrimary = LightOnPrimary,
    primaryContainer = LightPrimaryContainer,
    onPrimaryContainer = LightOnPrimaryContainer,
    secondary = LightSecondary,
    onSecondary = LightOnSecondary,
    secondaryContainer = LightSecondaryContainer,
    onSecondaryContainer = LightOnSecondaryContainer,
    tertiary = LightTertiary,
    background = LightBackground,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightTextSecondary,
    outline = LightOutline,
    error = LightError,
    errorContainer = LightErrorContainer,
    onErrorContainer = LightOnErrorContainer
)

private val AmberCoastColorScheme = darkColorScheme(
    primary = AmberCoastPrimary,
    onPrimary = AmberCoastOnPrimary,
    primaryContainer = AmberCoastPrimaryContainer,
    onPrimaryContainer = AmberCoastOnPrimaryContainer,
    secondary = AmberCoastSecondary,
    onSecondary = AmberCoastOnSecondary,
    secondaryContainer = AmberCoastSecondaryContainer,
    onSecondaryContainer = AmberCoastOnSecondaryContainer,
    tertiary = AmberCoastTertiary,
    background = AmberCoastBackground,
    onBackground = AmberCoastTextPrimary,
    surface = AmberCoastSurface,
    onSurface = AmberCoastTextPrimary,
    surfaceVariant = AmberCoastSurfaceVariant,
    onSurfaceVariant = AmberCoastTextSecondary,
    outline = AmberCoastOutline,
    error = DarkError,
    errorContainer = DarkErrorContainer,
    onErrorContainer = DarkOnErrorContainer
)

private val VilniusTerracottaColorScheme = lightColorScheme(
    primary = VilniusPrimary,
    onPrimary = VilniusOnPrimary,
    primaryContainer = VilniusPrimaryContainer,
    onPrimaryContainer = VilniusOnPrimaryContainer,
    secondary = VilniusSecondary,
    onSecondary = VilniusOnSecondary,
    secondaryContainer = VilniusSecondaryContainer,
    onSecondaryContainer = VilniusOnSecondaryContainer,
    tertiary = VilniusTertiary,
    background = VilniusBackground,
    onBackground = VilniusTextPrimary,
    surface = VilniusSurface,
    onSurface = VilniusTextPrimary,
    surfaceVariant = VilniusSurfaceVariant,
    onSurfaceVariant = VilniusTextSecondary,
    outline = VilniusOutline,
    error = LightError,
    errorContainer = LightErrorContainer,
    onErrorContainer = LightOnErrorContainer
)

private val NemunasPineColorScheme = darkColorScheme(
    primary = PinePrimary,
    onPrimary = PineOnPrimary,
    primaryContainer = PinePrimaryContainer,
    onPrimaryContainer = PineOnPrimaryContainer,
    secondary = PineSecondary,
    onSecondary = PineOnSecondary,
    secondaryContainer = PineSecondaryContainer,
    onSecondaryContainer = PineOnSecondaryContainer,
    tertiary = PineTertiary,
    background = PineBackground,
    onBackground = PineTextPrimary,
    surface = PineSurface,
    onSurface = PineTextPrimary,
    surfaceVariant = PineSurfaceVariant,
    onSurfaceVariant = PineTextSecondary,
    outline = PineOutline,
    error = DarkError,
    errorContainer = DarkErrorContainer,
    onErrorContainer = DarkOnErrorContainer
)

private val NordicSlateColorScheme = lightColorScheme(
    primary = NordicPrimary,
    onPrimary = NordicOnPrimary,
    primaryContainer = NordicPrimaryContainer,
    onPrimaryContainer = NordicOnPrimaryContainer,
    secondary = NordicSecondary,
    onSecondary = NordicOnSecondary,
    secondaryContainer = NordicSecondaryContainer,
    onSecondaryContainer = NordicOnSecondaryContainer,
    tertiary = NordicTertiary,
    background = NordicBackground,
    onBackground = NordicTextPrimary,
    surface = NordicSurface,
    onSurface = NordicTextPrimary,
    surfaceVariant = NordicSurfaceVariant,
    onSurfaceVariant = NordicTextSecondary,
    outline = NordicOutline,
    error = LightError,
    errorContainer = LightErrorContainer,
    onErrorContainer = LightOnErrorContainer
)

private val RoyalAmethystColorScheme = darkColorScheme(
    primary = AmethystPrimary,
    onPrimary = AmethystOnPrimary,
    primaryContainer = AmethystPrimaryContainer,
    onPrimaryContainer = AmethystOnPrimaryContainer,
    secondary = AmethystSecondary,
    onSecondary = AmethystOnSecondary,
    secondaryContainer = AmethystSecondaryContainer,
    onSecondaryContainer = AmethystOnSecondaryContainer,
    tertiary = AmethystTertiary,
    background = AmethystBackground,
    onBackground = AmethystTextPrimary,
    surface = AmethystSurface,
    onSurface = AmethystTextPrimary,
    surfaceVariant = AmethystSurfaceVariant,
    onSurfaceVariant = AmethystTextSecondary,
    outline = AmethystOutline,
    error = DarkError,
    errorContainer = DarkErrorContainer,
    onErrorContainer = DarkOnErrorContainer
)

enum class AppColorTheme(
    val id: String,
    val titleRu: String,
    val subtitleRu: String,
    val isDark: Boolean,
    val colorScheme: ColorScheme
) {
    BALTIC_NIGHT(
        id = "baltic_night",
        titleRu = "Балтийская ночь",
        subtitleRu = "Тёмный графит и янтарь",
        isDark = true,
        colorScheme = BalticNightColorScheme
    ),
    CONSTITUTION_IVORY(
        id = "constitution_ivory",
        titleRu = "Пергамент",
        subtitleRu = "Светлая бумага и индиго",
        isDark = false,
        colorScheme = ConstitutionIvoryColorScheme
    ),
    AMBER_COAST(
        id = "amber_coast",
        titleRu = "Янтарный берег",
        subtitleRu = "Тёплый антрацит и охра",
        isDark = true,
        colorScheme = AmberCoastColorScheme
    ),
    VILNIUS_TERRACOTTA(
        id = "vilnius_terracotta",
        titleRu = "Вильнюсский кирпич",
        subtitleRu = "Кремовый фон и терракота",
        isDark = false,
        colorScheme = VilniusTerracottaColorScheme
    ),
    NEMUNAS_PINE(
        id = "nemunas_pine",
        titleRu = "Хвойный Неман",
        subtitleRu = "Глубокий лес и изумруд",
        isDark = true,
        colorScheme = NemunasPineColorScheme
    ),
    NORDIC_SLATE(
        id = "nordic_slate",
        titleRu = "Северный сланец",
        subtitleRu = "Светлый лёд и кобальт",
        isDark = false,
        colorScheme = NordicSlateColorScheme
    ),
    ROYAL_AMETHYST(
        id = "royal_amethyst",
        titleRu = "Академическая",
        subtitleRu = "Вечерний аметист и золото",
        isDark = true,
        colorScheme = RoyalAmethystColorScheme
    );

    companion object {
        fun fromIdOrNull(id: String?): AppColorTheme? =
            entries.firstOrNull { it.id == id }

        fun resolve(id: String?, systemDark: Boolean): AppColorTheme =
            fromIdOrNull(id) ?: if (systemDark) BALTIC_NIGHT else CONSTITUTION_IVORY
    }
}

private val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun KonstitucijaTheme(
    colorThemeId: String? = null,
    fontFamilyId: String? = null,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val activeTheme = AppColorTheme.resolve(colorThemeId, systemDark)
    val activeFont = AppFontFamily.resolve(fontFamilyId)
    val view = LocalView.current

    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = !activeTheme.isDark
            insetsController.isAppearanceLightNavigationBars = !activeTheme.isDark
        }
    }

    MaterialTheme(
        colorScheme = activeTheme.colorScheme,
        typography = typographyFor(activeFont),
        shapes = AppShapes,
        content = content
    )
}
