# CLAUDE.md — TapShot

> **À maintenir à jour.** Toute PR qui change une commande, une convention, la structure des modules ou le processus de travail met à jour ce fichier dans la même PR.

Application Android (Kotlin + Jetpack Compose) qui prend une capture d'écran quand on tape 2 ou 3 fois au dos du téléphone. Détection par accéléromètre et gyroscope, capture par un service d'accessibilité bridé, aucune permission réseau.

## Sources de vérité
- `SPEC.md` : la spécification complète, copie de la page Notion « Spécification ». **Elle fait foi**, en particulier le §0 (règles non négociables) et le §16 (points tranchés par Jérémy).
- `docs/architecture.md` : les modules, le sens des dépendances, les versions et la justification de chaque bibliothèque.
- `docs/beginners-guide.md` : le guide pour les néophytes (Kotlin, Gradle, Android, rôle de chaque dossier).
- `docs/testing.md` : la stratégie de tests, les outils par module et les commandes.
- `docs/detection.md` : l'algorithme de détection et ses seuils actuels, avec l'historique de leurs ajustements.
- `docs/decisions/` : les ADR. Toute décision structurante absente de la spec y est écrite au lieu d'être improvisée en silence ; tout ajustement d'un seuil de détection aussi (SPEC §0.8).
- `README.md` : présentation, installation, activation, permissions et pourquoi.

## Règles permanentes (résumé du SPEC §0)
- Le code est en anglais. Les commentaires et la KDoc sont en français.
- Aucune chaîne en dur dans l'UI : `values/strings.xml` en anglais, `values-fr/` en français. `MissingTranslation` est une erreur.
- `:domain` est du Kotlin JVM pur : ni Android, ni Compose, ni DataStore. Toute la logique de détection y vit. Les dépendances vont toujours **vers** `:domain`.
- Permissions : seulement `VIBRATE` (plus les permissions de liaison des services). Jamais `INTERNET`, `POST_NOTIFICATIONS`, `READ_PHONE_STATE`, `FOREGROUND_SERVICE`, `RECEIVE_BOOT_COMPLETED`, `WAKE_LOCK`.
- Le service d'accessibilité ne lit jamais l'écran et n'écoute aucun événement.
- Principes SOLID et KISS, injection par constructeur (Hilt + KSP), aucun singleton statique. `Clock` et dispatchers toujours injectés.
- Chaque ticket est livré avec ses tests. Rien n'est terminé sans tests verts, en local comme en CI.
- Aucune nouvelle bibliothèque sans une justification d'une ligne dans `docs/architecture.md`.
- Versions : vérifier les dernières versions stables sur les sources officielles (Google Maven, Maven Central, services.gradle.org), pas de mémoire.

