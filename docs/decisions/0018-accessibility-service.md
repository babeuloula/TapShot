# 0018 — Service d'accessibilité bridé, session de détection et capture d'écran

- **Statut** : accepté
- **Date** : 2026-12-04
- **Tickets** : TS-17, TS-18

## Contexte
La SPEC (§5.5, §3.6) fait tourner la détection dans `TapShotAccessibilityService`, avec une configuration minimale, et prend la capture par `performGlobalAction(GLOBAL_ACTION_TAKE_SCREENSHOT)`, précédée d'une vibration. TS-17 et TS-18 sont livrés ensemble : le service ne peut pas tourner sans action à injecter, et l'action a besoin du service connecté.

## Décision
- **Service mince** : `TapShotAccessibilityService` relaie seulement ses rappels à `GestureDetectionSession` (connexion → `start`, `onUnbind`/`onDestroy` → `stop`). La session attache le service à `AccessibilityConnection`, collecte `RunGestureDetection` dans un scope enfant du scope du service, et l'annule à l'arrêt (capteurs libérés). Toute la logique se teste sans le service.
- **`AccessibilityConnection`** (singleton) : seul lien vers le service connecté, sous la forme d'un `GlobalActionPerformer` ; personne ne garde de référence au service. `ScreenshotAction` lui demande la capture ; `null` (service déconnecté) ou `false` (refus du système, par exemple un écran `FLAG_SECURE`) sont journalisés, jamais levés.
- **Configuration XML** : celle de la SPEC, plus `settingsActivity` (le bouton « Réglages » de la fiche d'accessibilité ouvre TapShot). Aucun `accessibilityEventTypes`, `canRetrieveWindowContent="false"` : vérifié sur l'émulateur, Android lie le service avec `capabilities=0` et `eventTypes=` vide.
- **Vibration** : `AndroidHapticFeedback` (`:data`), effet prédéfini `EFFECT_CLICK` (Android 10+), silencieux sans vibreur. La permission `VIBRATE` est déclarée par le manifeste de `:data`, qui s'en sert (Lint l'exige du module) ; le manifeste fusionné de la release ne contient qu'elle.
- **Assemblage** : `di/DetectionModule` construit `GateKeeper` (tous les garde-fous), `GestureResponse` et `RunGestureDetection`, le domaine n'ayant aucune annotation d'injection. Les fournisseurs Hilt sont exclus de `LongParameterList` (detekt) : ils reprennent les paramètres du constructeur qu'ils appellent.

## Alternatives envisagées
- **Logique dans le service** (SPEC §5.5 à la lettre) : un `AccessibilityService` ne se teste pas sans le système ; la session apporte la même chose en testable.
- **Référence statique au service** : interdite (SPEC §12, pas de singleton statique) et source de fuites.
- **Vibration par motif** (`createOneShot`) : l'effet prédéfini suit le réglage du fabricant et reste court.

## Conséquences
- **Vérification manuelle** (émulateur, 2026-12-04) : service lié sans capacité ni événement ; capteurs enregistrés écran allumé et libérés écran éteint (`dumpsys sensorservice`) ; la trace synthétique de 5 triples taps, rejouée dans la détection, a produit 5 captures dans `Pictures/Screenshots`. La procédure est dans `docs/testing.md`.
- Après un arrêt forcé de l'application, Android ne relie pas le service : il faut le réactiver dans les réglages (cas limite du §14, guidé par l'activation, epic 6).
