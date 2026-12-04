package fr.babeuloula.tapshot.domain.usecase

import fr.babeuloula.tapshot.domain.port.TestMode
import kotlinx.coroutines.awaitCancellation

/**
 * Garde le service en mode test (SPEC §4.3, §4.5) le temps d'une coroutine : il y entre à l'appel et
 * n'en sort qu'à l'annulation de celle-ci, quelle qu'en soit la cause. Aucun écran ne peut ainsi
 * oublier de le rendre.
 */
class HoldTestMode(
    private val testMode: TestMode,
) {
    /** Suspend jusqu'à l'annulation, en mode test. */
    suspend operator fun invoke(): Nothing {
        testMode.enter()
        try {
            awaitCancellation()
        } finally {
            testMode.leave()
        }
    }
}
