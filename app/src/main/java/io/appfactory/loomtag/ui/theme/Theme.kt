package io.appfactory.loomtag.ui.theme

import android.os.Build
import androidx.annotation.StringRes
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import io.appfactory.loomtag.R

enum class ThemePreference(val label: String, @StringRes val labelRes: Int) {
    SYSTEM("Follow System", R.string.theme_system),
    LIGHT("Unbleached Linen", R.string.theme_light),
    DARK("Indigo Denim", R.string.theme_dark),
}

@Immutable
data class LoomSemanticColors(
    val stitchThread: Color,
    val safeMint: Color,
    val safeMintContainer: Color,
    val onSafeMintContainer: Color,
    val cobalt: Color,
    val cobaltContainer: Color,
    val onCobaltContainer: Color,
    val ironRed: Color,
    val ironRedContainer: Color,
    val onIronRedContainer: Color,
)

private val LightSemanticColors =
    LoomSemanticColors(
        stitchThread = LinenStitchOutline,
        safeMint = MintSecondaryLight,
        safeMintContainer = MintContainerLight,
        onSafeMintContainer = MintOnContainerLight,
        cobalt = CobaltPrimaryLight,
        cobaltContainer = CobaltContainerLight,
        onCobaltContainer = CobaltOnContainerLight,
        ironRed = IronRedErrorLight,
        ironRedContainer = IronRedContainerLight,
        onIronRedContainer = IronRedOnContainerLight,
    )

private val DarkSemanticColors =
    LoomSemanticColors(
        stitchThread = DenimStitchOutline,
        safeMint = MintSecondaryDark,
        safeMintContainer = MintContainerDark,
        onSafeMintContainer = MintOnContainerDark,
        cobalt = CobaltPrimaryDark,
        cobaltContainer = CobaltContainerDark,
        onCobaltContainer = CobaltOnContainerDark,
        ironRed = IronRedErrorDark,
        ironRedContainer = IronRedContainerDark,
        onIronRedContainer = IronRedOnContainerDark,
    )

val LocalLoomSemanticColors = staticCompositionLocalOf { LightSemanticColors }

private val LightColorScheme =
    lightColorScheme(
        primary = CobaltPrimaryLight,
        onPrimary = CobaltOnPrimaryLight,
        primaryContainer = CobaltContainerLight,
        onPrimaryContainer = CobaltOnContainerLight,
        secondary = MintSecondaryLight,
        onSecondary = MintOnSecondaryLight,
        secondaryContainer = MintContainerLight,
        onSecondaryContainer = MintOnContainerLight,
        tertiary = BrassCautionLight,
        onTertiary = BrassOnCautionLight,
        tertiaryContainer = BrassContainerLight,
        onTertiaryContainer = BrassOnContainerLight,
        error = IronRedErrorLight,
        onError = IronRedOnErrorLight,
        errorContainer = IronRedContainerLight,
        onErrorContainer = IronRedOnContainerLight,
        background = LinenSurface,
        onBackground = LinenOnSurface,
        surface = LinenSurface,
        onSurface = LinenOnSurface,
        surfaceVariant = LinenSurfaceContainer,
        onSurfaceVariant = LinenOnSurfaceVariant,
        surfaceContainerLowest = LinenSurfaceLowest,
        surfaceContainerLow = LinenSurface,
        surfaceContainer = LinenSurfaceContainer,
        surfaceContainerHigh = LinenSurfaceHigh,
        outline = LinenStitchOutline,
        outlineVariant = LinenOutlineVariant,
    )

private val DarkColorScheme =
    darkColorScheme(
        primary = CobaltPrimaryDark,
        onPrimary = CobaltOnPrimaryDark,
        primaryContainer = CobaltContainerDark,
        onPrimaryContainer = CobaltOnContainerDark,
        secondary = MintSecondaryDark,
        onSecondary = MintOnSecondaryDark,
        secondaryContainer = MintContainerDark,
        onSecondaryContainer = MintOnContainerDark,
        tertiary = BrassCautionDark,
        onTertiary = BrassOnCautionDark,
        tertiaryContainer = BrassContainerDark,
        onTertiaryContainer = BrassOnContainerDark,
        error = IronRedErrorDark,
        onError = IronRedOnErrorDark,
        errorContainer = IronRedContainerDark,
        onErrorContainer = IronRedOnContainerDark,
        background = DenimSurface,
        onBackground = DenimOnSurface,
        surface = DenimSurface,
        onSurface = DenimOnSurface,
        surfaceVariant = DenimSurfaceContainer,
        onSurfaceVariant = DenimOnSurfaceVariant,
        surfaceContainerLowest = DenimSurfaceLowest,
        surfaceContainerLow = DenimSurface,
        surfaceContainer = DenimSurfaceContainer,
        surfaceContainerHigh = DenimSurfaceHigh,
        outline = DenimStitchOutline,
        outlineVariant = DenimOutlineVariant,
    )

object LoomTagTheme {
    val semantic: LoomSemanticColors
        @Composable
        @ReadOnlyComposable
        get() = LocalLoomSemanticColors.current
}

@Composable
fun LoomTagTheme(
    themePreference: ThemePreference = ThemePreference.SYSTEM,
    useDynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val darkTheme =
        when (themePreference) {
            ThemePreference.SYSTEM -> isSystemInDarkTheme()
            ThemePreference.LIGHT -> false
            ThemePreference.DARK -> true
        }
    val colorScheme =
        if (useDynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        } else if (darkTheme) {
            DarkColorScheme
        } else {
            LightColorScheme
        }
    val semantics = if (darkTheme) DarkSemanticColors else LightSemanticColors
    CompositionLocalProvider(LocalLoomSemanticColors provides semantics) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = LoomTagTypography,
            shapes = LoomTagShapes,
            content = content,
        )
    }
}
