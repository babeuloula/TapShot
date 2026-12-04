package fr.babeuloula.tapshot.service

import android.accessibilityservice.AccessibilityService
import android.util.Log
import fr.babeuloula.tapshot.domain.port.GestureAction
import javax.inject.Inject

/**
 * Action du geste en v1 : la capture d'écran du système (SPEC §3.6), demandée au service
 * d'accessibilité. Le système l'enregistre dans son dossier habituel : aucune permission de stockage.
 *
 * Un échec (service déconnecté, écran protégé par `FLAG_SECURE` que le système refuse de capturer)
 * est journalisé, jamais levé.
 */
class ScreenshotAction
    @Inject
    constructor(
        private val connection: AccessibilityConnection,
    ) : GestureAction {
        override suspend fun perform(): Boolean {
            val done = connection.performGlobalAction(AccessibilityService.GLOBAL_ACTION_TAKE_SCREENSHOT)
            when (done) {
                null -> Log.w(TAG, "Screenshot skipped: the accessibility service is not connected")
                false -> Log.w(TAG, "Screenshot refused by the system (secure screen?)")
                true -> Unit
            }
            return done == true
        }

        private companion object {
            const val TAG = "TapShot"
        }
    }
