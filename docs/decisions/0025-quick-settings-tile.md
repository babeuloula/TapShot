# 0025 — Tuile des réglages rapides

- **Statut** : accepté
- **Date** : 2026-12-04
- **Ticket** : TS-32

## Contexte
La SPEC (§4, point 5) veut une tuile « TapShot » : active = geste activé, inactive = en pause, indisponible = service d'accessibilité désactivé, et « un appui ouvre alors l'app ». Sur émulateur API 37, un appui sur une tuile tierce en `Tile.STATE_UNAVAILABLE` n'arrive jamais au `TileService` : SystemUI l'ignore. La SPEC ne dit rien du service activé mais arrêté par Android.

## Décision
- **États** (`TileState`, domaine) : le service d'abord, puis l'interrupteur général. Service désactivé **ou arrêté** → `UNAVAILABLE` (le geste ne peut pas marcher) ; sinon `ACTIVE` ou `PAUSED` selon `enabled`, le même réglage que l'interrupteur de l'écran principal : les deux restent synchronisés sans rien de plus.
- **Apparence** : `UNAVAILABLE` s'affiche en tuile **inactive** avec le sous-titre « Service désactivé », pour que l'appui arrive et ouvre l'application (déverrouillage d'abord si besoin, `unlockAndRun`). `ACTIVE` : tuile active, « Geste actif » ; `PAUSED` : tuile inactive, « En pause ».
- **Logique sans Android** : `TileController` (suivi de l'état, réponse à l'appui) sur les use cases `ObserveTileState` et `ToggleEnabled` ; `TapShotTileService` ne fait que relayer. L'état n'est suivi que pendant que la tuile est visible (`onStartListening` / `onStopListening`).
- **Manifeste** : service protégé par `BIND_QUICK_SETTINGS_TILE` (protection, pas une permission demandée : la liste blanche reste `VIBRATE`), `TOGGLEABLE_TILE` pour être annoncée comme un interrupteur. Icône provisoire `ic_tile` en attendant le design (SPEC §16).

## Alternatives envisagées
- **`STATE_UNAVAILABLE`** : grise la tuile comme Android le fait pour ses propres tuiles, mais l'appui ne fait plus rien ; contraire à la SPEC.
- **Ouvrir l'application par un appui long** : Android ouvre alors les informations de l'application, pas TapShot, et le geste n'est pas connu.

## Conséquences
- Une tuile indisponible ressemble à une tuile en pause ; seul le sous-titre les distingue.
- Vérifié à la main sur émulateur (`docs/testing.md` §7) : le `TileService` lui-même n'est pas testable avec Robolectric.
