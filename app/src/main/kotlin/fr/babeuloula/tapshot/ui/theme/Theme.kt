package fr.babeuloula.tapshot.ui.theme

import android.os.Build
import androidx.annotation.ChecksSdkIntAtLeast
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

/**
 * Thème Material 3 de TapShot (SPEC §8) : couleurs, typographie et formes.
 *
 * Les couleurs dynamiques (Material You, tirées du fond d'écran) n'existent que depuis Android 12
 * (API 31) : sur Android 10 et 11, ou quand [dynamicColor] est faux, la palette de repli
 * ([LightColorScheme], [DarkColorScheme]) s'applique.
 *
 * @param darkTheme `true` pour le thème sombre ; suit le réglage du système par défaut.
 * @param dynamicColor `true` pour les couleurs du fond d'écran quand Android les fournit.
 * @param sdkInt version d'Android, injectable pour les tests ; celle du téléphone par défaut.
 */
@Composable
fun TapShotTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    sdkInt: Int = Build.VERSION.SDK_INT,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val colorScheme: ColorScheme =
        when {
            dynamicColor && supportsDynamicColor(sdkInt) && darkTheme -> dynamicDarkColorScheme(context)
            dynamicColor && supportsDynamicColor(sdkInt) -> dynamicLightColorScheme(context)
            darkTheme -> DarkColorScheme
            else -> LightColorScheme
        }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = TapShotTypography,
        shapes = TapShotShapes,
        content = content,
    )
}

/** Vrai si Android fournit les couleurs dynamiques (Material You), c'est-à-dire depuis Android 12. */
@ChecksSdkIntAtLeast(api = Build.VERSION_CODES.S, parameter = 0)
internal fun supportsDynamicColor(sdkInt: Int): Boolean = sdkInt >= Build.VERSION_CODES.S
