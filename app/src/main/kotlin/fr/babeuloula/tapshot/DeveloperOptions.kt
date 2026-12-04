package fr.babeuloula.tapshot

/**
 * Ce que la variante montre en plus pour le développement, fourni par le `DeveloperOptionsModule` de
 * chaque variante (`src/debug`, `src/release`).
 *
 * @property signalGraph mini graphe du signal Z dans la zone de test (SPEC §4.5), en debug seulement.
 */
data class DeveloperOptions(
    val signalGraph: Boolean,
)
