package fr.babeuloula.tapshot.domain.port

/**
 * Optimisation de la batterie d'Android pour TapShot (SPEC §4.1, §14) : un constructeur agressif
 * peut arrêter le service d'une app optimisée. Lue sans la permission
 * `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`, que TapShot ne demande pas.
 */
fun interface BatteryOptimizationStatus {
    /** Vrai quand l'utilisateur a exclu TapShot de l'optimisation de la batterie. */
    fun isExempt(): Boolean
}
