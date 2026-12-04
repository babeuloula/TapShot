# 0014 — État du téléphone : appel, verrouillage, écran et posture

- **Statut** : accepté
- **Date** : 2026-12-04
- **Ticket** : TS-13

## Contexte
TS-13 demande l'état du téléphone (appel, proximité, à plat, écran allumé) sans permission, pour les garde-fous et pour couper l'écoute écran éteint. L'ADR 0007 a déjà placé la proximité et la position à plat dans le domaine.

## Décision
- **Appel** (`AndroidDeviceStateProvider`) : `AudioManager.mode` parmi sonnerie, appel, communication (VoIP), et, quand la version les a, filtrage d'appel (Android 11) et appels redirigés (Android 13). Aucune permission, contrairement à `TelephonyManager`.
- **Verrouillage** : `KeyguardManager.isKeyguardLocked`.
- **Écran** (`AndroidScreenStateMonitor`) : état initial `PowerManager.isInteractive`, puis diffusions `SCREEN_ON` / `SCREEN_OFF` écoutées par un récepteur dynamique pendant la collecte seulement. Android 13+ : récepteur non exporté (`RECEIVER_NOT_EXPORTED`), qui reçoit quand même les diffusions du système ; pas de `ContextCompat.registerReceiver`, qui s'appuie avant Android 13 sur la permission retirée par l'ADR 0005.
- **Posture** (`PostureTracker`, domaine) : gravité par passe-bas lent (≈ 0,3 Hz) ; « à plat » si |gravité Z| ≥ 9,3 m/s² et si la **médiane** de la rotation (ou, sans gyroscope, de l'écart à la gravité) reste sous 0,05 rad/s (0,15 m/s²) sur la dernière seconde, observée en entier. La médiane plutôt que le maximum : les taps sur la table sont brefs et ne la font pas monter, la main qui tient le téléphone presque à plat si. Proximité : dernier état mesuré, inconnu (`null`) sans capteur.

## Alternatives envisagées
- **`TelephonyManager.getCallState`** : demande `READ_PHONE_STATE`, interdit par la SPEC (§0 règle 3).
- **Maximum de la rotation sur la seconde** : chaque tap le ferait monter, et le garde-fou « à plat » ne bloquerait jamais les taps sur la table.
- **`ACTION_USER_PRESENT` pour le verrouillage** : le moment du geste suffit, une lecture directe est plus simple.

## Conséquences
- Seuils de posture : valeurs de départ dans `DetectionConfig`, à vérifier sur les traces réelles (téléphone posé sur la table, prise en main).
- Les garde-fous (epic 8) n'ont plus qu'à lire `GateContext` : `device.isInCall`, `device.isLocked`, `posture.proximityNear`, `posture.isLyingFlat`.
