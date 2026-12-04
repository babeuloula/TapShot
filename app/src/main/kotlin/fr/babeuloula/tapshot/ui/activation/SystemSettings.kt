package fr.babeuloula.tapshot.ui.activation

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings

/**
 * Ouvre un écran des réglages d'Android. Certains constructeurs retirent des écrans : sans écran pour
 * [action], on se rabat sur les réglages généraux plutôt que de planter.
 */
internal fun Context.openSystemSettings(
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
internal fun Context.openAppDetails() {
    openSystemSettings(Settings.ACTION_APPLICATION_DETAILS_SETTINGS) {
        data = Uri.fromParts("package", packageName, null)
    }
}

/**
 * Ouvre la liste des optimisations de la batterie, où l'utilisateur exclut TapShot lui-même : la
 * demande directe exigerait la permission `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` (SPEC §4.1).
 */
internal fun Context.openBatteryOptimizationSettings() {
    openSystemSettings(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
}
