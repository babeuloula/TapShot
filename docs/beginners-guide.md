# Guide pour les néophytes

Ce guide explique, sans prérequis, les outils et le vocabulaire du projet, puis le rôle de chaque dossier. Pour le détail technique, voir [architecture.md](architecture.md).

## 1. Le vocabulaire

### Android
Le système d'exploitation des téléphones Google, Samsung, etc. Une application Android est distribuée sous forme de fichier **APK** qu'on installe sur le téléphone. TapShot est publiée sur GitHub (et plus tard F-Droid), pas sur le Play Store.

### Kotlin
Le **langage de programmation** dans lequel l'application est écrite. Google le recommande pour Android. Il est moderne, concis, et évite beaucoup d'erreurs classiques, par exemple les valeurs `null` inattendues. Les fichiers Kotlin se terminent par `.kt`. Le code Kotlin est compilé pour la **JVM** (Java Virtual Machine), le même environnement d'exécution que Java.

### JDK (Java Development Kit)
Les outils qui compilent et exécutent du code pour la JVM. Il faut un JDK installé pour construire le projet. Nous utilisons la version 17.

### Android SDK et niveaux d'API
Le **SDK** (Software Development Kit) Android contient les bibliothèques du système et les outils pour construire une application. Chaque version d'Android a un numéro d'**API** : Android 10 = API 29, Android 13 = API 33, Android 17 = API 37.
- `minSdk = 29` : l'application ne s'installe pas sur une version plus ancienne qu'Android 10.
- `targetSdk = 37` : l'application déclare être testée pour Android 17 et en adopte les comportements.
- `compileSdk = 37` : la version du SDK utilisée pour compiler.

### Gradle
L'outil de **construction** (« build ») du projet. Il télécharge les bibliothèques, compile le code, lance les tests et produit l'APK. On le pilote avec des **tâches**, par exemple :
- `./gradlew test` lance les tests ;
- `./gradlew assembleDebug` produit l'APK de développement.

Les fichiers de configuration Gradle sont écrits en Kotlin et se terminent par `.gradle.kts`.

### Gradle Wrapper (`gradlew`)
Un petit script fourni dans le dépôt. Il télécharge automatiquement **la bonne version de Gradle**, et vérifie qu'elle n'a pas été altérée (somme de contrôle), ce qui évite à chacun de l'installer. On utilise toujours `./gradlew` (ou `gradlew.bat` sous Windows), jamais un `gradle` installé à la main.

### Android Gradle Plugin (AGP)
L'extension de Gradle, maintenue par Google, qui sait construire une application Android : gestion des ressources, du manifeste, de l'APK, etc.

### Module
Un sous-projet Gradle, avec son propre code et sa propre configuration. Découper en modules impose des frontières : un module ne peut utiliser que les modules dont il dépend explicitement. TapShot a trois modules : `app`, `data` et `domain` (voir plus bas), plus un module `architecture-tests` qui ne contient que des tests.

### Version catalog (`libs.versions.toml`)
Un fichier unique qui liste toutes les bibliothèques et leurs versions. Les modules y font référence (`libs.junit4`) au lieu de répéter les numéros de version partout.

### Plugin de convention (`build-logic/`)
Un plugin Gradle propre au projet, qui regroupe les réglages communs à plusieurs modules : version d'Android visée, version de Java, outils de qualité. Au lieu de recopier ces réglages dans chaque module, celui-ci applique simplement `tapshot.android.library` (ou `tapshot.android.application`, ou `tapshot.jvm.library`). Pour changer un réglage partout, on le modifie à un seul endroit : `build-logic/.../ProjectConfig.kt`.

### Manifeste (`AndroidManifest.xml`)
La carte d'identité de l'application pour Android : son nom, ses écrans (« activités »), ses services et les **permissions** demandées. TapShot ne demande que la vibration : ni Internet, ni téléphone, ni notifications. Les bibliothèques ont aussi leur manifeste, fusionné avec le nôtre à la construction : une tâche (`checkReleaseManifestPermissions`, lancée par `./gradlew quality`) vérifie qu'aucune n'ajoute de permission en douce.

