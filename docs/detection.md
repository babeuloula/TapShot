# Détection du geste

> Document vivant : il décrit l'algorithme **actuel** et ses seuils. Tout changement d'un seuil est tracé dans un ADR (SPEC §0 règle 8) et reporté ici.

## 1. Chaîne de détection

```
échantillons capteurs → filtre passe-haut → détecteur de taps candidats → reconnaissance de séquence (2|3) → garde-fous → action
```

Tout est du Kotlin pur dans `:domain`, piloté par les horodatages des capteurs (nanosecondes monotones), jamais par l'heure système. Les axes sont ceux du téléphone : X vers la droite de l'écran, Y vers le haut, **Z sort de l'écran vers l'utilisateur**.

## 2. Filtre passe-haut (`HighPassFilter`)

Retire la gravité et les mouvements lents de l'accéléromètre : la gravité est estimée par un passe-bas du premier ordre, puis soustraite. Le coefficient se recalcule à chaque échantillon d'après l'écart réel entre deux horodatages : le filtre reste juste quand les capteurs livrent moins vite que demandé ou sautent des échantillons. Coupure à **2 Hz** (ADR 0009).

## 3. Tap candidat (`TapCandidateDetector`)

Un **choc** commence quand |Z filtré| dépasse la moitié du seuil et finit quand il repasse dessous (ou quand le retour dure trop). Il devient un **tap candidat** s'il remplit tous ces critères :

| Critère | Règle | Valeur de départ |
|---|---|---|
| Amplitude | pic \|Z\| ≥ seuil × sensibilité | seuil 3 m/s² sans calibration |
| Netteté | montée (début → pic) ≤ … et retour (pic → sous la moitié du seuil) ≤ … | 20 ms et 40 ms |
| Dominance de Z | pic Z ≥ k × max(pic X, pic Y) | k = 2 |
| Sens | première excursion du côté d'un choc au dos | Z positif (`backTapSign = +1`, figé par l'ADR 0017) |
| Gyroscope calme | norme ≤ … de 50 ms avant le choc jusqu'à sa fin ; sauté sans gyroscope | 1,5 rad/s |
| Période réfractaire | après tout choc qui atteint le seuil, retenu ou non | 80 ms |

Pourquoi ces critères :
- un tap est un choc **bref** : marcher ou poser le téléphone donne des pics larges ;
- un tap au dos pousse le téléphone **vers l'utilisateur** ; un tap sur l'écran (frappe au clavier, jeu) pousse dans l'autre sens : c'est le principal filtre contre les faux positifs ;
- un tap fait à peine tourner le téléphone ; une manipulation, si ;
- les oscillations d'un choc ne doivent pas compter comme d'autres taps (réfractaire, même pour un choc rejeté : sinon la deuxième oscillation d'un tap sur l'écran passerait pour un tap au dos).

Le détecteur mesure aussi l'**énergie avant le choc** : moyenne quadratique de la norme 3 axes du signal filtré sur les 300 ms qui précèdent, pour exiger le calme avant le premier tap d'une séquence.

## 4. Séquence de N taps (`TapSequenceRecognizer`)

