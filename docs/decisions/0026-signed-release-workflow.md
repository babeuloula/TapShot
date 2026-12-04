# 0026 — Release signée publiée par la CI

- **Statut** : accepté
- **Date** : 2026-12-04
- **Ticket** : TS-34

## Contexte
La SPEC (§13) prévoit une release GitHub (APK signé) puis F-Droid. Jérémy a demandé de reprendre ce que fait PhotoSwipe : workflow de release à la main, clé hors dépôt dans les secrets, version tirée du tag, notes F-Droid. TapShot ne va pas sur le Play Store.

## Décision
- **Version** : `versionName` tiré du dernier tag `vX.Y.Z` (`AppVersion` de `build-logic` : `X.Y.Z` sur le tag, `X.Y.Z-dev.N` après, `0.0.0-dev` sans tag), `versionCode` = nombre de commits (toujours croissant). Les tags `vX.Y.Z-dev.N` ne comptent pas.
- **Signature** : `keystore.properties` à la racine (ignoré par Git) désigne la clé ; absent, la release se construit sans signature (CI). La clé vit dans `~/.android/tapshot-release.jks` et les secrets `TAPSHOT_RELEASE_*` ; jamais dans le dépôt.
- **Workflow « Release »** (`workflow_dispatch`, depuis `main`, version `vX.Y.Z`) : exige la CI de ce commit verte au lieu de la relancer ; commite les notes F-Droid sur `release/vX.Y.Z` ; construit l'APK signé, vérifie sa signature et qu'il ne demande que `VIBRATE` (en plus de `checkReleaseManifestPermissions`) ; pose le tag et publie la release (APK, `version.properties` pour la vérification des mises à jour de F-Droid) seulement à la fin ; ouvre la PR de retour vers `main`, mergée en merge commit (auto-merge avec `TAPSHOT_RELEASE_TOKEN`).
- **Pré-versions** : `vX.Y.Z-dev.N`, lancé à la main (le workflow pose le tag sur `main`) ou par un tag poussé, publie un APK debug en pré-version ; tout autre tag poussé à la main est supprimé. L'aiguillage est vérifié par `scripts/test_release_workflow.py`.
- **Notes** : générées par GitHub (`.github/release.yml` exclut le label `release`) ; les notes F-Droid n'en gardent que les PR `feat` et `fix`, en phrases, 500 caractères au plus (`scripts/fdroid_changelog.py`, testé).
- **APK seul**, pas d'AAB : pas de Play Store.

## Alternatives envisagées
- **Signer en local et publier à la main** : la clé et le build dépendent d'une machine ; une erreur de manipulation publie un APK non vérifié.
- **Release sur chaque tag poussé** : une faute de frappe dans un tag publierait une version ; le workflow manuel vérifie tout avant de taguer.
- **`versionCode` saisi à la main** : facile à oublier, et F-Droid refuse une version qui ne monte pas.

## Conséquences
- La clé de release et ses secrets sont créés une fois par Jérémy (`docs/release.md`) : sans eux, le workflow s'arrête avant de publier.
- Un APK de développement et un APK de release n'ont pas la même signature : passer de l'un à l'autre demande de désinstaller.
- Vérifié en local avec une clé jetable : APK signé, `versionName` tiré d'un tag temporaire, `VIBRATE` seule, installation sur un émulateur propre, service d'accessibilité lié après R8.
