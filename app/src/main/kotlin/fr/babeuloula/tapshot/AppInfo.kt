package fr.babeuloula.tapshot

/**
 * Ce que l'application dit d'elle-même dans « À propos » (SPEC §4.2).
 *
 * @property version nom de version, celui du manifeste.
 * @property repository adresse du dépôt du code source.
 */
data class AppInfo(
    val version: String,
    val repository: String = REPOSITORY,
) {
    /** Valeurs fixes. */
    companion object {
        /** Dépôt public du code source. */
        const val REPOSITORY: String = "https://github.com/babeuloula/TapShot"
    }
}
