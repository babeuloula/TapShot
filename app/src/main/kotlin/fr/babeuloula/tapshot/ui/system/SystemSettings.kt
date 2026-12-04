package fr.babeuloula.tapshot.ui.system

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.annotation.RequiresApi

/**
 * Ouvre un écran des réglages d'Android. Certains constructeurs retirent des écrans : sans écran pour
 * [action], on se rabat sur les réglages généraux plutôt que de planter.
 */
fun Context.openSystemSettings(
    action: String,
    configure: Intent.() -> Unit = {},
) {
    val intent = Intent(action).apply(configure).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    try {
        startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}

/** Ouvre la fiche de l'application dans les réglages, d'où l'on autorise les paramètres restreints. */
fun Context.openAppDetails() {
    openSystemSettings(Settings.ACTION_APPLICATION_DETAILS_SETTINGS) {
        data = Uri.fromParts("package", packageName, null)
    }
}

/**
 * Ouvre la liste des optimisations de la batterie, où l'utilisateur exclut TapShot lui-même : la
 * demande directe exigerait la permission `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` (SPEC §4.1).
 */
fun Context.openBatteryOptimizationSettings() {
    openSystemSettings(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
}

/** Ouvre le choix de la langue de TapShot, le réglage par application d'Android 13+ (SPEC §4.2, §9). */
@RequiresApi(Build.VERSION_CODES.TIRAMISU)
fun Context.openAppLocaleSettings() {
    openSystemSettings(Settings.ACTION_APP_LOCALE_SETTINGS) {
        data = Uri.fromParts("package", packageName, null)
    }
}

/**
 * Ouvre [url] dans le navigateur. TapShot n'a pas accès à Internet : c'est le navigateur qui charge la
 * page. Sans navigateur, rien ne se passe.
 */
fun Context.openWebPage(url: String) {
    try {
        startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (_: ActivityNotFoundException) {
        // Aucun navigateur : le lien reste affiché, l'utilisateur peut le recopier.
    }
}
