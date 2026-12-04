# Architecture

> Document vivant : il décrit l'état **actuel** du dépôt. Il est mis à jour dans chaque PR qui change un module, une bibliothèque ou un flux.

## 1. Vue d'ensemble

TapShot suit une architecture en couches de type **Clean Architecture**. Le cœur métier (`:domain`) ne connaît aucune technologie : toute la détection du geste y vit, en Kotlin pur, et se teste sans téléphone. Les modules externes (`:data` pour les capteurs et les réglages, `:app` pour l'interface et le service d'accessibilité) dépendent de lui, jamais l'inverse. C'est le principe d'**inversion de dépendances** : le domaine définit des interfaces (les « ports ») et `:data` ou `:app` les implémentent.

```
                ┌──────────────────────────┐
                │          :app            │  UI Compose, ViewModels, service
                │  (application Android)   │  d'accessibilité, tuile, assemblage Hilt
                └──────┬────────────┬──────┘
                       │            │ (uniquement pour le câblage DI)
                       ▼            ▼
┌──────────────────────────┐   ┌──────────────────────────┐
│         :domain          │◄──│          :data           │  SensorManager, DataStore,
│   Kotlin JVM pur :       │   │  (bibliothèque Android)  │  AudioManager, état de l'écran
│   détection, séquence,   │   └──────────────────────────┘
│   calibration, ports     │
└──────────────────────────┘
```

Règles :
- `:domain` ne dépend d'**aucun** autre module ni d'aucune bibliothèque Android.
- `:data` dépend de `:domain` pour implémenter ses ports.
- `:app` dépend de `:domain` (use cases, modèles). Il ne dépend de `:data` que pour que Hilt puisse brancher les implémentations : le code de l'UI n'importe jamais de classe de `:data` en dehors du package `di`.
- Ces règles sont vérifiées par les tests Konsist du module `:architecture-tests` (ADR 0006) :
  - `:domain` (production et tests) n'importe rien de `android.*`, `androidx.*` (dont DataStore et Compose) ni `com.google.android.*`, et, du projet, que ses propres packages `fr.babeuloula.tapshot.domain` ;
  - `fr.babeuloula.tapshot.domain.port` ne déclare que des interfaces ;
  - `:app` (production) n'importe `fr.babeuloula.tapshot.data` que depuis son package `di`.

## 2. Modules

