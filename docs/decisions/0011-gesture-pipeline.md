# 0011 — Pipeline du geste, garde-fous et use case de détection

- **Statut** : accepté
- **Date** : 2026-12-04
- **Ticket** : TS-10

## Contexte
TS-10 demande un pipeline `Flow<SensorSample>` → `Flow<GestureEvent>`, l'interface `GestureGate` évaluée au déclenchement, les ports `GestureAction` et `HapticFeedback` (vibration puis action) et le use case `RunGestureDetection` qui relit la configuration à chaque changement de réglage. La SPEC (§5.5) place dans le service la règle d'écoute (geste activé et écran allumé, `combine` + `flatMapLatest`).

## Décision
- **`GesturePipeline`** (`domain/service`) assemble détecteur et séquence pour une configuration ; chaque collecte repart de zéro (nouvelle gravité, aucune séquence en cours), ce qui règle le passage écran éteint/allumé en pleine séquence (SPEC §14).
- **`GateKeeper`** (`domain/gate`) regroupe tous les garde-fous et l'état du téléphone : il évalue, seulement quand un geste est reconnu et dans l'ordre de `GateId`, ceux activés dans les réglages, et nomme le premier qui bloque. L'état du téléphone n'est pas lu s'il n'y a rien à évaluer.
- **`GestureResponse`** (`domain/service`) porte la règle « vibration (si activée) puis action » ; un refus du système ne coupe pas la détection.
- **`RunGestureDetection`** (`domain/usecase`) porte la règle d'écoute **dans le domaine** plutôt que dans le service : `combine(réglages, écran)` puis `flatMapLatest`, capteurs écoutés seulement si le geste est activé et l'écran allumé. La détection repart à chaque changement de ce qui la concerne (configuration, garde-fous, vibration). Elle tourne sur un dispatcher injecté (calcul) ; la réponse au geste a lieu dans le contexte du collecteur. Le service n'a plus qu'à collecter ce flux.
- La règle Konsist « les ports du domaine ne déclarent que des interfaces » (PhotoSwipe, ADR 0006) est ajoutée maintenant que les ports existent.
- **Turbine** est ajouté pour tester les `Flow` (prévu par la SPEC §11).

## Alternatives envisagées
- **Règle d'écoute dans `TapShotAccessibilityService`** (SPEC §5.5 à la lettre) : non testable sans Android ; dans le domaine, elle se teste avec des fakes.
- **Garder la sous-collection des capteurs ouverte quand seul un réglage change** : éviterait de réenregistrer les capteurs, au prix d'une configuration mutable dans le détecteur. Les réglages changent rarement : KISS.
- **Tous les ports passés au use case** : constructeur à huit paramètres, signe d'un manque de cohésion ; `GateKeeper` et `GestureResponse` sont des responsabilités réelles et testées à part.

## Conséquences
- `TapShotAccessibilityService` (epic 5) collecte `RunGestureDetection()` dans son scope, sans logique propre.
- Le mode test de la zone de test (TS-25) s'ajoutera dans `RunGestureDetection` : l'action y sera remplacée par un retour visuel.