### Ressources (`res/`)
Tout ce qui n'est pas du code : textes traduits (`strings.xml`), icônes, couleurs, etc. `values/` contient la version par défaut (anglais) et `values-fr/` la traduction française. Android choisit automatiquement selon la langue du téléphone.
- **Pluriels** (`plurals.xml`) : « 1 tap », « 3 taps ». Chaque langue a ses règles (en français, 0 est au singulier), donc on ne colle jamais un nombre et un mot nous-mêmes : on demande la bonne forme à Android avec `getQuantityString` (ou `pluralStringResource` en Compose).
- **Langue par application** (`res/xml/locales_config.xml`) : la liste des langues que l'on peut choisir pour TapShot seule, dans les réglages d'Android 13+, sans changer la langue du téléphone.
- **Ajouter une langue** : créer `values-xx/` avec toutes les clés, puis ajouter `xx` dans `locales_config.xml`. Un test (`LocalizationTest`) échoue si une clé manque ou si la langue n'est pas déclarée.

### Activity
Un « écran » au sens Android, et le point d'entrée de l'interface. TapShot n'en a qu'une (`MainActivity`) ; les différents écrans sont dessinés en Compose à l'intérieur.

### Navigation
Le passage d'un écran à l'autre (activation, écran principal, calibration, zone de test, à propos) est géré par **Navigation Compose**. Chaque écran a une « destination » (`ui/navigation/Destinations.kt`) ; le bouton retour d'Android remonte la pile des écrans visités.

### Hilt (injection de dépendances)
Une classe a souvent besoin d'autres objets pour travailler : une horloge, la source des capteurs… Plutôt que de les créer elle-même, elle les reçoit dans son constructeur. **Hilt** se charge de fabriquer ces objets et de les lui fournir. Avantage : dans un test, on peut lui donner une fausse horloge ou de faux capteurs.
- `@HiltAndroidApp` sur `TapShotApplication` démarre Hilt au lancement de l'application.

### KSP
Un outil qui lit les annotations du code (comme `@Inject`) pendant la compilation et génère du code Kotlin. Hilt s'en sert pour écrire automatiquement le code d'assemblage. Il remplace l'ancien outil, **kapt**, plus lent.

### Jetpack Compose
La bibliothèque de Google pour décrire l'interface en Kotlin plutôt qu'en XML. Un écran est une fonction annotée `@Composable` ; quand les données changent, Compose redessine seulement ce qui doit l'être. Une fonction annotée `@Preview` (ou `@PreviewLightDark`, qui montre les thèmes clair et sombre) s'affiche directement dans Android Studio, sans lancer l'application.

### Material 3 et thème
**Material 3** est le système de design de Google : composants (boutons, cartes, interrupteurs), couleurs, typographie et formes. Le **thème** (`TapShotTheme`, dans `ui/theme/`) rassemble ces choix à un seul endroit ; les écrans les lisent via `MaterialTheme` au lieu d'écrire des couleurs ou des tailles en dur.
- **Couleurs dynamiques** : à partir d'Android 12, les couleurs de l'application sont tirées du fond d'écran du téléphone (Material You). Sur Android 10 et 11, une palette fixe les remplace.
- **Clair / sombre** : le thème suit le réglage du téléphone.
- **Edge-to-edge** : l'application se dessine sur tout l'écran, y compris sous la barre d'état et la barre de navigation. Les **insets** sont les marges qu'il faut laisser pour que le contenu ne passe pas sous ces barres ; le `Scaffold` de Material 3 les calcule pour nous.
- **Retour prédictif** : sur Android 13 et plus, quand on commence le geste « retour », Android montre un aperçu de l'écran sur lequel on va revenir.

