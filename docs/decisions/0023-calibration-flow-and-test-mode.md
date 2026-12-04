# 0023 — Parcours de calibration et mode test du service

- **Statut** : accepté
- **Date** : 2026-12-04
- **Ticket** : TS-24

## Contexte
La SPEC (§3.4, §4.3) décrit la calibration en étapes (immobile 3 s, 5 gestes, résultat, 3 essais de vérification avec taux de réussite, enregistrer ou recommencer), avec un compteur de taps en direct ; le ticket ajoute « service en mode test pendant la calibration ». Le §4.5 définit le mode test pour la zone de test : « le service ne prend pas de capture ». La SPEC ne dit ni quand une étape se termine, ni ce qu'est un essai, ni comment l'écran et le service, qui vivent dans le même processus, partagent le mode test.

## Décision
- **Étapes en flux du domaine** (`RunCalibration`) : chacune écoute les capteurs le temps de sa collecte et se termine seule. Les durées se mesurent sur les horodatages des capteurs (testable sans horloge).
  - Immobile : 3 s d'échantillons, puis `CalibrationCalculator.noiseFloor`.
  - Gestes : taps comptés en direct avec le détecteur de la calibration ; un tap à plus de 700 ms du précédent commence un geste. Fin quand le 5e geste est fini (700 ms sans tap), ou au bout de 30 s ; puis `CalibrationCalculator.calculate`.
  - Vérification : `GesturePipeline` avec la configuration calibrée et la sensibilité actuelle, sans garde-fou. Un **essai** commence au premier tap d'une séquence et finit par un geste reconnu (réussite) ou une séquence abandonnée (échec) ; 3 essais.
- **Mode test** : port `TestMode` (compteur d'écrans qui l'occupent), implémenté en mémoire dans `:app` (`InMemoryTestMode`, singleton partagé avec le service). Le service reconnaît toujours le geste, mais `GestureResponse` lit le mode test au moment du geste et ne répond pas (ni vibration ni capture) tant qu'il est actif : basculer le mode test ne relance pas la détection. `HoldTestMode` l'occupe le temps d'une coroutine et le rend à son annulation, quoi qu'il arrive.
- **Cycle de vie** : l'écran occupe le mode test entre `ON_START` et `ON_STOP`. Quitter l'écran au milieu d'une étape la perd (l'écoute s'arrête, retour aux explications) ; une vérification terminée reste affichée pour pouvoir enregistrer.
- **Recalibrer après un changement de N** : `Settings.calibrationOutdated` (calibration faite pour l'autre nombre de taps) ; l'accueil le dit et propose « Recalibrer ». Le choix de N arrive avec l'écran principal (TS-26).

## Alternatives envisagées
- **Mode test enregistré dans DataStore** : survivrait à la mort du processus et pourrait laisser le geste muet ; en mémoire, il meurt avec le processus.
- **Couper l'écoute du service en mode test** : la zone de test (TS-25) a besoin des événements du service ; on coupe seulement la réponse.
- **Booléen plutôt que compteur** : la calibration et la zone de test pourraient se chevaucher (navigation), la première qui sort rendrait le geste actif trop tôt.
- **Fin de l'étape des gestes sur un bouton** : un geste de plus à faire à la main ; la fin automatique suffit, avec un délai maximal.

## Conséquences
- L'écran et le service écoutent les capteurs en même temps pendant la calibration ; c'est le seul moment où ils sont enregistrés deux fois.
- La zone de test (TS-25) réutilise `HoldTestMode`.
