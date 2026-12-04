# 0027 — Préparation pour F-Droid, soumission différée

- **Statut** : accepté
- **Date** : 2026-12-04
- **Ticket** : TS-35

## Contexte
La SPEC (§13) prévoit une publication sur F-Droid, avec la même démarche que PhotoSwipe. fdroiddata n'accepte pas encore un dépôt aussi récent : Jérémy a demandé de tout préparer, sans soumettre.

## Décision
- Reprendre la préparation de PhotoSwipe : `dependenciesInfo` désactivé, fiche `fastlane` en anglais et en français (textes et captures, vérifiés par `scripts/test_fastlane_metadata.py`), notes de version écrites par le workflow Release, `version.properties` joint à chaque release pour `UpdateCheckMode: HTTP` (le `versionCode` étant le nombre de commits, il ne se lit pas dans le code).
- La recette fdroiddata est versionnée dans `docs/fdroid/` en attendant la merge request ; la procédure est dans `docs/fdroid.md`.
- Captures prises sur un build **release** (sans les outils développeur), en mode démo de la barre d'état.
- Pas d'icône dans la fiche tant que le design n'est pas fait (SPEC §16) : F-Droid reprend celle de l'APK.

## Alternatives envisagées
- **Attendre pour tout préparer** : la fiche et le build se vérifient mieux au fil du projet, et la merge request ne demandera plus qu'une mise à jour des numéros.

## Conséquences
- TS-35 reste ouvert jusqu'à la merge request sur fdroiddata.
- Changer un écran montré dans les captures demande de les reprendre (procédure dans `docs/fdroid.md`).
