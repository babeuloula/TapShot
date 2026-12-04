# Publier une release

Les releases sont construites et signées par la CI (workflow **Release**, `.github/workflows/release.yml`, ADR 0026). La clé de signature ne quitte jamais la machine de Jérémy et les secrets du dépôt : ni le dépôt, ni les journaux ne la contiennent.

## 1. Une seule fois : la clé de release

**La clé signe toutes les versions à venir.** Perdue, aucune mise à jour ne s'installera plus par-dessus une version existante : il faudrait désinstaller TapShot. Elle se garde donc précieusement, avec ses mots de passe, dans le gestionnaire de mots de passe.

```bash
keytool -genkeypair -keystore ~/.android/tapshot-release.jks -alias tapshot \
  -keyalg RSA -keysize 4096 -validity 10000 -dname "CN=TapShot"
```

`keytool` (fourni avec le JDK) demande le mot de passe du magasin, puis celui de la clé : les noter dans le gestionnaire de mots de passe. Sauvegarder aussi `~/.android/tapshot-release.jks` (copie hors de la machine).

## 2. Une seule fois : les secrets et réglages du dépôt

```bash
base64 -i ~/.android/tapshot-release.jks | gh secret set TAPSHOT_RELEASE_KEYSTORE_BASE64
gh secret set TAPSHOT_RELEASE_KEYSTORE_PASSWORD   # mot de passe du magasin, demandé par gh
gh secret set TAPSHOT_RELEASE_KEY_PASSWORD        # mot de passe de la clé
```

Facultatif mais recommandé : `TAPSHOT_RELEASE_TOKEN`, un jeton personnel GitHub à grain fin limité au dépôt TapShot (Contents et Pull requests en écriture). Avec lui, la PR de retour vers `main` lance la CI et se merge seule ; sans lui, elle s'ouvre sans CI et se merge à la main.

```bash
gh secret set TAPSHOT_RELEASE_TOKEN
```

Réglages du dépôt, déjà faits : « Allow auto-merge » (Settings → General) et le label `release`. Pour le cas sans jeton : « Allow GitHub Actions to create and approve pull requests » (Settings → Actions → General).

## 3. Publier

1. Vérifier que la CI du dernier commit de `main` est verte.
2. **Actions → Release → Run workflow**, depuis `main`, version `vX.Y.Z` (par exemple `v0.1.0`).

Le workflow refuse une version mal formée, déjà publiée, ou un commit de `main` dont la CI n'est pas verte. Puis il :

- crée la branche `release/vX.Y.Z` et y commite les notes de version F-Droid (`fastlane/metadata/android/en-US/changelogs/default.txt`, tirées des PR `feat` et `fix` par `scripts/fdroid-changelog.sh`) ;
- construit l'APK signé (`versionName` = `X.Y.Z` depuis le tag, `versionCode` = nombre de commits), vérifie sa signature et qu'il ne demande que `VIBRATE` ;
- pose le tag `vX.Y.Z` et crée la release GitHub avec les notes générées, `tapshot-vX.Y.Z.apk` et `version.properties` (lu par F-Droid) ;
- ouvre la PR `chore(release): vX.Y.Z` vers `main` (label `release`, exclu des notes suivantes), à merger en **merge commit**.

Si une étape échoue avant la publication, rien n'est tagué ni publié : corriger, puis relancer.

## 4. Pré-versions de développement

Pour partager un build de développement (outils développeur compris) : **Actions → Release → Run workflow** depuis `main` avec la version `vX.Y.Z-dev.N` (le workflow pose le tag sur le dernier commit de `main`), ou pousser soi-même le tag :

```bash
gh workflow run release.yml -f version=v0.1.0-dev.1
# ou
git tag v0.1.0-dev.1 && git push origin v0.1.0-dev.1
```

Le workflow publie `tapshot-v0.1.0-dev.1-debug.apk` dans une pré-version, jamais « latest ». Tout autre tag poussé à la main est supprimé : une release officielle passe toujours par le workflow.

## 5. Installer une release

Télécharger `tapshot-vX.Y.Z.apk` depuis la [page des releases](https://github.com/babeuloula/TapShot/releases), l'ouvrir sur le téléphone et autoriser l'installation depuis cette source. Une version de développement (signée par une autre clé) doit être désinstallée avant. Puis suivre l'activation du service (README), dont l'étape des paramètres restreints sur Android 13 et plus.

## Construire une release signée en local

Créer `keystore.properties` à la racine (ignoré par Git) :

```properties
storeFile=/Users/<vous>/.android/tapshot-release.jks
storePassword=…
keyAlias=tapshot
keyPassword=…
```

puis `./gradlew assembleRelease` : l'APK signé est dans `app/build/outputs/apk/release/`. Sans ce fichier, la release se construit sans signature (c'est le cas de la CI) et ne s'installe pas.
