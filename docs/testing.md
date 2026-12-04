# Tests

> Document vivant : il décrit les tests **actuels** du dépôt et leur écart avec la SPEC §11. Il est mis à jour dans chaque PR qui ajoute un type de test, un outil ou une commande.

## 1. Principes

- **Chaque ticket est livré avec ses tests.** Rien n'est terminé sans tests verts, en local comme en CI.
- **Sur la JVM d'abord** : les tests unitaires tournent sans émulateur, y compris ceux qui ont besoin d'Android (Robolectric, ADR 0004). Seuls les vrais services d'Android (capteurs, écran) passent par des tests instrumentés (`src/androidTest`, émulateur ou appareil), lancés par le second job de la CI sur l'API 34 et Android 10.
- **Tests instrumentés** : noms en lowerCamelCase sans espaces (le DEX n'accepte les espaces qu'à partir de l'API 30). L'état réel d'un service système se lit par `dumpsys` (`uiAutomation.executeShellCommand`).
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
./gradlew :domain:test --tests '*TraceReplayTest'   # rejeu des traces ; rapport dans domain/build/reports/trace-replay.md
./gradlew :domain:generateSyntheticTraces        # régénère les traces synthétiques versionnées
./gradlew :app:testDebugUnitTest                 # tests de :app (variante debug)
./gradlew :app:testDebugUnitTest --tests '*MainActivityTest'   # une classe
./gradlew :app:testReleaseUnitTest               # tests de src/testRelease seulement (absence des outils développeur)
python3 -m unittest discover -s scripts           # tests des scripts de la CI (Python, bibliothèque standard)
```

```bash
# Tests instrumentés : un émulateur (ou un appareil) doit être démarré et visible par `adb devices`
~/Library/Android/sdk/emulator/emulator -avd Medium_Phone_API_37.0 &   # sur la machine de Jérémy (Medium_Phone_API_29 : Android 10)
./gradlew connectedDebugAndroidTest              # tous les modules
./gradlew :data:connectedDebugAndroidTest        # un seul module
```

Rapports : `<module>/build/reports/tests/<tâche>/index.html` (HTML lisible) et `<module>/build/test-results/` (XML JUnit). En CI, le résumé JUnit s'affiche dans le run et l'artefact `reports` (7 jours) contient le journal du build et tous les rapports (tests, ktlint, detekt, Lint).

## 3. Outils par module

| Module | Outils |
|---|---|
| `:domain` | JUnit Jupiter (JUnit 6), tests paramétrés (`@ParameterizedTest`), kotlinx-coroutines-test (`runTest`), Turbine (`Flow`) |
| `:architecture-tests` | JUnit Jupiter + Konsist (lecture des sources de tous les modules, fixtures jamais compilées) |
| `:data` | JUnit 4, Robolectric (`ShadowSensorManager`), AndroidX Test ; tests instrumentés (`src/androidTest`, `AndroidJUnit4`) |
| `:app` | JUnit 4, Robolectric (API 34 par défaut, API 29 par `@Config(sdk = [Build.VERSION_CODES.Q])`), Compose UI Test (`createAndroidComposeRule` v2) |
| `scripts/` | `unittest` de Python (bibliothèque standard), fichiers `test_*.py` |
| `build-logic` | JUnit Jupiter + `ProjectBuilder` de Gradle (un projet de test par convention, catalogue `libs` simulé par `FakeVersionCatalogs`) |

## 4. Données de test

La détection se teste sur des **signaux synthétiques** (`domain/src/testFixtures`, SPEC §10 niveau 1) plutôt que sur des échantillons écrits à la main :

```kotlin
val samples = aGesture(count = 3, gap = 300.milliseconds).samples()          // 3 taps au dos, téléphone en main
val table = (stillNoise(2.seconds) + aTap(at = 1.seconds)).samples(gravity = Gravity.FLAT)
val typing = screenTyping(3.seconds).samples(withGyroscope = false)
```

`FixedClock` remplace l'horloge système. Les ports ont des fakes dans les mêmes fixtures (`FakeSensorStream`, `FakeSettingsRepository`…), eux-mêmes testés.

Un `Flow` se teste avec Turbine (`flow.test { awaitItem() }`). Une collecte qui doit tourner en fond pendant le test se lance par `backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { flow.collect {} }` : sur le dispatcher par défaut de `runTest`, elle ne démarrerait pas avant la fin du test, et les assertions passeraient à vide. Ces fixtures sont partagées avec `:data` et `:app` par `testImplementation(testFixtures(project(":domain")))`.

## 5. Ce qui est testé aujourd'hui

- **Conventions Gradle** (`build-logic`) : SDK et JVM appliqués, KSP sans kapt et une tâche à la fois, ktlint et detekt bloquants et appliqués d'office, Lint bloquant avec `MissingTranslation` en erreur.
- **Permissions** (`ManifestPermissionsTest`, `build-logic`) : lecture des `uses-permission` (et `-sdk-23`) d'un manifeste fusionné, protections de services ignorées, tâche qui échoue en nommant chaque permission en trop et qui passe avec la vibration seule ; la convention application branche la vérification sur `quality`. Sur le vrai build, `./gradlew :app:checkReleaseManifestPermissions` vérifie le manifeste fusionné de la release (ajouter `INTERNET` le fait échouer).
- **Architecture** (`:architecture-tests`, ADR 0006) : `ModuleDependencyTest` applique les règles au vrai code (domaine sans Android ni modules extérieurs, `:data` importé par `:app` seulement depuis `di`) et vérifie que chaque module scanné n'est pas vide ; `ArchitectureRulesTest` prouve que chaque règle détecte ses violations sur des fixtures. Importer `android.util.Log` dans le domaine fait échouer `./gradlew test`.
- **Modèles du domaine** : valeurs de départ de `DetectionConfig` (SPEC §3), seuil × sensibilité, bornes de l'intervalle maximal, calibration reprise entière pour le même nombre de taps et sans son rythme pour l'autre ; sens du curseur de sensibilité ; réglages par défaut.
- **Signaux synthétiques** (`SignalTest`, `SignalsTest`) : 200 Hz, accéléromètre et gyroscope entrelacés, gravité, sans gyroscope, union des intervalles, reproductibilité ; forme d'un tap (pic à +5 ms, sens selon le côté, amorti, dominant sur Z), écart-type du bruit, marche à impacts larges, frappe au clavier côté écran, geste complet.
- **Filtre passe-haut** : gravité retirée, départ à zéro, changement d'orientation oublié, tap transmis avec peu de perte, horodatages répétés ou en retard, remise à zéro.
- **Détecteur de taps candidats** (SPEC §3.2) : un tap net = 1 candidat à son pic, quelle que soit sa phase d'échantillonnage ; deux taps à 200 ms = 2 ; marche = 0 ; tap côté écran et ses rebonds = 0 ; frappe au clavier = 0 ; rebond dans les 80 ms = 1 seul ; gyroscope agité = 0 ; choc trop faible = 0, rattrapé par une sensibilité plus haute ; choc réparti sur tous les axes = 0 ; sans gyroscope = 1 ; capteurs à 100 Hz = 1 ; énergie avant le choc faible au repos, forte en mouvement.
- **Séquence** (`TapSequenceRecognizer`, pour N = 2 et N = 3) : séquence valide reconnue au dernier tap, progression tap après tap, trop lente, tap trop rapide ignoré, séquence qui repart, triple tap en mode 2 (1 seul déclenchement), rien pendant le cooldown puis de nouveau après, séquence précédée de mouvement, calme exigé seulement au premier tap et relatif au bruit calibré, abandon signalé, intervalle maximal calibré, remise à zéro.
- **Pipeline** (`GesturePipelineTest`) : N taps au dos → candidats, progression puis geste (N = 2 et 3), un geste moyen face à chaque cran de sensibilité, garde-fous désactivés qui ne bloquent rien, taps presque à l'intervalle maximal, marche / frappe / tap seul sans geste, abandon signalé, garde-fou qui bloque, garde-fous et état du téléphone lus seulement au geste, chaque collecte repart de zéro.
- **Calibration** (`CalibrationCalculatorTest`, signaux `aCalibrationSession`) : N = 2 et 3, bruit mesuré, taps forts et faibles, 20e centile, bruit élevé (seuil relevé, puis taps perdus), `maxGap` irrégulier et bornes, pas assez de gestes, gestes d'un autre nombre de taps, 3 gestes sur 5 suffisent, bruit de l'étape des taps non pris pour des taps, sensibilité appliquée au seuil calibré, centile de rang le plus proche.
- **Étapes de la calibration** (`RunCalibrationTest`, capteurs simulés) : 3 s d'immobilité puis bruit mesuré et écoute arrêtée ; taps et gestes comptés en direct, calcul après la fin du 5e geste, pas avant ; abandon après 30 s ; vérification en 3 essais, tap seul = essai manqué. **Mode test** : `HoldTestModeTest`, `GestureResponseTest` et `RunGestureDetectionTest` (geste reconnu sans réponse), `InMemoryTestModeTest`.
- **Garde-fous** (`GateKeeperTest`) : aucun bloquant, premier bloquant dans l'ordre de `GateId`, garde-fous désactivés ignorés, état du téléphone du moment, pas lu sans garde-fou actif.
- **Réponse** (`GestureResponseTest`) : vibration puis action, action seule sans vibration, refus du système remonté.
- **Détection en continu** (`RunGestureDetectionTest`, Turbine) : geste → vibration puis action ; garde-fou bloquant → ni l'une ni l'autre ; garde-fou désactivé non évalué ; sans vibration → action seule ; action refusée → la détection continue ; capteurs écoutés seulement geste activé et écran allumé ; rien en pause ; séquence coupée par l'écran éteint non reprise ; changement du nombre de taps en cours de route.
- **Fakes des ports** (`FakesTest`) : chacun respecte le contrat de son port.
- **Capteurs Android** (`:data`) : `SensorEventMappingTest` (trois axes et horodatage, proximité proche / loin selon la portée, capteur binaire, capteurs ignorés) ; `AndroidSensorStreamTest` sous Robolectric (capteurs présents, écouteur enregistré pendant la collecte seulement, événement traduit) ; `AndroidSensorStreamInstrumentedTest` sur émulateur (accéléromètre présent, vrais échantillons dans l'ordre, plus aucune connexion du processus dans `dumpsys sensorservice` après l'arrêt de la collecte).
- **Réglages** : `DataStoreSettingsRepositoryTest` (DataStore réel sur un fichier temporaire, sur la JVM) : défauts de la SPEC, écriture et relecture de chaque réglage, garde-fou réactivé, calibration absente puis présente, tout conservé après un redémarrage, noms des clés de la SPEC, valeurs illisibles et calibration incomplète ou incohérente ignorées ; `SettingsUseCasesTest` : chaque use case ne change que son réglage, `ObserveSettings` n'émet que les vrais changements.
- **Posture** (`PostureTrackerTest`) : posé sur la table (écran en haut ou en bas) = à plat, y compris pendant des taps ; en main, ou presque à plat dans une main qui tremble = pas à plat ; sans gyroscope ; fenêtre d'une seconde exigée ; proximité inconnue puis proche puis loin. Le pipeline transmet la posture du moment aux garde-fous.
- **État du téléphone** (`:data`) : `AndroidDeviceStateProviderTest` (modes audio d'appel et de sonnerie, appel et verrouillage lus sur Android, Robolectric), `AndroidScreenStateMonitorTest` (état initial puis diffusions, sans doublon, récepteur retiré à l'arrêt), `AndroidScreenStateMonitorInstrumentedTest` sur émulateur (écran réellement éteint puis rallumé par `input keyevent`).
- **Traces** : `SensorTraceCsvTest` (écriture puis relecture à l'identique, en-tête étiqueté, appareil sur une ligne, ligne fautive nommée, étiquettes exigées) ; enregistreur debug : `TraceRecorderViewModelTest` (gestes attendus selon le scénario, capteurs écoutés seulement pendant l'enregistrement, trace étiquetée relue depuis le fichier, partage de la dernière trace), `TraceRecorderScreenTest` ; `DeveloperToolsAbsenceTest` (`src/testRelease`) : l'enregistreur n'existe pas en release.
- **Garde-fous** (`GatesTest`) : chacun ne bloque que dans sa situation ; la poche ne bloque jamais sans capteur de proximité ; un garde-fou par `GateId`.
- **Rejeu de traces** (`TraceReplayTest`, SPEC §10 niveau 3) : chaque trace versionnée rejouée dans le pipeline avec tous les garde-fous, gestes déclenchés = étiquette ; tous les scénarios du §10 couverts ; les coups sur la table et en poche sont reconnus puis bloqués. Rapport dans `domain/build/reports/trace-replay.md`. `SyntheticTracesTest` : les traces synthétiques versionnées sont celles du générateur. `ReplaySensorStreamTest` : rejeu dans l'ordre et au rythme des horodatages, source qui reste ouverte. Debug : `SwitchableSensorStreamTest`, et le rejeu depuis l'enregistreur.
- **Service et capture** (`:app`) : `GestureDetectionSessionTest` de bout en bout (vrais use case, pipeline, garde-fous et capture sur des fakes : geste → capture et vibration, capteurs seulement écran allumé, tout libéré à l'arrêt, redémarrage sans doublon) ; `ScreenshotActionTest` (capture demandée au service, refus du système, pas de service) ; `AccessibilityConfigTest` (pas de lecture de l'écran, aucun événement, liaison réservée au système) ; `AndroidHapticFeedbackTest` (`:data` : effet `EFFECT_CLICK`, silence sans vibreur).
- **État du service** : `AndroidServiceStatusRepositoryTest` (formes longue et courte des noms de composants ; désactivé → arrêté → actif → arrêté → désactivé ; relecture à la demande), `HomeViewModelTest` (suit l'état, relit au retour), `HomeScreenTest` (message de chaque état), `MainActivityTest` en test Hilt (accueil complet sur le vrai graphe).
- **Calibration (écran)** : `CalibrationViewModelTest` (parcours complet sur `FakeSensorStream` jusqu'à l'enregistrement, progression, taps en direct, échec puis recommencer, mode test tenu au premier plan, sortie en cours d'étape, vérification terminée conservée), `CalibrationScreenTest` (chaque étape, pluriels, boutons), `HomeViewModelTest` / `HomeScreenTest` (écran principal : carte d'état actif / en pause / service arrêté ou désactivé, interrupteur général, choix 2 / 3 taps, curseur de sensibilité à 5 crans, vibration, garde-fous activables (appel, poche, à plat, écran verrouillé), garde-fou sans capteur grisé et expliqué, état de la calibration, recalibrer après un changement de N, calibration et zone de test), `MainActivityTest` (accueil → calibration en mode test, retour qui le rend).
- **Garde-fous disponibles** (`UnavailableGatesTest`) : tous disponibles avec tous les capteurs, poche indisponible sans proximité, à plat disponible sans gyroscope.
- **À propos** : `AboutScreenTest` (version, licence, code source, confidentialité, permissions, langue selon la version d'Android, outils développeur en debug seulement, textes en français par `@Config(qualifiers = "fr")`), `AboutViewModelTest`, `AppInfoModuleTest` ; `SystemSettingsTest` (choix de langue, page web, sans navigateur).
- **Tuile** : `TileUseCasesTest` (domaine : état selon le service et l'interrupteur, suivi en direct, bascule), `TileControllerTest`, `TileAppearanceTest`, `TileManifestTest` ; câblage vérifié à la main (§7).
- **Zone de test** : `TryGestureTest` (domaine : taps, progression, geste, garde-fou bloquant, geste en pause, suivi des réglages, signal Z sur demande), `TestZoneViewModelTest` (écoute et mode test au premier plan seulement, points, geste reconnu et compté, garde-fou, séquence abandonnée, signal en debug seulement), `TestZoneScreenTest` (chaque état, chaque garde-fou nommé, graphe), `DebugDeveloperOptionsTest` (`src/testDebug`) et `ReleaseDeveloperOptionsTest` (`src/testRelease`).
- **Activation** : `ActivationViewModelTest` (état affiché, retour et `onboarding_done` dès que le service tourne, une seule fois ; ouverture des réglages et de la fiche de l'app ; relecture au retour ; étape de la batterie seulement si TapShot est optimisé, relue au retour, passable), `ActivationScreenTest` (étape des paramètres restreints à partir d'Android 13 par `sdkInt`, présente sur l'API 34, absente sur l'API 29 ; étape de la batterie optimisée ou non), `SystemSettingsTest` (intent, fiche de l'app, liste des optimisations de la batterie, repli sur les réglages généraux), `AppViewModelTest` (premier écran selon `onboarding_done` et l'état du service, choisi une fois), `MainActivityTest` de bout en bout sur le vrai graphe Hilt avec un état de service simulé : activation au premier lancement, puis accueil tout seul quand le service tourne, ou étape de la batterie passée si TapShot est optimisé.
- **Scripts de la CI** : `deprecation_report.py` relève les dépréciations Kotlin (deux formats du compilateur) et Gradle, sans doublon, en chemins relatifs au dépôt.
- **Squelette** : `:domain` n'a pas Android sur son classpath, `:data` l'a ; `TapShotApplication` est la racine Hilt.
- **Thème** (`TapShotThemeTest`) : palette de repli claire et sombre, couleurs dynamiques à partir d'Android 12 seulement (repli sur Android 10 et 11, rendu réel sous l'API 29), mode du système suivi (qualificateurs `night` / `notnight`), typographie et formes fournies.
- **Traductions** : `LocalizationTest` (chaque clé anglaise traduite en français et inversement, langues déclarées dans `locales_config.xml` et le manifeste) ; son lecteur `TranslatableResources` est lui-même testé sur des fixtures incomplètes (`src/test/resources/fixtures/i18n`) ; `PluralsTest` vérifie les règles de pluriel de chaque langue (0 et 1 au singulier en français). Android Lint (`MissingTranslation` en erreur) bloque aussi une clé non traduite.
- **Activité** (`MainActivityTest`) : rendu de l'écran d'accueil, barres système transparentes (edge-to-edge), retour prédictif déclaré.

## 6. Robolectric

- Convention `tapshot.android.robolectric` : jars Android résolus par Gradle et copiés dans `build/robolectric-jars`, tests lancés hors ligne (`robolectric.offline=true`). Monter Robolectric impose de vérifier le suffixe `-iN` de `robolectric-androidAll` et `robolectric-androidAll-q` dans le catalogue.
- `src/test/resources/robolectric.properties` : `sdk=34` (Robolectric exige Java 21 au-delà).
- Valeurs de thème : composer dans `Robolectric.buildActivity(ComponentActivity::class.java)` puis `ShadowLooper.idleMainLooper()`. Écran complet : `createAndroidComposeRule<MainActivity>()` (API v2).

## 7. Vérifications manuelles sur émulateur

Ce que les tests automatiques ne peuvent pas voir : la liaison réelle du service d'accessibilité et la capture prise par le système (TS-17, TS-18).

```bash
./gradlew installDebug
S=fr.babeuloula.tapshot/fr.babeuloula.tapshot.service.TapShotAccessibilityService
adb shell settings put secure enabled_accessibility_services $S && adb shell settings put secure accessibility_enabled 1

# 1. Service bridé : « capabilities=0, eventTypes= » (ni lecture de l'écran, ni événement)
adb shell dumpsys accessibility | grep -o 'Bound services:{[^}]*}'
# 2. Capteurs enregistrés écran allumé (1 ligne), libérés écran éteint (0)
adb shell dumpsys sensorservice | grep WakeLockRefCount | grep -c tapshot
adb shell input keyevent KEYCODE_SLEEP && adb shell dumpsys sensorservice | grep WakeLockRefCount | grep -c tapshot
# 3. Capture de bout en bout : copier une trace de gestes, la rejouer depuis « TapShot traces »,
#    revenir à l'accueil : une capture par geste dans Pictures/Screenshots
adb push domain/src/test/resources/traces/synthetic-three_taps.csv /data/local/tmp/
adb shell "run-as fr.babeuloula.tapshot cp /data/local/tmp/synthetic-three_taps.csv files/traces/"
adb shell ls /sdcard/Pictures/Screenshots
```

Attention : `uiautomator dump` passe par l'accessibilité et suspend les autres services le temps de son travail : TapShot se voit alors « arrêté ». Pour observer l'écran, préférer `adb exec-out screencap -p > ecran.png`.

Résultat du 2026-12-04 (émulateur API 37) : service lié avec `capabilities=0` et `eventTypes=` vide ; 1 connexion aux capteurs écran allumé, 0 écran éteint ; 5 triples taps rejoués → 5 captures. Après un arrêt forcé de l'application, réactiver le service (Android ne le relie pas seul).

### Tuile des réglages rapides (TS-32, ADR 0025)

Le `TileService` n'est pas testable avec Robolectric : sa logique l'est (`TileControllerTest`, `TileAppearanceTest`, `TileUseCasesTest`, `TileManifestTest`), son câblage se vérifie à la main.

```bash
C=fr.babeuloula.tapshot/fr.babeuloula.tapshot.tile.TapShotTileService
adb shell cmd statusbar add-tile $C          # ajoute la tuile aux réglages rapides
adb shell cmd statusbar expand-settings      # ouvre les réglages rapides
adb shell cmd statusbar click-tile $C        # appuie sur la tuile
adb exec-out screencap -p > tuile.png
```

À vérifier : service actif et geste activé → tuile active « Geste actif » ; un appui → tuile inactive « En pause », et l'écran principal affiche « Le geste est en pause » ; un appui → de nouveau active. Service désactivé (`adb shell settings put secure enabled_accessibility_services null`) → tuile inactive « Service désactivé », un appui ouvre TapShot.

Résultat du 2026-12-04 (émulateur API 37) : conforme. Juste après une réinstallation, attendre quelques secondes avant d'appuyer : le processus vient d'être tué.
