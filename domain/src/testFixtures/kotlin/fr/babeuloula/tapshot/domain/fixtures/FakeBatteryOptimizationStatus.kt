package fr.babeuloula.tapshot.domain.fixtures

import fr.babeuloula.tapshot.domain.port.BatteryOptimizationStatus

/**
 * Optimisation de la batterie simulée.
 *
 * @property exempt vrai quand TapShot est exclu de l'optimisation ; le test le change à la main.
 */
class FakeBatteryOptimizationStatus(
    var exempt: Boolean = false,
) : BatteryOptimizationStatus {
    /** Nombre de lectures. */
    var reads: Int = 0
        private set

    override fun isExempt(): Boolean {
        reads++
        return exempt
    }
}
