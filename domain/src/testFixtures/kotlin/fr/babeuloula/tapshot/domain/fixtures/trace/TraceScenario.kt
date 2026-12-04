package fr.babeuloula.tapshot.domain.fixtures.trace

import fr.babeuloula.tapshot.domain.model.TapCount

/**
 * Scénarios de traces à enregistrer (SPEC §10) : les gestes à reconnaître et les situations qui ne
 * doivent jamais déclencher.
 *
 * @property tapCount nombre de taps du geste pendant l'enregistrement.
 * @property gesturesByDefault nombre de gestes attendus proposé par défaut : aucun, sauf pour les
 * scénarios de geste, où l'utilisateur dit combien il en a fait.
 */
enum class TraceScenario(
    val tapCount: TapCount,
    val gesturesByDefault: Int,
) {
    /** Doubles taps au dos, téléphone en main. */
    TWO_TAPS(TapCount.TWO, gesturesByDefault = 5),

    /** Triples taps au dos, téléphone en main. */
    THREE_TAPS(TapCount.THREE, gesturesByDefault = 5),

    /** Frappe au clavier sur l'écran. */
    TYPING(TapCount.THREE, gesturesByDefault = 0),

    /** Marche, téléphone en main. */
    WALKING(TapCount.THREE, gesturesByDefault = 0),

    /** Téléphone posé sur une table. */
    ON_TABLE(TapCount.THREE, gesturesByDefault = 0),

    /** Tapotements sur la table où le téléphone est posé. */
    TAPPING_TABLE(TapCount.THREE, gesturesByDefault = 0),

    /** Mise en poche et sortie de la poche. */
    POCKET(TapCount.THREE, gesturesByDefault = 0),

    /** Prise en main du téléphone posé, puis reposé. */
    PICK_UP(TapCount.THREE, gesturesByDefault = 0),
}
