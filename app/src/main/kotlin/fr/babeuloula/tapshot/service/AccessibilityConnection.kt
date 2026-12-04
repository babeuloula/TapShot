package fr.babeuloula.tapshot.service

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Lien entre le service d'accessibilité, quand Android l'a connecté, et ce qui a besoin de lui
 * (la capture d'écran). Le service s'y attache à sa connexion et s'en détache à sa fin ; le reste
 * de l'application ne garde jamais de référence au service lui-même.
 */
@Singleton
class AccessibilityConnection
    @Inject
    constructor() {
        @Volatile
        private var performer: GlobalActionPerformer? = null
        private val attachedState = MutableStateFlow(false)

        /** Vrai tant qu'un service est attaché. */
        val isAttached: Boolean
            get() = performer != null

        /** Vrai tant qu'un service est attaché, puis chacun de ses changements : l'état publié par le service. */
        val attached: StateFlow<Boolean> = attachedState.asStateFlow()

        /** Attache le service connecté. */
        fun attach(globalActions: GlobalActionPerformer) {
            performer = globalActions
            attachedState.value = true
        }

        /** Détache le service, qui n'est plus connecté. */
        fun detach() {
            performer = null
            attachedState.value = false
        }

        /**
         * Demande l'action globale [action] (`AccessibilityService.GLOBAL_ACTION_*`) au service ;
         * `null` si aucun service n'est connecté.
         */
        fun performGlobalAction(action: Int): Boolean? = performer?.performGlobalAction(action)
    }

/** Ce que le service sait faire pour l'application : une action globale d'Android. */
fun interface GlobalActionPerformer {
    /** Demande l'action globale [action] ; faux si le système la refuse. */
    fun performGlobalAction(action: Int): Boolean
}
