package fr.babeuloula.tapshot.service

import fr.babeuloula.tapshot.domain.usecase.RunGestureDetection
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Vie de la détection pendant que le service d'accessibilité est connecté (SPEC §5.5) : à la
 * connexion, le service s'attache et la détection démarre dans un scope qui lui est propre ; à la
 * fin, le scope est annulé (capteurs libérés) et le service détaché.
 *
 * Le service lui-même ne fait que relayer ses rappels ici : toute la logique se teste sans lui.
 */
class GestureDetectionSession
    @Inject
    constructor(
        private val runGestureDetection: RunGestureDetection,
        private val connection: AccessibilityConnection,
    ) {
        private var scope: CoroutineScope? = null

        /** Vrai entre [start] et [stop]. */
        val isRunning: Boolean
            get() = scope != null

        /** Démarre la détection dans un scope tiré de [parent], pour le service [globalActions]. */
        fun start(
            parent: CoroutineScope,
            globalActions: GlobalActionPerformer,
        ) {
            stop()
            connection.attach(globalActions)
            scope =
                CoroutineScope(parent.coroutineContext + Job(parent.coroutineContext[Job])).also {
                    it.launch { runGestureDetection().collect {} }
                }
        }

        /** Arrête la détection et détache le service ; sans effet si elle ne tourne pas. */
        fun stop() {
            scope?.cancel()
            scope = null
            connection.detach()
        }
    }
