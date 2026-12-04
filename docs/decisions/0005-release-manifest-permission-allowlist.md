# 0005 — Liste blanche des permissions vérifiée sur le manifeste fusionné de la release

- **Statut** : accepté
- **Date** : 2026-12-04
- **Ticket** : TS-5

## Contexte
TapShot ne doit demander que la vibration (SPEC §0 règle 3, §13) : c'est sa raison d'être face à Tap, Tap. Une bibliothèque peut ajouter une permission en silence par fusion de manifestes. Dès Compose, `androidx.core` déclare et demande `${applicationId}.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`, une permission de signature qui protège les récepteurs dynamiques non exportés d'avant Android 13 (`ContextCompat.registerReceiver`).

## Décision
- Une tâche Gradle **`checkReleaseManifestPermissions`** (`CheckManifestPermissionsTask`, `build-logic`), enregistrée par la convention `tapshot.android.application`, lit le manifeste fusionné de la release (`SingleArtifact.MERGED_MANIFEST`), relève les permissions demandées (`uses-permission`, `uses-permission-sdk-23`) et échoue en listant chacune de celles qui ne sont pas dans `ProjectConfig.ALLOWED_PERMISSIONS` (`android.permission.VIBRATE`). La tâche `quality` en dépend : la CI la lance à chaque PR.
- Les attributs `android:permission` des services (`BIND_ACCESSIBILITY_SERVICE`, `BIND_QUICK_SETTINGS_TILE`) protègent un composant et ne donnent aucun droit : ils ne sont pas comptés.
- La permission de `androidx.core` est retirée du manifeste (`tools:node="remove"`, déclaration et demande). TapShot n'utilise pas `ContextCompat.registerReceiver` avec `RECEIVER_NOT_EXPORTED` : le seul récepteur dynamique prévu écoute `SCREEN_ON` / `SCREEN_OFF`, diffusions protégées que seul le système peut envoyer (SPEC §5.3).

## Alternatives envisagées
- **Test unitaire de `:app` sur le manifeste source** : il ne voit pas ce qu'ajoutent les bibliothèques, ce qui est justement le risque.
- **Lire l'APK construit (`aapt2 dump permissions`)** : demande `assembleRelease` et les outils du SDK dans la tâche ; le manifeste fusionné contient la même information, plus tôt.
- **Garder la permission de `androidx.core`** : sans danger (signature, propre à l'app), mais elle contredit la promesse « seulement la vibration » et apparaîtrait dans F-Droid.

## Conséquences
- Toute nouvelle permission, de notre code ou d'une bibliothèque, casse `quality` et la CI avec un message qui la nomme.
- Ajouter une permission demande de modifier `ALLOWED_PERMISSIONS`, donc une décision explicite (et un ADR).
- Si un jour un récepteur dynamique non exporté est nécessaire avant Android 13, il faudra réévaluer le retrait de la permission de `androidx.core`.
