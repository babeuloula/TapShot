# F-Droid

TapShot est prêt pour F-Droid, comme PhotoSwipe, mais **pas encore soumis** : fdroiddata attend que le dépôt existe depuis environ 3 mois. Le jour venu, il ne reste que la merge request (§3).

F-Droid compile l'application depuis les sources et la signe avec sa propre clé : on ne passe pas d'une installation GitHub (clé de release) à une installation F-Droid sans désinstaller.

## 1. Ce qui est en place

- **Build libre et reproductible** : aucune dépendance non libre (ni Google Play Services, ni Firebase, ni outil de suivi) ; `dependenciesInfo` désactivé dans `app/build.gradle.kts`, F-Droid refusant ce bloc chiffré pour Google. La release se construit sans signature quand `keystore.properties` est absent, ce qui est le cas chez F-Droid.
- **Version** (ADR 0026) : `versionName` tiré du tag `vX.Y.Z`, `versionCode` = nombre de commits. F-Droid clone tout l'historique : il retrouve le même `versionCode` au même tag.
- **Fiche** : `fastlane/metadata/android/en-US/` et `fr-FR/` (titre, descriptions courte et complète, 4 captures : écran principal, activation, calibration, zone de test). `scripts/test_fastlane_metadata.py` vérifie les deux langues et les limites de taille de F-Droid.
- **Notes de version** : `fastlane/metadata/android/en-US/changelogs/default.txt`, écrit par le workflow Release dans le commit tagué (500 caractères au plus, les autres langues reprennent l'anglais).
- **Mises à jour automatiques** : chaque release GitHub porte `version.properties` (`versionCode`, `versionName`), lu par `UpdateCheckMode: HTTP`.
- **Recette** : [`fdroid/fr.babeuloula.tapshot.yml`](fdroid/fr.babeuloula.tapshot.yml), à copier dans fdroiddata.

## 2. Ce qui manque encore

- **L'icône** (`images/icon.png`, 512 × 512) : elle viendra avec le design (SPEC §16). D'ici là, F-Droid prend celle de l'APK.
- **Une première release GitHub** `v0.1.0` (workflow Release, `docs/release.md`) : la recette compile ce tag.

## 3. Soumettre (dans environ 3 mois)

1. Publier la release `vX.Y.Z` voulue (workflow Release) et noter son `versionCode` dans `version.properties`.
2. Dans la recette, mettre `versionName`, `versionCode`, `commit`, `CurrentVersion` et `CurrentVersionCode` à cette release.
3. Vérifier en local avec [fdroidserver](https://f-droid.org/docs/Installing_the_Server_and_Repo_Tools/) : dans un clone de fdroiddata, copier la recette dans `metadata/`, puis `fdroid readmeta`, `fdroid lint fr.babeuloula.tapshot` et `fdroid build -v -l fr.babeuloula.tapshot`.
4. Ouvrir la merge request sur [fdroiddata](https://gitlab.com/fdroid/fdroiddata) (modèle « App inclusion »), comme pour PhotoSwipe.

Ensuite, chaque release GitHub suffit : F-Droid la détecte par `version.properties` et compile le tag.

## 4. Reprendre les captures

Sur l'émulateur `Medium_Phone_API_37.0` (1080 × 2400), avec un **build release** (pas d'outils développeur) installé après désinstallation de la version debug, et le service actif :

```bash
adb shell settings put global sysui_demo_allowed 1
adb shell am broadcast -a com.android.systemui.demo -e command enter
adb shell am broadcast -a com.android.systemui.demo -e command clock -e hhmm 0941
adb shell am broadcast -a com.android.systemui.demo -e command battery -e level 100 -e plugged false
adb shell am broadcast -a com.android.systemui.demo -e command notifications -e visible false
adb shell cmd locale set-app-locales fr.babeuloula.tapshot --locales en-US   # puis fr-FR
adb exec-out screencap -p > 1.png                                            # écran par écran
adb shell am broadcast -a com.android.systemui.demo -e command exit
```

Captures : 1 écran principal, 2 activation (service arrêté), 3 calibration, 4 zone de test ; converties en JPEG (`sips -s format jpeg -s formatOptions 85`) dans `images/phoneScreenshots/` de chaque langue. Éviter `uiautomator dump` pour viser les boutons : il suspend le service, l'écran change de taille pendant la lecture.
