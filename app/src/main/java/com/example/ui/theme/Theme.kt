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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

enum class AlapThemePalette(
    val id: String,
    val titleBn: String,
    val subtitleBn: String,
    val previewColor: Color,
    val previewAccent: Color,
) {
    SERENE_SAGE(
        id = "sage",
        titleBn = "শান্ত সাগর",
        subtitleBn = "প্রশান্ত সবুজ ও স্নিগ্ধ সাদা",
        previewColor = SagePrimaryLight,
        previewAccent = SagePrimaryContainerLight,
    ),
    WARM_TERRACOTTA(
        id = "clay",
        titleBn = "উষ্ণ মাটি",
        subtitleBn = "আন্তরিক টেরাকোটা ও ক্রিম",
        previewColor = ClayPrimaryLight,
        previewAccent = ClayPrimaryContainerLight,
    ),
    MIDNIGHT_INK(
        id = "ink",
        titleBn = "নিশীথ নীল",
        subtitleBn = "সুরম্য সাগর নীল ও স্লেট",
        previewColor = InkPrimaryLight,
        previewAccent = InkPrimaryContainerLight,
    ),
    SOFT_IRIS(
        id = "iris",
        titleBn = "ল্যাভেন্ডার সকাল",
        subtitleBn = "কোমল বেগুনি ও নির্মল ছায়া",
        previewColor = IrisPrimaryLight,
        previewAccent = IrisPrimaryContainerLight,
    );

    companion object {
        fun fromId(id: String): AlapThemePalette = entries.find { it.id == id } ?: SERENE_SAGE
    }
}

enum class ThemeMode(val id: String, val labelBn: String) {
    SYSTEM("system", "সিস্টেম"),
    LIGHT("light", "আলো"),
    DARK("dark", "অন্ধকার");

    companion object {
        fun fromId(id: String): ThemeMode = entries.find { it.id == id } ?: SYSTEM
    }
}

