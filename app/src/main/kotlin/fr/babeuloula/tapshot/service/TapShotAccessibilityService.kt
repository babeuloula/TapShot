package fr.babeuloula.tapshot.service

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.view.accessibility.AccessibilityEvent
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import javax.inject.Inject

/**
 * Service d'accessibilité **bridé** de TapShot (SPEC §0 règle 4, §5.5) : il ne sert qu'à demander la
 * capture d'écran au système. Sa configuration (`res/xml/accessibility_service.xml`) lui interdit de
 * lire le contenu de l'écran et ne déclare aucun type d'événement : il n'en reçoit aucun.
 *
 * Il ne fait que relayer ses rappels à [GestureDetectionSession], qui démarre la détection à la
 * connexion et l'arrête à la fin du service.
 */
@AndroidEntryPoint
class TapShotAccessibilityService : AccessibilityService() {
    /** Détection démarrée à la connexion du service, arrêtée à sa fin. */
    @Inject
    lateinit var session: GestureDetectionSession

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    override fun onServiceConnected() {
        super.onServiceConnected()
        session.start(serviceScope, ::performGlobalAction)
    }

    /** Aucun type d'événement n'est déclaré : rien n'arrive ici, et rien n'y serait lu. */
    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit

    override fun onInterrupt() = Unit

    override fun onUnbind(intent: Intent?): Boolean {
        session.stop()
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        session.stop()
        serviceScope.cancel()
        super.onDestroy()
    }
}
