package fr.babeuloula.tapshot.domain.fixtures

/**
 * Vecteur sur les trois axes du téléphone, pour composer des signaux de test.
 *
 * @property x axe X (vers la droite de l'écran).
 * @property y axe Y (vers le haut de l'écran).
 * @property z axe Z (sort de l'écran, vers l'utilisateur).
 */
data class Vector3(
    val x: Float,
    val y: Float,
    val z: Float,
) {
    /** Somme axe par axe. */
    operator fun plus(other: Vector3): Vector3 = Vector3(x + other.x, y + other.y, z + other.z)

    /** Produit par un nombre. */
    operator fun times(factor: Float): Vector3 = Vector3(x * factor, y * factor, z * factor)

    /** Vecteurs remarquables. */
    companion object {
        /** Vecteur nul. */
        val ZERO: Vector3 = Vector3(0f, 0f, 0f)
    }
}