private fun colorSchemeFor(palette: AlapThemePalette, darkTheme: Boolean): ColorScheme =
    when (palette) {
        AlapThemePalette.SERENE_SAGE -> if (darkTheme) {
            darkColorScheme(
                primary = SagePrimaryDark,
                onPrimary = SageOnPrimaryDark,
                primaryContainer = SagePrimaryContainerDark,
                onPrimaryContainer = SageOnPrimaryContainerDark,
                secondary = SageSecondaryDark,
                secondaryContainer = SageSecondaryContainerDark,
                tertiary = SageTertiaryDark,
                tertiaryContainer = SageTertiaryContainerDark,
                background = SageBgDark,
                surface = SageSurfaceDark,
                surfaceContainerLowest = SageSurfaceContainerLowestDark,
                surfaceContainerLow = SageSurfaceContainerLowDark,
                surfaceContainer = SageSurfaceContainerDark,
                surfaceContainerHigh = SageSurfaceContainerHighDark,
                onSurface = SageOnSurfaceDark,
                onSurfaceVariant = SageOnSurfaceVariantDark,
                outline = SageOutlineDark,
                outlineVariant = SageOutlineVariantDark,
            )
        } else {
            lightColorScheme(
                primary = SagePrimaryLight,
                onPrimary = SageOnPrimaryLight,
                primaryContainer = SagePrimaryContainerLight,
                onPrimaryContainer = SageOnPrimaryContainerLight,
                secondary = SageSecondaryLight,
                secondaryContainer = SageSecondaryContainerLight,
                tertiary = SageTertiaryLight,
                onTertiary = SageOnTertiaryLight,
                tertiaryContainer = SageTertiaryContainerLight,
                background = SageBgLight,
                surface = SageSurfaceLight,
                surfaceContainerLowest = SageSurfaceContainerLowestLight,
                surfaceContainerLow = SageSurfaceContainerLowLight,
                surfaceContainer = SageSurfaceContainerLight,
                surfaceContainerHigh = SageSurfaceContainerHighLight,
                onSurface = SageOnSurfaceLight,
                onSurfaceVariant = SageOnSurfaceVariantLight,
                outline = SageOutlineLight,
                outlineVariant = SageOutlineVariantLight,
            )
        }

        AlapThemePalette.WARM_TERRACOTTA -> if (darkTheme) {
            darkColorScheme(
                primary = ClayPrimaryDark,
                onPrimary = ClayOnPrimaryDark,
                primaryContainer = ClayPrimaryContainerDark,
                onPrimaryContainer = ClayPrimaryContainerLight,
                secondary = Color(0xFFD6C2B7),
                secondaryContainer = Color(0xFF3E2F28),
                tertiary = Color(0xFF83C9BC),
                background = ClayBgDark,
                surface = ClayBgDark,
                surfaceContainerLowest = Color(0xFF100C0A),
                surfaceContainerLow = ClaySurfaceContainerLowDark,
                surfaceContainer = ClaySurfaceContainerDark,
                surfaceContainerHigh = ClaySurfaceContainerHighDark,
                onSurface = ClayOnSurfaceDark,
                onSurfaceVariant = ClayOnSurfaceVariantDark,
                outlineVariant = Color(0xFF332823),
            )
        } else {
            lightColorScheme(
                primary = ClayPrimaryLight,
                onPrimary = Color.White,
                primaryContainer = ClayPrimaryContainerLight,
                onPrimaryContainer = ClayOnPrimaryContainerLight,
                secondary = ClaySecondaryLight,
                secondaryContainer = ClaySecondaryContainerLight,
                tertiary = ClayTertiaryLight,
                onTertiary = Color.White,
                background = ClayBgLight,
                surface = ClayBgLight,
                surfaceContainerLowest = Color.White,
                surfaceContainerLow = ClaySurfaceContainerLowLight,
                surfaceContainer = ClaySurfaceContainerLight,
                surfaceContainerHigh = ClaySurfaceContainerHighLight,
                onSurface = ClayOnSurfaceLight,
                onSurfaceVariant = ClayOnSurfaceVariantLight,
                outlineVariant = ClayOutlineVariantLight,
            )
        }

        AlapThemePalette.MIDNIGHT_INK -> if (darkTheme) {
            darkColorScheme(
                primary = InkPrimaryDark,
                onPrimary = InkOnPrimaryDark,
                primaryContainer = InkPrimaryContainerDark,
                onPrimaryContainer = InkPrimaryContainerLight,
                secondary = Color(0xFFB1C7D8),
                secondaryContainer = Color(0xFF20303E),
                tertiary = Color(0xFF7AD2BC),
                background = InkBgDark,
                surface = InkBgDark,
                surfaceContainerLowest = Color(0xFF070A0E),
                surfaceContainerLow = InkSurfaceContainerLowDark,
                surfaceContainer = InkSurfaceContainerDark,
                surfaceContainerHigh = InkSurfaceContainerHighDark,
                onSurface = InkOnSurfaceDark,
                onSurfaceVariant = InkOnSurfaceVariantDark,
                outlineVariant = Color(0xFF24313E),
            )
        } else {
            lightColorScheme(
                primary = InkPrimaryLight,
                onPrimary = Color.White,
                primaryContainer = InkPrimaryContainerLight,
                onPrimaryContainer = InkOnPrimaryContainerLight,
                secondary = InkSecondaryLight,
                secondaryContainer = InkSecondaryContainerLight,
                tertiary = InkTertiaryLight,
                onTertiary = Color.White,
                background = InkBgLight,
                surface = InkBgLight,
                surfaceContainerLowest = Color.White,
                surfaceContainerLow = InkSurfaceContainerLowLight,
                surfaceContainer = InkSurfaceContainerLight,
                surfaceContainerHigh = InkSurfaceContainerHighLight,
                onSurface = InkOnSurfaceLight,
                onSurfaceVariant = InkOnSurfaceVariantLight,
                outlineVariant = InkOutlineVariantLight,
            )
        }

        AlapThemePalette.SOFT_IRIS -> if (darkTheme) {
            darkColorScheme(
                primary = IrisPrimaryDark,
                onPrimary = IrisOnPrimaryDark,
                primaryContainer = IrisPrimaryContainerDark,
                onPrimaryContainer = IrisPrimaryContainerLight,
                secondary = Color(0xFFC7C2DC),
                secondaryContainer = Color(0xFF2C2741),
                tertiary = Color(0xFF83CBBF),
                background = IrisBgDark,
                surface = IrisBgDark,
                surfaceContainerLowest = Color(0xFF0C0B12),
                surfaceContainerLow = IrisSurfaceContainerLowDark,
                surfaceContainer = IrisSurfaceContainerDark,
                surfaceContainerHigh = IrisSurfaceContainerHighDark,
                onSurface = IrisOnSurfaceDark,
                onSurfaceVariant = IrisOnSurfaceVariantDark,
                outlineVariant = Color(0xFF2D2940),
            )
        } else {
            lightColorScheme(
                primary = IrisPrimaryLight,
                onPrimary = Color.White,
                primaryContainer = IrisPrimaryContainerLight,
                onPrimaryContainer = IrisOnPrimaryContainerLight,
                secondary = IrisSecondaryLight,
                secondaryContainer = IrisSecondaryContainerLight,
                tertiary = IrisTertiaryLight,
                onTertiary = Color.White,
                background = IrisBgLight,
                surface = IrisBgLight,
                surfaceContainerLowest = Color.White,
                surfaceContainerLow = IrisSurfaceContainerLowLight,
                surfaceContainer = IrisSurfaceContainerLight,
                surfaceContainerHigh = IrisSurfaceContainerHighLight,
                onSurface = IrisOnSurfaceLight,
                onSurfaceVariant = IrisOnSurfaceVariantLight,
                outlineVariant = IrisOutlineVariantLight,
            )
        }
    }

val AlapShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun AlapTheme(
    palette: AlapThemePalette = AlapThemePalette.SERENE_SAGE,
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit,
) {
    val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val colorScheme = colorSchemeFor(palette, isDark)
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !isDark
                    isAppearanceLightNavigationBars = !isDark
                }
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AlapTypography,
        shapes = AlapShapes,
        content = content,
    )
}