### Outils de qualité : ktlint, detekt, Android Lint
Trois « relecteurs automatiques », qui font échouer le build au moindre problème :
- **ktlint** vérifie la **mise en forme** (espaces, indentation, ordre des imports). Les règles sont dans `.editorconfig`. `./gradlew ktlintFormat` corrige tout seul la plupart des problèmes.
- **detekt** cherche les **mauvaises pratiques** : fonction trop longue ou trop complexe, code inutilisé, « nombre magique » sans nom, classe publique sans documentation… Ses réglages sont dans `config/detekt/detekt.yml`.
- **Android Lint** connaît Android : ressource manquante, API trop récente pour le téléphone, **traduction manquante**. Une chaîne présente en anglais mais pas en français fait échouer le build.

Une seule commande lance les trois : `./gradlew quality`.

### DataStore
La bibliothèque d'Android qui enregistre de petites données (ici les réglages et la calibration) dans un fichier privé de l'application, et prévient l'interface à chaque changement. Les réglages survivent donc à un redémarrage du téléphone.

### Tests unitaires
Du code qui vérifie automatiquement que le code fonctionne. Ils se trouvent dans `src/test/` et se lancent avec `./gradlew test`, sans téléphone ni émulateur.

Certains tests doivent tourner sur un vrai Android (émulateur ou téléphone) : les **tests instrumentés**, dans `src/androidTest/`, lancés par `./gradlew connectedDebugAndroidTest`. TapShot s'en sert pour vérifier que les vrais capteurs envoient bien leurs mesures, et qu'ils sont bien libérés quand on arrête de les écouter.

Dans `app` et `data`, certains tests ont besoin d'Android (par exemple pour démarrer `MainActivity`). **Robolectric** simule Android directement sur l'ordinateur, ce qui évite l'émulateur. Il est réglé sur Android 14 (API 34) dans `src/test/resources/robolectric.properties`, car les versions plus récentes demanderaient Java 21 ; un test peut aussi demander Android 10, la plus ancienne version visée. Le détail est dans [`docs/testing.md`](testing.md).

### CI (intégration continue)
À chaque envoi de code sur GitHub, des serveurs de GitHub (**GitHub Actions**) construisent le projet et lancent les tests et les contrôles de qualité. Si quelque chose casse, la PR le signale en rouge, et GitHub refuse de la fusionner dans `main` tant que la CI n'est pas verte. Le résumé du run liste les tests passés et échoués ; les rapports détaillés se téléchargent dans l'artefact `reports`.

### Signaux synthétiques
Pour tester la détection sans téléphone, les tests fabriquent de faux enregistrements de capteurs : un tap est une petite oscillation très brève, la marche des bosses larges et régulières, la frappe au clavier des chocs dans l'autre sens. Ces signaux s'additionnent (`stillNoise(2.seconds) + aTap(at = 500.milliseconds)`) puis sont découpés en mesures toutes les 5 ms (200 par seconde), comme le ferait le vrai téléphone.

### Versions debug et release
Gradle construit deux versions de l'application : **debug**, pour le développement, et **release**, celle qu'on publie. Le dossier `src/debug/` n'existe que dans la première : on y range les outils développeur, comme l'enregistreur de traces, qui ne doivent jamais arriver chez les utilisateurs.

### Traces et rejeu
Une **trace** est un enregistrement de ce que mesurent les capteurs pendant un scénario (trois taps, la marche…), avec le nombre de gestes qu'il contient. Les tests **rejouent** chaque trace dans la détection, comme si le téléphone la vivait à nouveau, et vérifient qu'elle reconnaît exactement les gestes attendus. Les traces vivent dans `domain/src/test/resources/traces/`.

### PR (Pull Request)
Une proposition de modification sur GitHub, vérifiée par la CI avant d'être fusionnée dans la branche principale `main`.

