package fr.babeuloula.tapshot.domain.port

import kotlinx.coroutines.flow.Flow

/**
 * Mode test du service (SPEC §4.3, §4.5) : tant qu'un écran de l'application l'occupe (calibration,
 * zone de test), le geste reconnu ne déclenche ni vibration ni capture. Plusieurs écrans peuvent
 * l'occuper : il reste actif tant qu'un seul ne l'a pas rendu.
 */
interface TestMode {
    /** Vrai tant qu'au moins un écran occupe le mode test ; émet chaque changement. */
    fun isActive(): Flow<Boolean>

    /** Un écran entre en mode test. */
    fun enter()

    /** Un écran sort du mode test, après un [enter]. */
    fun leave()
}