| Règle | Valeur de départ |
|---|---|
| Intervalle entre deux taps (de pic à pic) dans `[minGap, maxGap]` | 100 ms, 450 ms (calibré, borné à [250, 700] ms) |
| Intervalle < `minGap` : tap ignoré ; > `maxGap` : la séquence repart avec ce tap | |
| Calme avant le premier tap : énergie des 300 ms précédentes ≤ bruit de fond × 3 | bruit de fond 0,2 m/s² sans calibration |
| Au N-ième tap : geste reconnu aussitôt, puis cooldown sans aucun événement | 1,5 s |
| Séquence sans suite : abandonnée, progression remise à zéro, après `maxGap` + 2 × `maxFall` (délai de confirmation d'un tap arrivé à temps) | 530 ms |

En mode 2 taps, un triple tap ne déclenche qu'une fois : le 3e tap tombe dans le cooldown (ADR 0010).

## 5. Garde-fous et réponse

Quand la séquence est reconnue, `GateKeeper` évalue les garde-fous activés (appel, poche, à plat, écran de verrouillage), dans cet ordre, avec l'état du téléphone du moment : le premier qui bloque transforme le geste en `GestureBlocked(gate)`. Sinon, `GestureResponse` fait vibrer (si activé) **puis** déclenche l'action.

Les capteurs ne sont écoutés que lorsque le geste est activé et l'écran allumé (`RunGestureDetection`). Chaque reprise de l'écoute repart de zéro : une séquence coupée par l'extinction de l'écran ne se termine jamais.

### Posture (`PostureTracker`)

| Règle | Valeur de départ |
|---|---|
| Gravité estimée par un passe-bas lent | coupure ≈ 0,3 Hz |
| À plat : \|gravité Z\| ≥ … | 9,3 m/s² |
| Immobile : médiane de la rotation sur la dernière seconde ≤ … (sans gyroscope : médiane de l'écart à la gravité ≤ …) | 0,05 rad/s (0,15 m/s²) |
| Proximité : dernier état mesuré ; inconnue sans capteur | |

La médiane plutôt que le maximum : les taps sur une table sont brefs et ne la font pas monter, la main qui tient le téléphone presque à plat si (ADR 0014).

## 6. Sensibilité

Le curseur à 5 crans multiplie le seuil : × 1,4 / 1,2 / 1 / 0,85 / 0,7 du cran 0 (moins sensible) au cran 4 (plus sensible), défaut cran 2 (ADR 0008). Il s'applique au seuil calibré, sans refaire la calibration, et le service le prend en compte aussitôt (la détection repart avec la nouvelle configuration). Réglé par le curseur de l'écran principal ; testé sur le pipeline avec chaque cran (un geste de pic ≈ 3,1 m/s² passe à partir du cran du milieu).

### Calibration (`CalibrationCalculator`, ADR 0022)

Deux enregistrements : le téléphone immobile en main, puis 5 fois le geste.

| Grandeur | Calcul |
|---|---|
| Bruit de fond | moyenne quadratique de la norme de l'accélération filtrée, après 300 ms de mise en route du filtre ; au moins 0,02 m/s² |
| Seuil bas de détection | max(bruit × 4, 1 m/s²), avec tous les autres critères d'un tap |
| Gestes retenus | taps regroupés tant qu'ils sont à 700 ms au plus ; seuls les gestes d'exactement N taps comptent ; il en faut 3 (sinon `NotEnoughGestures`) |
| Seuil | max(bruit × 4, 0,6 × 20e centile des amplitudes, rang le plus proche) |
| `maxGap` | plus grand intervalle de pic à pic × 1,3, borné à [250, 700] ms |

Étapes à l'écran (`RunCalibration`, ADR 0023) : 3 s d'immobilité (horodatages des capteurs) ; gestes comptés en direct, fin quand le 5e geste est fini (700 ms sans tap) ou au bout de 30 s ; vérification par `GesturePipeline` avec la configuration calibrée, sans garde-fou, sur 3 essais (un essai = une séquence commencée, finie par un geste reconnu ou abandonnée). Pendant la calibration, le service est en mode test : il reconnaît le geste sans y répondre.

## 7. Enregistrer une trace

1. Installer la version **debug** (`./gradlew installDebug`) : elle ajoute une icône « TapShot traces ».
2. Choisir le scénario (doubles ou triples taps, frappe, marche, table, tapotements sur la table, poche, prise en main) et le nombre de gestes que la trace va contenir (0 pour les scénarios qui ne doivent jamais déclencher).
3. « Démarrer l'enregistrement », faire le scénario (l'écran reste allumé), puis « Arrêter et enregistrer ».
4. « Partager la trace » : le CSV (`files/traces/<scénario>-<date>.csv`) part par la feuille de partage d'Android.

Format : en-tête `# scenario=…`, `# tap_count=…`, `# expected_gestures=…`, `# device=…`, puis `type,timestamp_ns,x,y,z` et un échantillon par ligne (ADR 0015). Les traces étiquetées s'ajoutent ensuite dans `domain/src/test/resources/traces/` pour les tests de rejeu.

## 8. Tests de rejeu

Chaque trace de `domain/src/test/resources/traces/` passe dans le vrai pipeline, avec tous les garde-fous actifs (`TraceReplayTest`, ADR 0016) : le nombre de gestes qui déclenchent l'action doit être celui de son étiquette. Le rapport s'écrit dans `domain/build/reports/trace-replay.md`.

Aujourd'hui, une trace **synthétique** par scénario (`synthetic-*.csv`, régénérées par `./gradlew :domain:generateSyntheticTraces`) :

| Trace | Attendu | Obtenu | Bloqués |
|---|---|---|---|
| synthetic-two_taps | 5 | 5 | 0 |
| synthetic-three_taps | 5 | 5 | 0 |
| synthetic-typing | 0 | 0 | 0 |
| synthetic-walking | 0 | 0 | 0 |
| synthetic-on_table | 0 | 0 | 0 |
| synthetic-tapping_table | 0 | 0 | 3 (à plat) |
| synthetic-pocket | 0 | 0 | 1 (poche) |
| synthetic-pick_up | 0 | 0 | 0 |

**Ajouter une trace réelle** : l'enregistrer (§7), la copier dans `domain/src/test/resources/traces/` sous un nom qui dit l'appareil et le scénario (`pixel8-three_taps-1.csv`), vérifier ou corriger son étiquette `expected_gestures`, lancer `./gradlew :domain:test`.

**Rejouer sur l'appareil** : dans l'enregistreur (version debug), « Rejouer » une trace rangée : la détection la reçoit à la place des capteurs, au rythme de l'enregistrement, jusqu'à « Revenir aux vrais capteurs ».

## 9. Valeurs de départ et ajustements

Toutes les valeurs vivent dans `DetectionConfig` (`domain/model`). Ce sont des valeurs de départ : elles seront ajustées sur les traces réelles du téléphone de Jérémy (TS-16, ADR 0017).

**Fréquence** : 200 Hz, le plafond sans permission ; `HIGH_SAMPLING_RATE_SENSORS` n'est pas demandée. L'émulateur ne livre que 100 Hz : il ne sert pas à juger la détection.

| Date | Valeur | Avant → après | ADR |
|---|---|---|---|
| 2026-12-04 | Coupure du filtre passe-haut | 5 Hz → 2 Hz | 0009 |
| 2026-12-04 | Sens du choc au dos | figé à Z positif ; 200 Hz sans `HIGH_SAMPLING_RATE_SENSORS` ; seuils inchangés en attendant les traces réelles | 0017 |