## 2. À quoi servent les dossiers

```
TapShot/
├── .github/
│   ├── workflows/ci.yml       Configuration de la CI GitHub Actions
│   ├── workflows/release.yml  Publication d'une release signée (docs/release.md)
│   ├── release.yml            Réglage des notes de version générées par GitHub
│   └── ci/                    Script d'init Gradle propre à la CI (avertissements Kotlin toujours affichés)
├── app/                       Module « application » : ce qui s'installe sur le téléphone
│   ├── build.gradle.kts       Sa configuration Gradle (identifiant, dépendances)
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml   Carte d'identité de l'application
│       │   ├── kotlin/               Code Kotlin : TapShotApplication, MainActivity et :
│       │   │   ├── ui/                 L'interface Compose, un dossier par écran : home/ (écran principal et réglages),
│       │   │   │                       activation/, calibration/, testzone/ (zone de test), about/ (à propos), navigation/
│       │   │   │                       (le passage d'un écran à l'autre), system/ (ouvrir les réglages d'Android), theme/
│       │   │   ├── service/            Le service d'accessibilité qui prend la capture, et le mode test
│       │   │   ├── tile/               La tuile des réglages rapides
│       │   │   └── di/                 Modules Hilt : l'assemblage de toutes les pièces
│       │   └── res/                  Ressources : textes et pluriels (values/ en anglais, values-fr/ en français), thème de la fenêtre (themes.xml), langues proposées (xml/locales_config.xml), configuration du service (xml/accessibility_service.xml), icône de la tuile (drawable/)
│       ├── debug/                    Version de développement seulement : l'enregistreur de traces des capteurs (icône « TapShot traces ») et le rejeu des traces
│       ├── release/                  Version publiée seulement : les vrais capteurs, sans outil développeur
│       ├── test/                     Tests unitaires du module (Robolectric pour ce qui touche à Android)
│       └── testDebug/, testRelease/  Tests propres à chaque version (outils développeur, et leur absence de la version publiée)
├── architecture-tests/        Tests d'architecture (Konsist) : vérifient que chaque module n'utilise que ce qu'il a le droit d'utiliser
│   └── src/test/
│       ├── kotlin/                   Les règles et leurs tests
│       └── resources/fixtures/       Faux fichiers Kotlin (jamais compilés) qui servent d'exemples pour tester les règles
├── build-logic/               Plugins de convention : réglages Gradle communs à tous les modules
│   └── convention/src/
│       ├── main/kotlin/              Les plugins (Android, JVM, Hilt, Compose, Robolectric, qualité) et ProjectConfig (SDK, version de Java)
│       └── test/kotlin/              Tests qui vérifient que les plugins appliquent les bons réglages
├── config/detekt/detekt.yml   Réglages de detekt (analyse statique)
├── data/                      Module « données » : capteurs, réglages enregistrés, état du téléphone
│   ├── src/main/kotlin/…/sensor/     AndroidSensorStream : écoute l'accéléromètre, le gyroscope et la proximité du téléphone
│   ├── src/main/kotlin/…/device/     État du téléphone : appel en cours, écran verrouillé, écran allumé ou éteint
│   ├── src/main/kotlin/…/settings/   DataStoreSettingsRepository : enregistre les réglages et la calibration (DataStore)
│   ├── src/main/kotlin/…/di/         Modules Hilt : disent quelle classe de data fournir pour chaque interface du domaine
│   ├── src/test/                     Tests unitaires (Robolectric pour le SensorManager)
│   └── src/androidTest/              Tests instrumentés : ils tournent sur un émulateur ou un téléphone (vrais capteurs)
├── domain/                    Module « domaine » : la détection du geste et les règles métier, en Kotlin pur
│   ├── src/main/kotlin/…/model/      Les modèles : SensorSample (une mesure d'un capteur), TapCount, DetectionConfig (tous les seuils), Settings…
│   ├── src/main/kotlin/…/service/    La détection : filtre, taps candidats, séquence, posture, calibration
│   ├── src/main/kotlin/…/gate/       Les garde-fous : appel, poche, à plat, écran verrouillé
│   ├── src/main/kotlin/…/port/       Les interfaces que data et app implémentent (capteurs, réglages, état du téléphone…)
│   ├── src/main/kotlin/…/usecase/    Les cas d'usage, ce que les écrans et le service demandent au domaine
│   ├── src/testFixtures/kotlin/…/fixtures/  Outils de test partagés : signaux synthétiques (un tap, la marche, la frappe au clavier…) et FixedClock
│   └── src/test/                     Tests unitaires du domaine
├── docs/                      Documentation (ce guide, l'architecture, les tests, les décisions)
├── scripts/                   Outils de la CI hors Gradle (rapport des dépréciations, notes de version F-Droid), en Python, avec leurs tests
├── gradle/
│   ├── libs.versions.toml     Version catalog : toutes les bibliothèques et versions
│   └── wrapper/               Fichiers du Gradle Wrapper (ne pas modifier à la main)
├── .editorconfig              Règles de mise en forme partagées par l'éditeur et ktlint
├── build.gradle.kts           Configuration Gradle du projet racine (déclaration des plugins)
├── settings.gradle.kts        Liste des modules, des dépôts de bibliothèques et inclusion de build-logic
├── gradle.properties          Réglages de Gradle (mémoire, cache…)
├── gradlew, gradlew.bat       Scripts du Gradle Wrapper (macOS/Linux et Windows)
├── local.properties           Chemin du SDK Android sur ta machine (non versionné)
├── README.md                  Présentation du projet
├── CLAUDE.md                  Règles et commandes pour Claude Code et les contributeurs
└── SPEC.md                    La spécification du projet
```