| Module | Type | Package | Rôle |
|---|---|---|---|
| `:app` | Application Android | `fr.babeuloula.tapshot` | `TapShotApplication` (racine Hilt), `MainActivity` (seule activité, Compose d'un bord à l'autre), `ui/theme` (`TapShotTheme`), `ui/home` (accueil provisoire : état du service), `service` (service d'accessibilité, capture d'écran), `di` (assemblage) |
| `:data` | Bibliothèque Android | `fr.babeuloula.tapshot.data` | Implémentations Android des ports : `sensor` (`AndroidSensorStream`), `settings` (`DataStoreSettingsRepository`), `device` (état du téléphone et de l'écran), modules Hilt dans `di` |
| `:domain` | Kotlin JVM | `fr.babeuloula.tapshot.domain` | Modèles (`model`), détection et règles métier ; signaux synthétiques de test (`testFixtures`) |
| `:architecture-tests` | Kotlin JVM (tests seulement) | `fr.babeuloula.tapshot.architecture` | Règles Konsist sur les imports de tous les modules |

## 3. Build

- **Gradle 9.9.3** par le wrapper (somme de contrôle de la distribution vérifiée), configuration en Kotlin DSL, cache de configuration et de build activés, modules construits en parallèle.
- **`build-logic/`** (build inclus, ADR 0001) : plugins de convention. Chaque module applique la sienne et ne déclare que ce qui lui est propre.

| Plugin | Rôle |
|---|---|
| `tapshot.android.application` | AGP application, SDK (`ProjectConfig`), JVM 17, Lint bloquant, qualité, liste blanche des permissions de la release (`checkReleaseManifestPermissions`, ADR 0005) |
| `tapshot.android.library` | AGP bibliothèque, mêmes réglages |
| `tapshot.jvm.library` | Kotlin JVM, tests JUnit Platform, qualité |
| `tapshot.android.hilt` | KSP (une tâche à la fois, ADR 0002) + Hilt et son processeur |
| `tapshot.android.compose` | Compilateur Compose, BOM Compose, aperçus (outillage en debug seulement) |
| `tapshot.android.robolectric` | Robolectric hors ligne, jars Android des API 34 et 29 résolus par Gradle (ADR 0004) |
| `tapshot.quality` | ktlint + detekt + tâche `quality` (appliqué d'office) |

- SDK : `minSdk` 29 (Android 10, SPEC §16), `compileSdk` 37.2 (Android 17 QPR2, dernière stable, exigée par la BOM Compose) et `targetSdk` 37.

## 4. Bibliothèques et versions

Toutes les versions vivent dans `gradle/libs.versions.toml`. Chaque entrée est justifiée ici (SPEC §0.6).

| Bibliothèque | Version | Pourquoi |
|---|---|---|
| Android Gradle Plugin | 9.5.3 | Construction Android ; Kotlin intégré (pas de plugin `kotlin-android`) |
| Kotlin | 2.4.21 | Langage ; 2.5 attend une version de Hilt qui lit ses métadonnées (ADR 0001) |
| KSP | 2.3.15 | Processeur d'annotations de Hilt, plus rapide que kapt |
| Hilt | 2.61 | Injection de dépendances (SPEC §5.6) |
| DataStore Preferences | 1.3.0 | Réglages et calibration (SPEC §6, ADR 0013) |
| AndroidX Test (core, runner, ext-junit) | 1.7.0 / 1.7.0 / 1.3.0 | Contexte de test sous Robolectric, tests instrumentés |
| AndroidX Activity Compose | 1.13.0 | `setContent` et `enableEdgeToEdge` de l'activité unique |
| Compose BOM | 2026.12.00 | Aligne les versions de Compose (UI, Material 3, tests) |
| Compose Material 3 | (BOM) | Composants et thème Material 3 (SPEC §8) |
| Compose UI Test | (BOM) | Tests d'interface Compose sous Robolectric |
| Lifecycle (ViewModel Compose, Runtime Compose) | 2.11.1 | ViewModels et collecte des états liée au cycle de vie |
| Navigation Compose | 2.10.2 | Navigation entre les écrans, routes typées (SPEC §5.4) |
| kotlinx.serialization (core + plugin) | 1.13.0 | Routes de navigation `@Serializable` |
| Hilt Lifecycle ViewModel Compose | 1.4.0 | ViewModels `@HiltViewModel` dans Compose |
| Compose UI Test Manifest | (BOM) | Activité hôte des tests d'un écran seul, debug seulement |
| Robolectric | 4.18.1 | Framework Android simulé sur la JVM pour les tests (ADR 0004) |
| kotlinx-coroutines | 1.11.0 | `Flow` des ports et des use cases, `runTest` dans les tests |
| Turbine | 1.2.1 | Tests des `Flow` (SPEC §11) |
| Konsist | 0.18.1 | Tests d'architecture sur les sources Kotlin (ADR 0006) |
| JUnit 4 | 4.13.2 | Tests des modules Android |
| JUnit (BOM) | 6.1.3 | JUnit Jupiter pour `:domain` et `build-logic`, tests paramétrés (`junit-jupiter-params`) |
| ktlint-gradle / ktlint | 14.2.0 / 1.8.0 | Format du code, bloquant |
| detekt | 1.23.8 | Analyse statique, bloquante ; dernière stable |

## 5. Interface

- **Thème** : `TapShotTheme` (`ui/theme/Theme.kt`) fournit couleurs, typographie et formes à `MaterialTheme`. Couleurs dynamiques (Material You) à partir d'Android 12 ; avant, ou quand elles sont désactivées, palette de repli complète générée par Material Theme Builder (`Color.kt`, provisoire jusqu'au design). Clair ou sombre selon le système.
- **Fenêtre** : `MainActivity` appelle `enableEdgeToEdge()` : l'application se dessine sous les barres système transparentes, les marges (insets) sont appliquées par le `Scaffold`. Le thème de la fenêtre (`Theme.TapShot`) n'est visible qu'avant le premier rendu Compose.
- **Retour prédictif** : `android:enableOnBackInvokedCallback="true"` dans le manifeste (Android 13 à 15 ; actif d'office ensuite).

## 6. Permissions

TapShot ne demande que `android.permission.VIBRATE` (SPEC §13). La tâche `checkReleaseManifestPermissions`, lancée par `quality`, lit le manifeste fusionné de la release et échoue si une autre permission y est demandée, y compris par une bibliothèque (ADR 0005). Les services protégés par `BIND_ACCESSIBILITY_SERVICE` ou `BIND_QUICK_SETTINGS_TILE` ne demandent rien : ces attributs ne réservent leur liaison qu'au système.

| Permission | Origine | Traitement |
|---|---|---|
| `fr.babeuloula.tapshot.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` | `androidx.core` (via Compose) | Retirée (`tools:node="remove"`) : aucun récepteur dynamique non exporté avant Android 13 |

## 7. Domaine

### Modèles (`domain/model`, ADR 0007)

| Modèle | Rôle |
|---|---|
| `SensorSample` | Un échantillon : capteur (`SensorType` : accéléromètre, gyroscope, proximité), horodatage en ns monotones, axes X, Y, Z du téléphone (Z sort de l'écran) |
| `TapCount` | 2 ou 3 taps, 3 par défaut |
| `Sensitivity` | Cran 0 à 4 du curseur ; multiplie le seuil (1,4 → 0,7 : plus sensible = seuil plus bas, ADR 0008) |
| `DetectionConfig` | Tous les paramètres de la détection, valeurs de départ de la SPEC §3 ; `effectiveThreshold` = seuil × sensibilité ; `from(tapCount, sensitivity, calibration)` |
| `CalibrationResult` | Seuil, bruit de fond, intervalle maximal, nombre de taps, date |
| `DeviceState` | Ce que seul Android sait au moment du geste : appel en cours, écran verrouillé |
| `Posture` | Position du téléphone au moment du geste : proximité (ou inconnue), à plat et immobile |
| `GateId` | Garde-fous : appel, poche, à plat, écran de verrouillage |
| `GestureEvent` | `TapCandidate`, `SequenceProgress` (0 = séquence abandonnée), `GestureDetected`, `GestureBlocked(gate)` |
| `Settings` | Réglages enregistrés (SPEC §6) et `detectionConfig()` |

La proximité et la posture (à plat et immobile) se lisent dans le flux des capteurs, par le domaine lui-même ; `:data` ramène la proximité à deux états (proche = 0, loin = 1).

### Services de détection (`domain/service`)

| Service | Rôle |
|---|---|
| `HighPassFilter` | Retire la gravité de l'accéléromètre (coupure 2 Hz, coefficient d'après l'écart réel des horodatages) |
| `TapCandidateDetector` | Repère les chocs qui remplissent les critères d'un tap (SPEC §3.2, ADR 0009) et mesure l'énergie qui les précède |
| `TapSequenceRecognizer` | Reconnaît N taps bien espacés après un moment de calme, puis observe un cooldown (SPEC §3.3, ADR 0010) |
| `GesturePipeline` | Assemble la chaîne : échantillons → détecteur → séquence → garde-fous (ADR 0011) |
| `PostureTracker` | Proximité et position « à plat et immobile », lues dans le flux des capteurs (ADR 0014) |
| `GestureResponse` | Vibration (si activée) puis action (SPEC §3.6) ; aucune réponse en mode test (ADR 0023) |
| `CalibrationCalculator` | Bruit de fond, seuil et `maxGap` à partir du téléphone immobile et de 5 gestes ; `CalibrationOutcome` (ADR 0022) |
| `SignalWindow` | Historique glissant de valeurs horodatées, sans allocation par échantillon |

L'algorithme et ses seuils sont détaillés dans [detection.md](detection.md).

### Garde-fous (`domain/gate`)

`GestureGate` : un garde-fou (`id`, `blocks(GateContext)` ; le contexte réunit `DeviceState` et `Posture`), évalué seulement quand un geste est reconnu. Implémentations : `InCallGate` (appel ou sonnerie), `PocketGate` (proximité couverte ; ne bloque jamais sans capteur), `FlatGate` (posé à plat et immobile), `LockScreenGate` (écran de verrouillage), réunies par `allGates()`. `GateKeeper` évalue, dans l'ordre de `GateId`, ceux activés dans les réglages, avec l'état du téléphone du moment.

### Ports (`domain/port`)

Des interfaces seulement (règle Konsist, ADR 0006), implémentées par `:data` ou `:app`.

| Port | Rôle | Implémentation |
|---|---|---|
| `ServiceStatusRepository` | État du service d'accessibilité : désactivé, arrêté, actif | `AndroidServiceStatusRepository` (`:app`) |
| `SensorStream` | Échantillons des capteurs, écoutés pendant la collecte seulement ; capteurs présents | `AndroidSensorStream` (`:data`) en release ; `SwitchableSensorStream` (`:app` debug, rejeu de traces) en debug |
| `DeviceStateProvider` | Appel en cours, écran verrouillé | `AndroidDeviceStateProvider` (`:data`) |
| `ScreenStateMonitor` | Écran allumé ou éteint | `AndroidScreenStateMonitor` (`:data`) |
| `SettingsRepository` | Réglages enregistrés, lus et modifiés | `DataStoreSettingsRepository` (`:data`) |
| `GestureAction` | Action du geste (capture d'écran) | `ScreenshotAction` (`:app`) |
| `HapticFeedback` | Vibration du geste reconnu | `AndroidHapticFeedback` (`:data`) |
| `TestMode` | Mode test : le geste reconnu n'a pas de réponse tant qu'un écran l'occupe (ADR 0023) | `InMemoryTestMode` (`:app`) |
| `BatteryOptimizationStatus` | TapShot exclu ou non de l'optimisation de la batterie (ADR 0021) | `AndroidBatteryOptimizationStatus` (`:data`) |

### Use cases (`domain/usecase`)

| Use case | Rôle |
|---|---|
| `CompleteOnboarding` | Note que l'activation a abouti une fois (`onboarding_done`) |
| `ObserveTileState`, `ToggleEnabled` | État de la tuile des réglages rapides (service puis interrupteur général) et bascule du geste (ADR 0025) |
| `UnavailableGates` | Garde-fous indisponibles faute d'un capteur requis (`GestureGate.requiredSensors`), pour les réglages |
| `HoldTestMode` | Occupe le mode test le temps d'une coroutine, le rend à son annulation (ADR 0023) |
| `TryGesture` | Détection de la zone de test avec les réglages et garde-fous actuels, sans réponse ; signal Z filtré sur demande (ADR 0024) |
| `RunCalibration` | Les trois étapes de la calibration, un flux chacune : bruit de fond, gestes comptés en direct, vérification en 3 essais (ADR 0023) |
| `IsExemptFromBatteryOptimization` | Dit si TapShot est exclu de l'optimisation de la batterie, lu à l'instant (ADR 0021) |
| `ObserveServiceState`, `RefreshServiceState` | État du service d'accessibilité, relu au retour dans l'application (ADR 0019) |
| `ObserveSettings`, `SetEnabled`, `SetTapCount`, `SetSensitivity`, `SetHapticEnabled`, `SetGateEnabled`, `SaveCalibration` | Lecture et modification des réglages (SPEC §6) |
| `RunGestureDetection` | Écoute les capteurs tant que le geste est activé et l'écran allumé, relance la détection à chaque changement de réglage, répond au geste ; renvoie tous les événements (ADR 0011) |

### Signaux synthétiques (`domain/src/testFixtures`)

Des signaux fonctions du temps qui s'additionnent (`stillNoise(2.seconds) + aTap(at = 500.milliseconds)`) puis s'échantillonnent à 200 Hz comme `SensorManager`, gravité comprise (`Gravity.IN_HAND`, `Gravity.FLAT`) : tap au dos ou côté écran (oscillation amortie de 50 Hz, premier pic 5 ms après le choc), bruit d'un téléphone immobile, marche (impacts larges, rotation), frappe au clavier, geste complet (`aGesture`). Ils sont partagés avec les tests de `:data` et `:app`.

## 8. Données (`:data`)

### Capteurs (`data/sensor`, ADR 0012)

`AndroidSensorStream` implémente `SensorStream` sur `SensorManager` : un `callbackFlow` qui enregistre l'accéléromètre, le gyroscope et la proximité présents (période de 5 000 µs, soit 200 Hz, sans traitement par lots) sur un `HandlerThread` dédié, et les désenregistre dans `awaitClose`. Tampon de 512 échantillons, les plus anciens perdus si la détection prend du retard. `sensorSampleOf` traduit chaque événement en `SensorSample` (proximité : proche si la distance est sous la portée maximale).

### Réglages (`data/settings`, ADR 0013)

`DataStoreSettingsRepository` implémente `SettingsRepository` sur un DataStore Preferences (`settings.preferences_pb`), avec les clés et défauts de la SPEC §6. La calibration est rangée en cinq clés `calibration_*` écrites ensemble ; elle n'existe que si elles sont toutes là et cohérentes. Une valeur illisible retombe sur le défaut.

### État du téléphone (`data/device`, ADR 0014)

`AndroidDeviceStateProvider` lit l'appel en cours dans `AudioManager.mode` (sonnerie, appel, VoIP…) et l'écran de verrouillage dans `KeyguardManager`, sans permission. `AndroidBatteryOptimizationStatus` lit `PowerManager.isIgnoringBatteryOptimizations` pour le paquet de l'application, sans permission. `AndroidScreenStateMonitor` émet `PowerManager.isInteractive` puis suit `SCREEN_ON` / `SCREEN_OFF` par un récepteur dynamique, non exporté, enregistré le temps de la collecte.

Câblage Hilt : `data/di/DeviceModule`, `data/di/SettingsModule` (DataStore unique), `data/di/SensorModule` lie `SensorStream` à `AndroidSensorStream` et fournit le `SensorManager`.

## 9. Outils développeur (debug seulement)

`app/src/debug` contient l'enregistreur de traces (SPEC §10, ADR 0015) : `TraceRecorderActivity`, avec sa propre icône « TapShot traces », enregistre les capteurs pendant un scénario et range un CSV étiqueté dans `files/traces`, partagé par un `FileProvider` propre au debug. Le format des traces vient des fixtures de test du domaine (`debugImplementation(testFixtures(project(":domain")))`). Elle peut aussi **rejouer** une trace rangée dans la détection : `SwitchableSensorStream`, la source des capteurs de la version debug, passe des vrais capteurs à `ReplaySensorStream` (fixtures), au rythme de la trace (ADR 0016). Rien de tout cela n'est dans la release : les tests de `src/testRelease` le vérifient pour les classes de l'app.

## 10. Service d'accessibilité (`:app`, package `service`, ADR 0018)

```
Android ──lie──► TapShotAccessibilityService ──relaie──► GestureDetectionSession
                        │ (GlobalActionPerformer)              │ collecte RunGestureDetection()
                        ▼                                      ▼
               AccessibilityConnection ◄──── ScreenshotAction ◄── GestureResponse (vibration puis action)
```

- `TapShotAccessibilityService` : configuration bridée (`res/xml/accessibility_service.xml` : pas de lecture de l'écran, aucun type d'événement), protégé par `BIND_ACCESSIBILITY_SERVICE`. Il relaie sa connexion et sa fin à `GestureDetectionSession`.
- `GestureDetectionSession` : attache le service à `AccessibilityConnection` et collecte la détection dans un scope propre, annulé à la fin du service.
- `ScreenshotAction` : `GLOBAL_ACTION_TAKE_SCREENSHOT` par le service connecté ; un échec est journalisé.
- `di/DetectionModule` : construit `GateKeeper` (tous les garde-fous), `GestureResponse` et `RunGestureDetection` à partir des ports.

### État du service (ADR 0019)

`AndroidServiceStatusRepository` combine ce que publie le service (`AccessibilityConnection.attached`) et la liste des services activés (`Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES`, relue à chaque changement et à chaque `refresh()`) : `RUNNING` si le service est connecté, `STOPPED` s'il est activé sans tourner (tué par le système), `DISABLED` sinon. L'accueil le relit à chaque retour au premier plan.

## 11. Interface

Une seule activité, `MainActivity` (`@AndroidEntryPoint`). Chaque écran vit dans `ui/<écran>` : un `XxxScreen` sans état (aperçus, tests UI), un `XxxViewModel` (`@HiltViewModel`) qui ne connaît que des use cases (fournis par `di/DomainModule`, `di/SettingsUseCasesModule` et `di/TrialModule`) et expose un `XxxUiState` immuable, et un `XxxRoute` qui les relie (SPEC §5.4). Navigation Compose à routes typées (`ui/navigation`, ADR 0020) : `HomeDestination`, `ActivationDestination`, `CalibrationDestination`, `TestZoneDestination`. `AppViewModel` choisit le premier écran une seule fois : l'activation tant qu'elle n'a jamais abouti et que le service ne tourne pas, sinon l'accueil. L'activation (`ui/activation`) ouvre les réglages d'accessibilité (à partir d'Android 13, elle guide d'abord vers « Autoriser les paramètres restreints » depuis la fiche de l'app, `ACTION_APPLICATION_DETAILS_SETTINGS`) puis, dès que le service tourne, cède la place à l'accueil, sauf si TapShot est encore soumis à l'optimisation de la batterie : une étape facultative propose alors de l'en exclure (`ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS`, sans permission, ADR 0021) ; l'écran principal (`ui/home`) affiche l'état du geste (actif, en pause, service arrêté ou désactivé avec le lien vers l'activation), l'interrupteur général, le choix 2 / 3 taps, le curseur de sensibilité, la vibration, les quatre garde-fous activables (indisponibles sans leur capteur), l'état de la calibration et les boutons vers la calibration et la zone de test. La calibration (`ui/calibration`) enchaîne les étapes de `RunCalibration` et met le service en mode test tant qu'elle est au premier plan (ADR 0023). « À propos et confidentialité » (`ui/about`) donne la version, la licence, le lien vers le code source, les rappels de confidentialité, chaque permission et pourquoi, le choix de langue (Android 13+) et, en debug, les outils développeur. La zone de test (`ui/testzone`) fait tourner `TryGesture` et montre taps, progression, geste reconnu ou garde-fou bloquant, et le signal Z en debug (`DeveloperOptions`, ADR 0024).

## Version et publication (ADR 0026)

`versionName` vient du dernier tag `vX.Y.Z` et `versionCode` du nombre de commits (`AppVersion`, `build-logic`), lus par `app/build.gradle.kts` au moment du build. La release est signée seulement quand `keystore.properties` existe (machine de Jérémy, ou workflow **Release** qui le recrée depuis les secrets) ; la CI construit une release minifiée non signée. Le workflow **Release** publie l'APK signé sur GitHub après avoir vérifié la CI de `main`, la signature et la permission unique ; la procédure complète est dans [`release.md`](release.md).
