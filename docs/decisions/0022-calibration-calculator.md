# 0022 — Calcul de la calibration

- **Statut** : accepté
- **Date** : 2026-12-04
- **Ticket** : TS-23

## Contexte
La SPEC (§3.4) fixe les formules : bruit de fond = écart-type du signal filtré, téléphone immobile en main 3 s ; taps détectés « avec un seuil bas » sur 5 gestes ; `threshold` = max(bruit × 4, 60 % du 20e centile des amplitudes) ; `maxGap` = plus grand intervalle × 1,3, borné à [250, 700] ms ; « résultat invalide si pas assez de taps » (TS-23). Elle ne dit pas comment mesurer l'écart-type, ce qu'est le seuil bas, comment compter les gestes ni combien en exiger.

## Décision
`CalibrationCalculator` (`domain/service`), pur et sans état, reçoit les échantillons des deux étapes et rend un `CalibrationOutcome` : `Calibrated(CalibrationResult)` ou `NotEnoughGestures(found, required)`.

- **Bruit de fond** : moyenne quadratique de la **norme** de l'accélération filtrée (trois axes), soit l'écart-type d'un signal de moyenne nulle. C'est la grandeur que la séquence compare au bruit pour exiger le calme avant le premier tap (`precedingEnergy`, ADR 0009, 0010) : le bruit calibré se mesure comme il sert. Les 300 premières millisecondes sont ignorées (mise en route du filtre, ≈ 4 constantes de temps à 2 Hz). Plancher de 0,02 m/s² : un bruit nul rendrait le calme impossible à atteindre.
- **Seuil bas** de détection : bruit × 4 (la même borne que le seuil final : un pic plus faible ne pourrait jamais servir), jamais sous **1 m/s²**. Sans ce plancher, un bruit mesuré à l'arrêt plus faible que celui de l'étape des taps fait passer le bruit pour des taps (cas testé). Tous les autres critères d'un tap s'appliquent (netteté, dominance de Z, sens, gyroscope) : le détecteur du service est réutilisé tel quel, sensibilité neutre.
- **Gestes** : les taps sont regroupés tant qu'ils sont séparés de 700 ms au plus (la borne haute de `maxGap`). Seuls les gestes d'**exactement** N taps comptent ; il en faut **3 sur les 5** demandés. Un tap manqué ou en trop écarte son geste au lieu de fausser les intervalles.
- **Centile** : rang le plus proche (la plus petite amplitude dont au moins 20 % des valeurs sont inférieures ou égales), sans interpolation.
- **Intervalles** : de pic à pic, comme la séquence les mesure (ADR 0010).
- **Sensibilité** : le seuil enregistré est celui d'avant la sensibilité ; `DetectionConfig.effectiveThreshold` le multiplie ensuite (ADR 0008), sans refaire la calibration.

## Alternatives envisagées
- **Écart-type sur Z seul** : plus fidèle à la lettre de la SPEC, mais incohérent avec le calme avant le geste, mesuré sur les trois axes : avec un bruit égal sur chaque axe, l'exigence de calme serait √3 fois trop stricte.
- **Tous les taps, sans regrouper en gestes** : un rebond ou un tap parasite fausserait le plus grand intervalle, qui fixe `maxGap`.
- **Exiger les 5 gestes** : trop strict pour une première calibration ; 3 gestes donnent déjà 6 à 9 amplitudes et 3 à 6 intervalles.

## Conséquences
- L'écran de calibration (TS-24) enregistre les deux étapes, appelle le calculateur, et sur `NotEnoughGestures` propose de recommencer.
- Les constantes (`NOISE_FACTOR`, `AMPLITUDE_SHARE`, `MIN_GESTURES`, `MIN_TAP_AMPLITUDE`…) sont des valeurs de départ : un ajustement sur traces réelles est tracé dans `docs/detection.md` (SPEC §0.8).