Les dossiers `build/` et `.gradle/`, créés automatiquement à la construction, ne sont pas versionnés. On peut les supprimer sans risque.

### Pourquoi trois modules ?
Une analogie avec un restaurant :
- **`domain`, la recette** : elle décrit *quoi* faire (« reconnaître trois chocs brefs au dos du téléphone », « ignorer le geste pendant un appel ») sans savoir dans quelle cuisine elle est préparée. C'est du Kotlin pur, testable très rapidement sur des signaux simulés, et il ne dépend de rien.
- **`data`, la cuisine et le garde-manger** : il sait *comment* aller chercher les ingrédients, c'est-à-dire lire les capteurs du téléphone et enregistrer les réglages.
- **`app`, la salle** : ce que voit l'utilisateur (les écrans, la tuile) et le service qui prend la capture. C'est aussi là que tout est assemblé.

Ces frontières sont vérifiées automatiquement par des **tests d'architecture** écrits avec **Konsist**, une bibliothèque qui lit le code Kotlin comme du texte structuré (fichiers, packages, imports). Si quelqu'un importe par exemple une classe Android dans `domain`, ou une classe de `data` dans un écran de `app`, `./gradlew test` échoue et la CI devient rouge.

Comme la recette ne dépend pas de la cuisine, on peut rejouer des enregistrements de capteurs dans la détection, sans téléphone, pour vérifier qu'elle reconnaît bien le geste.

## 3. Lancer le projet

1. Installer [Android Studio](https://developer.android.com/studio). Il fournit le SDK Android.
2. Ouvrir le dossier du projet dans Android Studio. Il synchronise Gradle tout seul.
3. En ligne de commande, avec un JDK 17 :

```bash
./gradlew test            # lancer les tests
./gradlew quality         # vérifier le format et la qualité (ktlint, detekt, Android Lint)
./gradlew ktlintFormat    # corriger automatiquement la mise en forme
./gradlew assembleDebug   # construire l'APK de développement
```

L'APK produit se trouve dans `app/build/outputs/apk/debug/app-debug.apk`.
