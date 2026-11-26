package com.ashenmajo.simplereader.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

private val LightColorScheme = lightColorScheme(
    primary = IndigoPrimary,
    onPrimary = IndigoOnPrimary,
    primaryContainer = IndigoPrimaryContainer,
    onPrimaryContainer = IndigoOnPrimaryContainer,
    inversePrimary = IndigoInversePrimary,

    secondary = IndigoSecondary,
    onSecondary = IndigoOnSecondary,
    secondaryContainer = IndigoSecondaryContainer,
    onSecondaryContainer = IndigoOnSecondaryContainer,

    tertiary = IndigoTertiary,
    onTertiary = IndigoOnTertiary,
    tertiaryContainer = IndigoTertiaryContainer,
    onTertiaryContainer = IndigoOnTertiaryContainer,

    error = IndigoError,
    onError = IndigoOnError,
    errorContainer = IndigoErrorContainer,
    onErrorContainer = IndigoOnErrorContainer,

    background = IndigoBackground,
    onBackground = IndigoOnBackground,
    surface = IndigoSurface,
    onSurface = IndigoOnSurface,
    surfaceVariant = IndigoSurfaceVariant,
    onSurfaceVariant = IndigoOnSurfaceVariant,
    outline = IndigoOutline,
    outlineVariant = IndigoOutlineVariant,
    scrim = IndigoScrim,
    inverseSurface = IndigoInverseSurface,
    inverseOnSurface = IndigoInverseOnSurface,

    surfaceDim = IndigoSurfaceDim,
    surfaceBright = IndigoSurfaceBright,
    surfaceContainerLowest = IndigoSurfaceContainerLowest,
    surfaceContainerLow = IndigoSurfaceContainerLow,
    surfaceContainer = IndigoSurfaceContainer,
    surfaceContainerHigh = IndigoSurfaceContainerHigh,
    surfaceContainerHighest = IndigoSurfaceContainerHighest,
)

private val DarkColorScheme = darkColorScheme(
    primary = IndigoPrimaryDark,
    onPrimary = IndigoOnPrimaryDark,
    primaryContainer = IndigoPrimaryContainerDark,
    onPrimaryContainer = IndigoOnPrimaryContainerDark,
    inversePrimary = IndigoInversePrimaryDark,

    secondary = IndigoSecondaryDark,
    onSecondary = IndigoOnSecondaryDark,
    secondaryContainer = IndigoSecondaryContainerDark,
    onSecondaryContainer = IndigoOnSecondaryContainerDark,

    tertiary = IndigoTertiaryDark,
    onTertiary = IndigoOnTertiaryDark,
    tertiaryContainer = IndigoTertiaryContainerDark,
    onTertiaryContainer = IndigoOnTertiaryContainerDark,

    error = IndigoErrorDark,
    onError = IndigoOnErrorDark,
    errorContainer = IndigoErrorContainerDark,
    onErrorContainer = IndigoOnErrorContainerDark,

    background = IndigoBackgroundDark,
    onBackground = IndigoOnBackgroundDark,
    surface = IndigoSurfaceDark,
    onSurface = IndigoOnSurfaceDark,
    surfaceVariant = IndigoSurfaceVariantDark,
    onSurfaceVariant = IndigoOnSurfaceVariantDark,
    outline = IndigoOutlineDark,
    outlineVariant = IndigoOutlineVariantDark,
    scrim = IndigoScrimDark,
    inverseSurface = IndigoInverseSurfaceDark,
    inverseOnSurface = IndigoInverseOnSurfaceDark,

    surfaceDim = IndigoSurfaceDimDark,
    surfaceBright = IndigoSurfaceBrightDark,
    surfaceContainerLowest = IndigoSurfaceContainerLowestDark,
    surfaceContainerLow = IndigoSurfaceContainerLowDark,
    surfaceContainer = IndigoSurfaceContainerDark,
    surfaceContainerHigh = IndigoSurfaceContainerHighDark,
    surfaceContainerHighest = IndigoSurfaceContainerHighestDark,
)

@Composable
fun 简阅Theme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    // 动态取色：Android 12+ 会跟随壁纸，想要固定靛蓝主题就保持 false
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }

        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
