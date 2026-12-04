package fr.babeuloula.tapshot.domain.usecase

import fr.babeuloula.tapshot.domain.port.BatteryOptimizationStatus

/** Dit si TapShot est exclu de l'optimisation de la batterie (SPEC §4.1). */
class IsExemptFromBatteryOptimization(
    private val status: BatteryOptimizationStatus,
) {
    /** Lecture à l'instant : l'utilisateur peut changer ce réglage à tout moment. */
    operator fun invoke(): Boolean = status.isExempt()
}
