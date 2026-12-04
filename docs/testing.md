# Tests

> Document vivant : il décrit les tests **actuels** du dépôt et leur écart avec la SPEC §11. Il est mis à jour dans chaque PR qui ajoute un type de test, un outil ou une commande.

## 1. Principes

- **Chaque ticket est livré avec ses tests.** Rien n'est terminé sans tests verts, en local comme en CI.
- **Sur la JVM d'abord** : les tests unitaires tournent sans émulateur, y compris ceux qui ont besoin d'Android (Robolectric, ADR 0004).
- **Noms en anglais, qui décrivent le comportement** : `` `ignores a tap that comes before the minimum gap` ``. Commentaires et KDoc en français ; detekt exige une KDoc sur toute l'API publique du code de production (`UndocumentedPublic*`).
- **Un test qui ne peut pas échouer ne sert à rien.** Quand un test s'appuie sur un outil maison, cet outil est lui-même testé sur des cas qui contiennent volontairement des erreurs.
- Le temps (`Clock`) et la concurrence sont injectés, jamais appelés en statique, pour rester testables.

## 2. Commandes

Prérequis : JDK 17 (`export JAVA_HOME=/opt/homebrew/opt/openjdk@17` sur la machine de Jérémy).

```bash
./gradlew test                                   # tous les tests : modules et conventions build-logic
./gradlew test quality assembleDebug             # ce que doit faire passer chaque commit
./gradlew :domain:test                           # un seul module JVM
./gradlew :architecture-tests:test               # règles d'architecture (Konsist)
./gradlew :app:testDebugUnitTest                 # tests de :app (variante debug)
./gradlew :app:testDebugUnitTest --tests '*MainActivityTest'   # une classe
python3 -m unittest discover -s scripts           # tests des scripts de la CI (Python, bibliothèque standard)
```

Rapports : `<module>/build/reports/tests/<tâche>/index.html` (HTML lisible) et `<module>/build/test-results/` (XML JUnit). En CI, le résumé JUnit s'affiche dans le run et l'artefact `reports` (7 jours) contient le journal du build et tous les rapports (tests, ktlint, detekt, Lint).

## 3. Outils par module

| Module | Outils |
|---|---|
| `:domain` | JUnit Jupiter (JUnit 6) |
| `:architecture-tests` | JUnit Jupiter + Konsist (lecture des sources de tous les modules, fixtures jamais compilées) |
| `:data` | JUnit 4 |
| `:app` | JUnit 4, Robolectric (API 34 par défaut, API 29 par `@Config(sdk = [Build.VERSION_CODES.Q])`), Compose UI Test (`createAndroidComposeRule` v2) |
| `scripts/` | `unittest` de Python (bibliothèque standard), fichiers `test_*.py` |
| `build-logic` | JUnit Jupiter + `ProjectBuilder` de Gradle (un projet de test par convention, catalogue `libs` simulé par `FakeVersionCatalogs`) |

## 4. Ce qui est testé aujourd'hui

- **Conventions Gradle** (`build-logic`) : SDK et JVM appliqués, KSP sans kapt et une tâche à la fois, ktlint et detekt bloquants et appliqués d'office, Lint bloquant avec `MissingTranslation` en erreur.
- **Permissions** (`ManifestPermissionsTest`, `build-logic`) : lecture des `uses-permission` (et `-sdk-23`) d'un manifeste fusionné, protections de services ignorées, tâche qui échoue en nommant chaque permission en trop et qui passe avec la vibration seule ; la convention application branche la vérification sur `quality`. Sur le vrai build, `./gradlew :app:checkReleaseManifestPermissions` vérifie le manifeste fusionné de la release (ajouter `INTERNET` le fait échouer).
- **Architecture** (`:architecture-tests`, ADR 0006) : `ModuleDependencyTest` applique les règles au vrai code (domaine sans Android ni modules extérieurs, `:data` importé par `:app` seulement depuis `di`) et vérifie que chaque module scanné n'est pas vide ; `ArchitectureRulesTest` prouve que chaque règle détecte ses violations sur des fixtures. Importer `android.util.Log` dans le domaine fait échouer `./gradlew test`.
- **Scripts de la CI** : `deprecation_report.py` relève les dépréciations Kotlin (deux formats du compilateur) et Gradle, sans doublon, en chemins relatifs au dépôt.
- **Squelette** : `:domain` n'a pas Android sur son classpath, `:data` l'a ; `TapShotApplication` est la racine Hilt.
- **Thème** (`TapShotThemeTest`) : palette de repli claire et sombre, couleurs dynamiques à partir d'Android 12 seulement (repli sur Android 10 et 11, rendu réel sous l'API 29), mode du système suivi (qualificateurs `night` / `notnight`), typographie et formes fournies.
- **Traductions** : `LocalizationTest` (chaque clé anglaise traduite en français et inversement, langues déclarées dans `locales_config.xml` et le manifeste) ; son lecteur `TranslatableResources` est lui-même testé sur des fixtures incomplètes (`src/test/resources/fixtures/i18n`) ; `PluralsTest` vérifie les règles de pluriel de chaque langue (0 et 1 au singulier en français). Android Lint (`MissingTranslation` en erreur) bloque aussi une clé non traduite.
- **Activité** (`MainActivityTest`) : rendu de l'écran d'accueil, barres système transparentes (edge-to-edge), retour prédictif déclaré.

## 5. Robolectric

- Convention `tapshot.android.robolectric` : jars Android résolus par Gradle et copiés dans `build/robolectric-jars`, tests lancés hors ligne (`robolectric.offline=true`). Monter Robolectric impose de vérifier le suffixe `-iN` de `robolectric-androidAll` et `robolectric-androidAll-q` dans le catalogue.
- `src/test/resources/robolectric.properties` : `sdk=34` (Robolectric exige Java 21 au-delà).
- Valeurs de thème : composer dans `Robolectric.buildActivity(ComponentActivity::class.java)` puis `ShadowLooper.idleMainLooper()`. Écran complet : `createAndroidComposeRule<MainActivity>()` (API v2).
