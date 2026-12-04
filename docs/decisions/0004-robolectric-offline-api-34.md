# 0004 — Robolectric hors ligne, sur l'API 34 et l'API 29

- **Statut** : accepté
- **Date** : 2026-12-04
- **Ticket** : TS-3

## Contexte
TS-3 demande un test de rendu du thème et de l'activité. Ces tests ont besoin du framework Android sur la JVM : Robolectric. Deux contraintes, déjà rencontrées sur PhotoSwipe (ses ADR 0002 et PS-181) :
- Robolectric exige Java 21 pour simuler les API 35 et plus, alors que le projet compile en JDK 17 (minimum d'AGP 9.5, `ProjectConfig`) ;
- par défaut, Robolectric télécharge son jar Android depuis Maven Central à chaque machine propre, et Maven Central renvoie des erreurs 429 en CI.

TapShot vise Android 10 (`minSdk` 29) : les chemins propres aux anciennes versions (pas de couleurs dynamiques avant Android 12, par exemple) doivent aussi se tester.

## Décision
- Convention `tapshot.android.robolectric` (`build-logic`), à appliquer après une convention Android : elle ajoute Robolectric, résout **par Gradle** deux jars `android-all-instrumented` du catalogue (API 34 et API 29), les copie dans `build/robolectric-jars` et lance les tests avec `robolectric.offline=true`. Les ressources et le manifeste fusionnés sont fournis aux tests.
- `robolectric.properties` de chaque module : `sdk=34`, la plus haute API possible en JDK 17. Un test d'Android 10 s'annote `@Config(sdk = [Build.VERSION_CODES.Q])`.
- Une valeur qui dépend de la version d'Android se passe aussi en paramètre quand c'est simple (`TapShotTheme(sdkInt = …)`), pour tester toutes les versions sans changer de jar.

## Alternatives envisagées
- **Passer le projet en JDK 21** : possible, mais AGP et la CI de PhotoSwipe tournent en 17 ; le gain (tester l'API 35+) ne justifie pas l'écart.
- **Laisser Robolectric télécharger ses jars** : échecs aléatoires en CI.
- **Émulateur pour tous les tests d'interface** : bien plus lent ; réservé aux tests qui ont besoin de vrais capteurs ou services.

## Conséquences
- Monter la version de Robolectric impose de vérifier le suffixe `-iN` des jars du catalogue (sinon « Path is not a file »).
- Les comportements propres aux API 35+ (couleur des barres système, par exemple) ne se testent pas sous Robolectric.
