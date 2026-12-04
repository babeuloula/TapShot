package fr.babeuloula.tapshot.domain.fixtures

/** Côté du téléphone qui reçoit le tap. */
enum class TapSide(
    /** Signe du premier pic sur l'axe Z : le dos pousse le téléphone vers l'utilisateur (+Z). */
    val zSign: Float,
) {
    /** Tap au dos du téléphone : le geste attendu. */
    BACK(1f),

    /** Tap sur l'écran (frappe au clavier, jeu) : premier pic vers le dos (-Z). */
    SCREEN(-1f),
}
