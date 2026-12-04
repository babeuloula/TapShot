package fr.babeuloula.tapshot.domain.fixtures

import fr.babeuloula.tapshot.domain.port.GestureAction
import fr.babeuloula.tapshot.domain.port.HapticFeedback

/**
 * Journal commun aux faux retours du geste : il garde l'ordre des appels entre vibration et action.
 */
class FeedbackLog {
    /** Appels dans l'ordre : [VIBRATION] ou [ACTION]. */
    val calls: MutableList<String> = mutableListOf()

    /** Noms des appels du journal. */
    companion object {
        /** Une vibration. */
        const val VIBRATION: String = "vibration"

        /** Une action. */
        const val ACTION: String = "action"
    }
}

/**
 * Vibration simulée, qui note chaque appel.
 *
 * @param log journal partagé avec l'action, pour vérifier l'ordre.
 */
class RecordingHapticFeedback(
    private val log: FeedbackLog = FeedbackLog(),
) : HapticFeedback {
    /** Nombre de vibrations. */
    val count: Int
        get() = log.calls.count { it == FeedbackLog.VIBRATION }

    override fun gestureRecognized() {
        log.calls += FeedbackLog.VIBRATION
    }
}

/**
 * Action simulée, qui note chaque appel et renvoie [result].
 *
 * @param log journal partagé avec la vibration, pour vérifier l'ordre.
 * @property result succès renvoyé par l'action.
 */
class RecordingGestureAction(
    private val log: FeedbackLog = FeedbackLog(),
    var result: Boolean = true,
) : GestureAction {
    /** Nombre d'actions. */
    val count: Int
        get() = log.calls.count { it == FeedbackLog.ACTION }

    override suspend fun perform(): Boolean {
        log.calls += FeedbackLog.ACTION
        return result
    }
}
