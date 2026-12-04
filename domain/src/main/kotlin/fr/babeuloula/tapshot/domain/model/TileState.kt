package fr.babeuloula.tapshot.domain.model

/** État de la tuile des réglages rapides (SPEC §4, point 5) : le même que l'interrupteur de l'écran principal. */
enum class TileState {
    /** Le service tourne et le geste est activé : un appui le met en pause. */
    ACTIVE,

    /** Le service tourne et le geste est en pause : un appui le réactive. */
    PAUSED,

    /** Le service est désactivé ou arrêté par Android : le geste ne peut pas marcher, un appui ouvre l'application. */
    UNAVAILABLE,
    ;

    /** États de la tuile, d'après le service et les réglages. */
    companion object {
        /** Le service l'emporte : sans lui, activer le geste ne servirait à rien. */
        fun of(
            service: ServiceState,
            enabled: Boolean,
        ): TileState =
            when {
                service != ServiceState.RUNNING -> UNAVAILABLE
                enabled -> ACTIVE
                else -> PAUSED
            }
    }
}