## Commandes
Prérequis : JDK 17 et le SDK Android (`local.properties` contient `sdk.dir`, ce fichier n'est pas commité).

```bash
# En local sur la machine de Jérémy : le JBR d'Android Studio est trop récent, on force le JDK 17
export JAVA_HOME=/opt/homebrew/opt/openjdk@17

./gradlew test            # tests unitaires de tous les modules + tests des conventions build-logic
./gradlew quality         # ktlint + detekt + Android Lint sur tous les modules + liste blanche des permissions de la release (bloquant)
./gradlew ktlintFormat    # corrige automatiquement la mise en forme
./gradlew assembleDebug   # APK debug dans app/build/outputs/apk/debug/
./gradlew test quality assembleDebug   # ce que doit faire passer chaque commit
./gradlew test quality assembleDebug assembleRelease   # ce que lance le job obligatoire de la CI (release non signé, minifié par R8)
./gradlew connectedDebugAndroidTest   # tests instrumentés (src/androidTest), émulateur démarré ; second job de la CI
~/Library/Android/sdk/emulator/emulator -avd Medium_Phone_API_37.0 &   # émulateur sur la machine de Jérémy (Medium_Phone_API_29 pour Android 10)
python3 -m unittest discover -s scripts   # tests des scripts de la CI, lancés aussi par la CI
```

## Structure
- `:app` : UI, navigation, assemblage DI (modules Hilt dans le package `di`), service d'accessibilité, tuile, point d'entrée Android (`fr.babeuloula.tapshot`). `TapShotApplication` (`@HiltAndroidApp`) et `MainActivity`, seule activité : `enableEdgeToEdge()` puis `setContent { TapShotTheme { TapShotApp() } }` ; retour prédictif déclaré dans le manifeste (`enableOnBackInvokedCallback`). Le thème Material 3 vit dans `ui/theme` (`TapShotTheme`) : couleurs dynamiques à partir d'Android 12, palette de repli (`LightColorScheme`, `DarkColorScheme`, provisoire jusqu'au design) avant et quand elles sont désactivées, clair ou sombre selon le système ; typographie et formes Material 3 par défaut. Les écrans lisent couleurs, typo et formes via `MaterialTheme`, jamais en dur. Thème de la fenêtre : `Theme.TapShot` (`res/values/themes.xml`, DayNight sans barre d'action).
- `:data` : implémentations Android des ports du domaine : capteurs, DataStore, état de l'appareil et de l'écran (`fr.babeuloula.tapshot.data`). Ses modules Hilt vivent dans `data/di` (`SensorModule` : `SensorStream` → `AndroidSensorStream`, `SensorManager` du contexte ; `SettingsModule` : `SettingsRepository` → `DataStoreSettingsRepository`, DataStore unique `settings.preferences_pb` ; `DeviceModule` : `DeviceStateProvider` et `ScreenStateMonitor`, `AudioManager`, `KeyguardManager`, `PowerManager`). Capteurs dans `sensor` : `AndroidSensorStream` (`callbackFlow`, 5 000 µs, `HandlerThread` dédié, tampon de 512 en `DROP_OLDEST`, désenregistrement dans `awaitClose`, `availableSensors()`), `sensorSampleOf` (événement → `SensorSample`, proximité ramenée à proche/loin), ADR 0012. Réglages dans `settings` : `DataStoreSettingsRepository` (clés de la SPEC §6, calibration en clés `calibration_*`, lecture tolérante qui retombe sur les défauts, ADR 0013). État du téléphone dans `device` : `AndroidDeviceStateProvider` (appel par `AudioManager.mode`, verrouillage par `KeyguardManager`), `AndroidScreenStateMonitor` (`isInteractive` puis `SCREEN_ON`/`SCREEN_OFF`, récepteur non exporté le temps de la collecte), ADR 0014.
- `:domain` : Kotlin JVM pur (`fr.babeuloula.tapshot.domain`) : modèles, détection, séquence, calibration, garde-fous, ports, use cases. Modèles dans `model` (ADR 0007) : `SensorSample` (horodatage `Long` en ns monotones, axes du téléphone, Z vers l'utilisateur ; proximité ramenée à `PROXIMITY_NEAR`/`PROXIMITY_FAR`), `TapCount`, `Sensitivity` (cran 0 à 4, cran haut = seuil bas, ADR 0008), `DetectionConfig` (tous les seuils, valeurs de départ de la SPEC §3, `from(tapCount, sensitivity, calibration)`), `CalibrationResult`, `DeviceState` (appel, verrouillage), `Posture` (proximité, à plat), `GateId`, `GestureEvent`, `Settings`. Durées en `kotlin.time.Duration`, date de calibration en `Instant`. Services purs dans `service` : `HighPassFilter` (gravité retirée, coupure 2 Hz, coefficient recalculé sur l'écart réel des horodatages), `TapCandidateDetector` (critères du §3.2, réfractaire après tout choc au seuil, dégradé sans gyroscope, énergie des 300 ms précédentes dans `DetectedTap.precedingEnergy`, ADR 0009), `SignalWindow` (historique glissant sans allocation), `TapSequenceRecognizer` (N taps de pic à pic dans `[minGap, maxGap]`, calme avant le premier tap, geste aussitôt au N-ième puis cooldown muet, abandon signalé par `SequenceProgress(0)` via `onTime`, qui laisse au tap le temps d'être confirmé, ADR 0010), `GesturePipeline` (échantillons → détecteur → séquence → garde-fous, repart de zéro à chaque collecte), `GestureResponse` (vibration si activée puis action), `PostureTracker` (proximité, à plat et immobile : gravité lente sur Z et médiane de la rotation sur une seconde, ADR 0014). Garde-fous dans `gate` : interface `GestureGate` (`blocks(GateContext)`, contexte = `DeviceState` + `Posture`), `GateKeeper` (évalue au moment du geste, dans l'ordre de `GateId`, ceux activés). Ports dans `port`, uniquement des interfaces (règle Konsist) : `SensorStream`, `DeviceStateProvider`, `ScreenStateMonitor`, `SettingsRepository`, `GestureAction`, `HapticFeedback`. Use cases dans `usecase` (`operator fun invoke`) : `ObserveSettings`, `SetEnabled`, `SetTapCount`, `SetSensitivity`, `SetHapticEnabled`, `SetGateEnabled`, `SaveCalibration` (`SettingsUseCases.kt`), `RunGestureDetection` (écoute seulement si activé et écran allumé, `combine` + `flatMapLatest`, détection sur un dispatcher injecté, ADR 0011). L'algorithme et ses seuils sont décrits dans `docs/detection.md`. Fixtures partagées dans `src/testFixtures` (package `fixtures`) : signaux synthétiques additifs (`Signal`, `aTap(at, amplitude, side)`, `stillNoise`, `walking`, `screenTyping`, `aGesture`, `Gravity`), échantillonnés à 200 Hz par `samples()`, et `FixedClock`, plus les fakes des ports, eux-mêmes testés : `FakeSensorStream` (`send`, `isListening`), `FakeScreenStateMonitor`, `FakeSettingsRepository`, `FakeDeviceStateProvider` (`reads`), `RecordingHapticFeedback` et `RecordingGestureAction` (journal commun `FeedbackLog`), `FakeGestureGate`.
- `:architecture-tests` : tests d'architecture Konsist seulement (ADR 0006). `:domain` (production et tests) n'importe ni `android.*`, ni `androidx.*`, ni `com.google.android.*`, ni rien du projet hors `…domain` ; `…domain.port` ne déclare que des interfaces ; `:app` n'importe `…data` que depuis son package `di`. Chaque règle est testée sur des fixtures (`src/test/resources/fixtures`, jamais compilées). Un nouveau module ou une nouvelle règle de dépendance s'ajoute ici, et ses sources dans les entrées de la tâche `test` du module.
- `build-logic/` (build inclus) : plugins de convention `tapshot.android.application`, `tapshot.android.library`, `tapshot.jvm.library`, `tapshot.android.hilt` (KSP + Hilt), `tapshot.android.compose` (compilateur Compose + BOM, outillage des aperçus en debug seulement) et `tapshot.android.robolectric` (Robolectric hors ligne, jars des API 34 et 29, ADR 0004), ces trois derniers à appliquer après une convention Android, et `tapshot.quality` (ktlint + detekt + tâche `quality`), appliqué d'office par les trois conventions de module (ADR 0001). Les valeurs partagées (SDK, JVM) sont dans `ProjectConfig` : `compileSdk` 37.2 (`COMPILE_SDK_MINOR`, exigé par la BOM Compose), `targetSdk` 37, `minSdk` 29. KSP s'applique par `applyKsp()` : ses tâches passent une à une et hors du cache de build (ADR 0002). Un module applique sa convention et ne déclare que ce qui lui est propre (namespace, dépendances).
- Permissions : `checkReleaseManifestPermissions` (convention `tapshot.android.application`, `CheckManifestPermissionsTask` de `build-logic`) lit le manifeste fusionné de la release et échoue sur toute permission demandée hors de `ProjectConfig.ALLOWED_PERMISSIONS` (VIBRATE seule) ; `quality` en dépend (ADR 0005). La permission `DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` de `androidx.core` est retirée par `tools:node="remove"` dans le manifeste. Rapport : `app/build/reports/permissions/release.txt`.
- i18n : `values/` (anglais) et `values-fr/`, un fichier par type (`strings.xml`, `plurals.xml`). Un nombre et un mot ne se collent jamais : pluriels par `getQuantityString` / `pluralStringResource`. La langue de l'app se choisit dans le réglage de langue par application d'Android 13+ (`res/xml/locales_config.xml`, `android:localeConfig` du manifeste). Une nouvelle langue `values-xx` s'ajoute aussi dans `locales_config.xml` ; `LocalizationTest` vérifie la parité des clés et la déclaration des langues, en plus de `MissingTranslation` d'Android Lint.
- Qualité : style ktlint `ktlint_official` (`.editorconfig`), règles detekt ajustées et justifiées dans `config/detekt/detekt.yml` (dont la KDoc obligatoire sur l'API publique, `UndocumentedPublic*`), Android Lint avec `MissingTranslation` en erreur.
- Versions : `gradle/libs.versions.toml`, sans aucune version en dur ailleurs. Kotlin reste en 2.4.x tant que Hilt ne lit pas les métadonnées 2.5 (ADR 0001).
- CI : `.github/workflows/ci.yml` (ADR 0003), un seul job « Quality, unit tests and debug build » : tests des scripts Python, puis `./gradlew test quality assembleDebug assembleRelease --continue` ; cache Gradle écrit par `main` seulement ; résumé JUnit et artefact `reports` (journal, rapports de tests, ktlint, detekt, Lint) gardé 7 jours. Les dépréciations ne bloquent pas : `scripts/deprecation_report.py` (compilation Kotlin hors cache par `.github/ci/kotlin-warnings.init.gradle.kts`) les relève en avertissements et en un commentaire de PR mis à jour à chaque push. Un second job, « Instrumented tests (emulator) » et « Instrumented tests (Android 10 emulator) », lance `connectedDebugAndroidTest` sur émulateur API 34 et API 29 ; il n'est pas exigé par le ruleset mais une PR n'est mergée que s'il est vert. Le premier job est un check obligatoire du ruleset « main: CI required » de `main` (pas de suppression ni de force push, contournement admin possible) : le renommer impose de mettre à jour le ruleset.
- `scripts/` : outils de la CI hors Gradle, en Python de la bibliothèque standard, chacun avec ses tests (`test_*.py`) : `deprecation_report.py`.

## Tests
- `:domain` et `:architecture-tests` : JUnit Jupiter (JUnit 6). Les fonctions `suspend` se testent dans `runTest` (kotlinx-coroutines-test), les `Flow` avec Turbine (`test { awaitItem() }`) ; une collecte de fond se lance par `backgroundScope.launch(UnconfinedTestDispatcher(testScheduler))`, sinon elle ne démarre pas.
- Données de test de la détection : les signaux synthétiques de `:domain` (`testFixtures`) plutôt que des échantillons écrits à la main ; un nouveau builder ou fake est lui-même testé (`domain/src/test/.../fixtures`).
- Modules Android (`:app`, `:data`) : JUnit 4.
- Tests qui ont besoin d'Android : Robolectric (convention `tapshot.android.robolectric`, `robolectric.properties` à `sdk=34` dans chaque module, ADR 0004). Android 10 : `@Config(sdk = [Build.VERSION_CODES.Q])`, ou la version passée en paramètre (`TapShotTheme(sdkInt = …)`).
- Tests Compose : `androidx.compose.ui.test.junit4.v2.createAndroidComposeRule<MainActivity>()` (les API v1 sont dépréciées). Pour lire des valeurs de thème, composer dans `Robolectric.buildActivity(ComponentActivity::class.java)` (exemple : `TapShotThemeTest`).
- Tests instrumentés (`src/androidTest`) : `AndroidJUnit4`, noms en lowerCamelCase sans espaces (le DEX n'accepte les espaces qu'à partir de l'API 30, au-dessus de notre `minSdk` 29). L'état réel d'un service système se lit par `uiAutomation.executeShellCommand("dumpsys …")` (exemple : `AndroidSensorStreamInstrumentedTest`).
- Aperçus : chaque composable d'écran a un aperçu privé `@PreviewLightDark` sur `TapShotTheme(dynamicColor = false)`.
- Les noms des tests sont en anglais et décrivent le comportement, par exemple `` `ignores a tap that comes before the minimum gap` ``.

## Processus de travail
1. On travaille un ticket (TS-N) à la fois, dans l'ordre du kanban. Chaque ticket a sa branche `ts-N-description` et sa PR vers `main`.
2. Avant de commiter, `./gradlew test quality assembleDebug` doit passer.
3. Les commits suivent Conventional Commits et citent le ticket, par exemple `feat(core): add multi-module skeleton (TS-1)`. Aucune mention d'un outil d'IA, ni co-auteur, ni pied de page, dans les commits, PR et documents.
4. Chaque PR est assignée à `babeuloula` et porte :
   - un label `epic: N-nom` ;
   - un ou plusieurs labels `area: build|ci|quality|app|data|domain|i18n|testing` ;
   - un label de type : `enhancement`, `bug`, `documentation` ou `accessibility`.
5. **La CI est maintenue au fil du projet.** Tout nouveau check est ajouté à `.github/workflows/ci.yml` dans la même PR. Une PR n'est prête que si tous ses jobs CI sont verts, tests instrumentés compris ; elle est alors mergée en **merge commit** (décision de Jérémy : pas de validation intermédiaire pendant l'alpha).
6. **La documentation est maintenue au fil du projet.** On met à jour `CLAUDE.md`, `docs/architecture.md`, `docs/beginners-guide.md` et `docs/testing.md` dès qu'un module, un dossier, un outil ou une commande change.
7. **Suivi Notion** : les tickets vivent dans le kanban Notion « Tickets de développement » (page TapShot). Le `Ticket ID` Notion (TS-N) fait foi pour la numérotation. Le statut avance au fil du travail : « En cours » quand on commence, « En revue » à l'ouverture de la PR (critères d'acceptation cochés), « Terminé » une fois la PR mergée.
8. Ne rien faire qui dépasse le périmètre du ticket et de l'epic en cours.

## État d'avancement
- Epic 1 « Squelette & outillage » : TS-1 mergé (PR #1), TS-2 mergé (PR #2), TS-3 mergé (PR #3), TS-4 mergé (PR #4), TS-5 mergé (PR #5), TS-6 mergé (PR #6). Epic 1 terminé.
- Epic 2 « Détection » : TS-7 mergé (PR #7), TS-8 mergé (PR #8), TS-9 mergé (PR #9), TS-10 mergé (PR #10). Epic 2 terminé.
- Epic 3 « Capteurs & données » : TS-11 mergé (PR #11), TS-12 mergé (PR #12), TS-13 en cours.
