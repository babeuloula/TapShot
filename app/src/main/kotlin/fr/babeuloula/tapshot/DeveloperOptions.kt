package fr.babeuloula.tapshot

/**
 * Ce que la variante montre en plus pour le développement, fourni par le `DeveloperOptionsModule` de
 * chaque variante (`src/debug`, `src/release`).
 *
 * @property signalGraph mini graphe du signal Z dans la zone de test (SPEC §4.5), en debug seulement.
 * @property developerTools nom de l'activité des outils développeur (enregistreur de traces, SPEC §10),
 * `null` quand la variante n'en a pas.
 */
data class DeveloperOptions(
    val signalGraph: Boolean,
    val developerTools: String? = null,
)
