# TapShot — Spécification

> Copie de la page Notion « Spécification » du projet TapShot. **Elle fait foi.** Les points ouverts du §16 ont été tranchés par Jérémy le 2026-12-04 : leurs réponses sont reportées dans le texte et tracées en ADR (`docs/decisions/`).

TapShot — *tap* + *screenshot*. Application Android qui prend une capture d'écran quand on tape **2 ou 3 fois au dos du téléphone**, avec le minimum de permissions possible.

## 0. Règles non négociables pour l'agent

1. **Code en anglais** (classes, fonctions, variables, packages, noms de tests). **Commentaires et KDoc en français.**
2. **Aucune chaîne en dur dans l'UI** : tout passe par `strings.xml` (EN par défaut + FR). Le lint `MissingTranslation` est en **erreur**.
3. **Permissions minimales** : le manifest fusionné ne déclare que `VIBRATE` (et la permission de liaison du service d'accessibilité et de la tuile). **Jamais** `INTERNET`, `POST_NOTIFICATIONS`, `READ_PHONE_STATE`, `FOREGROUND_SERVICE`, `RECEIVE_BOOT_COMPLETED`, `WAKE_LOCK`. Un test bloque toute permission non prévue (§13), y compris celles qu'ajouterait une bibliothèque.
4. **Service d'accessibilité bridé** : il ne lit **jamais** le contenu de l'écran et n'écoute **aucun** événement d'accessibilité (§5.5).
5. **Dépendances inversées** : le domaine ne connaît ni Android, ni Compose, ni DataStore. Toute la logique de détection est dans `:domain`.
6. **KISS d'abord** : pas d'abstraction sans besoin réel et testable. Pas de bibliothèque ajoutée sans justification dans `docs/architecture.md`.
7. **Chaque fonctionnalité arrive avec ses tests** (§11). Une étape sans test n'est pas terminée.
8. Avant de coder une étape, relire la section concernée. En cas d'ambiguïté, noter l'hypothèse dans `docs/decisions/` (mini ADR) plutôt que d'improviser en silence. Les seuils numériques de ce document sont des **valeurs de départ** à ajuster avec des traces réelles (§10), chaque ajustement est tracé en ADR.

## 1. Vision et périmètre

### Objectif

Prendre une capture d'écran en tapant **2 ou 3 fois au dos du téléphone** (réglable), sans root, avec le minimum de permissions et sans aucune connexion réseau. Alternative légère à Tap, Tap.

### Périmètre v1

- Détection du geste par accéléromètre + gyroscope, nombre de taps **2 ou 3** au choix.
- **Calibration** guidée + curseur de sensibilité.
- Action : **capture d'écran** via le service d'accessibilité.
- Garde-fous : inactif écran éteint, en poche, posé à plat, pendant un appel.
- Retour haptique quand le geste est reconnu.
- **Tuile de réglages rapides** pour mettre le geste en pause.
- **Zone de test** pour essayer le geste sans prendre de capture.
- Parcours d'activation (accessibilité, paramètres restreints, optimisation de batterie).
- FR + EN, thème Material 3 dynamique.

### Hors périmètre v1 (voir §15)

Autres actions (lampe torche, retour, accueil, notifications…), modèle ML, actions différentes selon 2 ou 3 taps, recadrage ou partage de la capture.

## 2. Décisions produit validées

| Sujet | Décision |
| --- | --- |
| Plateforme | Android natif, Kotlin + Jetpack Compose |
| Nom | TapShot |
| Geste | 2 ou 3 taps au dos, réglable (défaut : 3) |
| Détection | Heuristique sur capteurs + calibration utilisateur |
| Actions | Capture seule, derrière une interface `GestureAction` pour en ajouter plus tard |
| Garde-fous | Écran éteint, en poche, à plat, pendant un appel |
| Pause | Tuile de réglages rapides |
| Retour | Vibration (désactivable) |
| Réseau | Aucun |

### Décisions par défaut prises pour compléter (validées, voir §16)

- `minSdk` **29 (Android 10)** : la capture par accessibilité existe depuis Android 9, et PhotoSwipe a déjà été étendu à Android 10.
- Nombre de taps par défaut : **3** (moins de faux positifs que 2), modifiable dans les réglages.
- « En téléphone » = **pendant un appel** (téléphonique ou VoIP) et quand le téléphone **sonne**, détecté **sans permission** via `AudioManager.mode`. Réglage « Geste actif pendant un appel », **désactivé par défaut** : le geste est ignoré pendant un appel tant que l'utilisateur ne l'autorise pas.
- Écran allumé mais verrouillé : réglage « Geste actif sur l'écran de verrouillage », **désactivé par défaut** (garde-fou d'écran de verrouillage actif par défaut).
- Distribution : GitHub Releases + F-Droid. Pas de Play Store (politique Google stricte sur l'API d'accessibilité hors usage d'accessibilité).

## 3. Règles métier

### 3.1 Chaîne de détection

```
échantillons capteurs → filtre passe-haut → détecteur de taps candidats → reconnaissance de séquence (2|3) → garde-fous → action
```

Tout ce qui suit est du Kotlin pur dans `:domain`, piloté par une `Clock` et des horodatages d'échantillons (nanosecondes), jamais par l'heure système.

### 3.2 Tap candidat

Entrées : accéléromètre brut (`TYPE_ACCELEROMETER`) et gyroscope (`TYPE_GYROSCOPE`). On filtre nous-mêmes la gravité (passe-haut) plutôt que d'utiliser `TYPE_LINEAR_ACCELERATION`, qui est absent ou en retard sur certains appareils et moins testable.

Un pic est un **tap candidat** si toutes ces conditions sont vraies (valeurs de départ) :

- **Amplitude** sur l'axe Z filtré ≥ `threshold` (calibré, §3.4).
- **Netteté** : montée en ≤ 20 ms et retour sous `threshold / 2` en ≤ 40 ms (un tap est un choc bref ; marcher ou poser le téléphone donne des pics larges).
- **Dominance de l'axe Z** : pic Z ≥ 2 × max(pic X, pic Y) sur la même fenêtre.
- **Sens** : le premier pic est dans le sens d'un choc venant **du dos** (vers l'écran). Les taps sur l'écran (frappe au clavier) donnent le sens opposé : c'est le principal filtre contre les faux positifs. Sens « dos » confirmé par Jérémy (§16) ; le signe exact sur l'axe Z reste à vérifier avec des traces réelles (ADR).
- **Gyroscope calme** : norme du gyroscope sous un seuil autour du pic (sinon c'est une manipulation, pas un tap).
- **Période réfractaire** de 80 ms après un candidat (ignorer les rebonds d'un même choc).

### 3.3 Séquence de N taps (N = 2 ou 3)

Machine à états `TapSequenceRecognizer` :

- Intervalle entre deux taps dans `[minGap, maxGap]` : `minGap` = 100 ms, `maxGap` calibré (défaut 450 ms, borné entre 250 et 700 ms).
- Intervalle > `maxGap` : la séquence repart avec ce tap comme premier tap. Intervalle < `minGap` : le tap est ignoré.
- **Calme avant le premier tap** : l'énergie du signal sur les 300 ms précédentes doit rester sous le bruit de fond calibré × 3 (écarte la marche et les secousses).
- Au N-ième tap valide : émettre `GestureDetected` **immédiatement** (pas d'attente d'un tap supplémentaire), puis réinitialiser.
- **Cooldown** de 1,5 s après un geste : rien n'est détecté (la vibration et l'animation de capture ne doivent pas redéclencher).
- En mode 2 taps, un triple tap déclenche une seule fois (le 3e tap tombe dans le cooldown).

Tous les paramètres sont regroupés dans un `DetectionConfig` immuable (valeurs par défaut + valeurs calibrées + multiplicateur de sensibilité).

### 3.4 Calibration

Parcours en 3 étapes, logique dans `CalibrationCalculator` (domaine) :

1. **Bruit de fond** : tenir le téléphone immobile en main 3 s → écart-type du signal filtré.
2. **Taps** : faire 5 fois le geste configuré (N taps). On détecte les pics avec un seuil bas, on mesure amplitudes et intervalles.
3. **Calcul** : `threshold` = max(bruit × 4, 60 % du 20e centile des amplitudes) ; `maxGap` = plus grand intervalle observé × 1,3, borné à [250, 700] ms.
4. **Vérification** : 3 essais avec la nouvelle config, affichage du taux de réussite. Enregistrer ou recommencer.

Sans calibration : valeurs par défaut raisonnables (l'app fonctionne, la calibration l'améliore). Changer N propose de recalibrer.

**Sensibilité** : curseur à 5 crans appliquant un multiplicateur au seuil (0,7 / 0,85 / 1 / 1,2 / 1,4), sans refaire la calibration.

### 3.5 Garde-fous

Deux niveaux :

- **Écoute** (on enregistre ou désenregistre les capteurs) : le geste est activé (pas en pause) **et** l'écran est allumé. Écran éteint = aucun capteur enregistré, zéro consommation.
- **Déclenchement** (évalués au moment où le geste est reconnu, chacun désactivable, tous actifs par défaut) :
  - `InCallGate` : `AudioManager.mode` ∈ {`MODE_IN_CALL`, `MODE_IN_COMMUNICATION`, `MODE_RINGTONE`}. Aucune permission.
  - `PocketGate` : capteur de proximité « proche ». Si l'appareil n'a pas de capteur de proximité, le garde-fou est indiqué comme indisponible.
  - `FlatGate` : téléphone posé à plat et immobile (gravité quasi entièrement sur Z, |gz| ≥ 9,3 m/s², et peu de mouvement sur la seconde précédente). Évite les déclenchements quand on tape sur la table.
  - Écran verrouillé (§16) : le geste est ignoré quand l'écran de verrouillage est affiché, sauf si l'utilisateur l'autorise dans les réglages.

Chaque garde-fou est une implémentation de `GestureGate` (domaine) qui reçoit un instantané `DeviceState` fourni par `:data`. Un geste bloqué est journalisé (en debug) avec le garde-fou responsable.

### 3.6 Action

- Port `GestureAction` (domaine) avec une seule implémentation v1 : `ScreenshotAction`, qui appelle `performGlobalAction(GLOBAL_ACTION_TAKE_SCREENSHOT)` sur le service.
- Ordre : vibration (si activée) **puis** capture. La capture est enregistrée par le système dans son dossier habituel : l'app n'a besoin d'**aucune** permission de stockage.
- Échec de l'action (service déconnecté, retour `false`) : journalisé, pas de crash.
- En **mode test** (§4.5), l'action est remplacée par un retour visuel dans l'app.

## 4. Écrans et parcours

1. **Activation** (au premier lancement et tant que le service n'est pas actif) :
   - explication courte : pourquoi l'accessibilité, ce que l'app **ne fait pas** (ne lit pas l'écran, aucun réseau) ;
   - bouton vers les réglages d'accessibilité (`Settings.ACTION_ACCESSIBILITY_SETTINGS`) ;
   - Android 13+ : aide illustrée pour « Autoriser les paramètres restreints » (app installée hors Play Store), avec bouton vers la fiche de l'app ;
   - étape facultative : exclure l'app de l'optimisation de batterie (`ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS`, **sans** la permission `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`) ;
   - détection automatique du retour avec le service actif.
2. **Écran principal / réglages** :
   - carte d'état (actif, en pause, service désactivé → lien vers l'activation) ;
   - interrupteur général (même état que la tuile) ;
   - choix **2 taps / 3 taps** (segmented button M3) ;
   - sensibilité (curseur) + bouton « Calibrer » + bouton « Tester le geste » ;
   - retour haptique on/off ;
   - garde-fous on/off (appel, poche, à plat, écran de verrouillage), avec mention « indisponible sur cet appareil » si besoin ;
   - « À propos et confidentialité », langue (réglage par application), en debug : outils développeur.
3. **Calibration** : étapes du §3.4, avec animation simple du geste, compteur de taps détectés en direct, résultat et taux de réussite.
4. **Zone de test** (§4.5).
5. **Tuile de réglages rapides** : `TileService` « TapShot » ; active = geste activé, inactive = en pause, indisponible = service d'accessibilité désactivé (un appui ouvre alors l'app).

### 4.5 Zone de test

Écran qui affiche en direct : chaque tap candidat (point qui s'allume), la progression de la séquence (1/3, 2/3…), le geste reconnu, ou le garde-fou qui l'a bloqué. Tant que l'écran est ouvert, le service passe en **mode test** : il ne prend pas de capture. Affiche aussi un mini graphe du signal Z en debug.

États vides et erreurs soignés : service désactivé, capteur manquant (pas de gyroscope : détection dégradée sur l'accéléromètre seul, signalée à l'utilisateur ; pas d'accéléromètre : app inutilisable, message clair).

## 5. Architecture

### 5.1 Modules Gradle

```
:app        UI Compose, navigation, DI (Hilt), AccessibilityService, TileService, ScreenshotAction
:data       Implémentations Android : SensorManager, DataStore, AudioManager, état de l'écran
:domain     Kotlin JVM pur : modèles, détection, séquence, calibration, garde-fous, use cases, ports
```

Sens des dépendances : `:app` → `:domain` ← `:data`, Hilt câble le tout. `:domain` ne dépend d'aucune bibliothèque Android (vérifié par un test d'architecture, Konsist ou ArchUnit).

### 5.2 Domaine (`:domain`)

- **Modèles** : `SensorSample` (type, horodatage ns, x, y, z), `TapCount` (`TWO`, `THREE`), `DetectionConfig`, `CalibrationResult`, `DeviceState`, `GestureEvent` (`TapCandidate`, `SequenceProgress`, `GestureDetected`, `GestureBlocked(gate)`), `Settings`.
- **Services purs** : `HighPassFilter`, `TapCandidateDetector`, `TapSequenceRecognizer`, `CalibrationCalculator`, `GesturePipeline` (assemble le tout et produit un `Flow<GestureEvent>`).
- **Ports** : `SensorStream`, `DeviceStateProvider`, `ScreenStateMonitor`, `SettingsRepository`, `GestureAction`, `HapticFeedback`, `ServiceStatusRepository`.
- **Garde-fous** : interface `GestureGate` + `InCallGate`, `PocketGate`, `FlatGate` (logique pure sur `DeviceState`).
- **Use cases** (`operator fun invoke`) : `ObserveSettings`, `SetTapCount`, `SetEnabled`, `SetSensitivity`, `SetGateEnabled`, `SetHapticEnabled`, `SaveCalibration`, `RunGestureDetection`.
- `Clock` et `CoroutineDispatcher` toujours injectés.

### 5.3 Données (`:data`)

- `AndroidSensorStream` : `callbackFlow` sur `SensorManager`, accéléromètre + gyroscope à ~200 Hz (période 5000 µs), proximité en complément. Désenregistrement garanti dans `awaitClose`.
- 200 Hz est le plafond sans permission depuis Android 12. Si les traces montrent que c'est insuffisant, ajouter `HIGH_SAMPLING_RATE_SENSORS` **uniquement via un ADR**.
- `AndroidDeviceStateProvider` : `AudioManager.mode`, dernière valeur de proximité, gravité estimée (passe-bas sur l'accéléromètre).
- `AndroidScreenStateMonitor` : `ACTION_SCREEN_ON` / `ACTION_SCREEN_OFF` en récepteur dynamique + état initial via `PowerManager.isInteractive`.
- `DataStoreSettingsRepository`.

### 5.4 Présentation (`:app`)

- MVVM + flux unidirectionnel : `UiState` immuable, `UiEvent` entrants, `UiEffect` sortants.
- ViewModels qui ne connaissent que les use cases. Composables sans état, prévisualisables.
- Navigation Compose avec routes typées.

### 5.5 Service d'accessibilité

`TapShotAccessibilityService` (`@AndroidEntryPoint`) :

- `onServiceConnected` : publie l'état « connecté » dans `ServiceStatusRepository` et lance la collecte de `RunGestureDetection` dans un scope lié au service.
- L'écoute des capteurs suit l'état « activé » et l'état de l'écran (`combine` + `flatMapLatest`).
- `onAccessibilityEvent` vide, `onInterrupt` vide. `onUnbind` / `onDestroy` : annule le scope, publie « déconnecté ».

Configuration XML **volontairement minimale** :

```xml
<accessibility-service
    android:description="@string/a11y_service_description"
    android:summary="@string/a11y_service_summary"
    android:accessibilityFeedbackType="feedbackGeneric"
    android:canRetrieveWindowContent="false"
    android:notificationTimeout="0"
    android:isAccessibilityTool="false" />
```

Aucun `accessibilityEventTypes` déclaré : le service ne reçoit aucun événement. À vérifier sur appareil et documenter en ADR.

Statut « service actif » côté app : état en mémoire publié par le service (même processus), avec repli sur la lecture de `Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES` (aucune permission requise).

### 5.6 Injection de dépendances

**Hilt** (KSP). En debug, un module permet de remplacer `SensorStream` par une source qui rejoue une trace (§10).

## 6. Persistance (DataStore)

| Clé | Type | Défaut |
| --- | --- | --- |
| `enabled` | Boolean | true |
| `tap_count` | Enum | THREE |
| `sensitivity_step` | Int (0..4) | 2 |
| `haptic_enabled` | Boolean | true |
| `gate_in_call` / `gate_pocket` / `gate_flat` / `gate_lock_screen` (§16) | Boolean | true |
| `calibration` | Objet (seuil, bruit, maxGap, N calibré, date) | absent |
| `onboarding_done` | Boolean | false |

Pas de Room : rien d'autre à stocker.

## 7. Stack technique

| Domaine | Choix |
| --- | --- |
| Langage / build | Kotlin, Gradle Kotlin DSL, version catalog, KSP, conventions Gradle (`build-logic`) |
| UI | Jetpack Compose, Material 3 |
| DI | Hilt |
| Async | Coroutines + Flow |
| Persistance | DataStore (Preferences ou Proto + kotlinx.serialization) |
| Qualité | ktlint + detekt, Android Lint |
| CI | GitHub Actions : lint + tests unitaires + build + vérification du manifest |

**Pas** de WorkManager (il ajoute `WAKE_LOCK` et `RECEIVE_BOOT_COMPLETED`), pas d'analytics, pas de crash reporter réseau. `applicationId` : `fr.babeuloula.tapshot`.

## 8. Design et interface

- **Material 3** partout, composants standards en priorité. Material 3 Expressive pour ce qui est stable.
- Couleurs dynamiques avec palette de repli, thème clair/sombre système, edge-to-edge, retour prédictif.
- Une seule activité, peu d'écrans : la clarté prime. L'écran principal doit permettre de tout régler sans navigation profonde.
- Accessibilité : `contentDescription`, cibles ≥ 48 dp, TalkBack, grande police.
- Version alpha : la priorité va à la qualité du code et au bon fonctionnement ; le design (dont les icônes de l'app et de la tuile, §16) sera retravaillé ensuite.

## 9. Internationalisation

- Anglais par défaut (`values/`), français (`values-fr/`), pluriels via `plurals.xml`.
- `locales_config.xml` pour la langue par application (Android 13+).
- Textes du service d'accessibilité et de la tuile traduits.
- Un test vérifie que chaque clé existe dans les deux langues.

## 10. Fixtures, traces et rejeu

La qualité de la détection se joue ici. Trois niveaux :

1. **Signaux synthétiques** (`testFixtures` de `:domain`) : builders (`aTap(at, amplitude, direction)`, `stillNoise(duration)`, `walking(duration)`, `screenTyping(duration)`), `FixedClock`, fakes des ports.
2. **Enregistreur de traces** (debug uniquement, `src/debug`) : enregistre les échantillons bruts en CSV (`type,timestamp_ns,x,y,z`) avec une étiquette et le nombre de gestes attendus. Export par la feuille de partage (`FileProvider`, fichier dans le stockage privé de l'app). Scénarios à enregistrer : 2 taps, 3 taps, frappe au clavier, marche, téléphone posé sur la table, tapotement sur la table, mise en poche, prise en main.
3. **Tests de rejeu** : les traces étiquetées sont versionnées dans `domain/src/test/resources/traces/` et rejouées dans le pipeline. Chaque trace a un nombre de gestes attendu. Un rapport donne faux positifs / faux négatifs par scénario ; le test échoue si on régresse.

Les outils développeur ne sont **jamais** inclus dans la variante `release`.

## 11. Stratégie de tests

| Niveau | Cible | Outils |
| --- | --- | --- |
| Unitaires domaine | Filtre, détecteur (amplitude, netteté, sens, gyro, réfractaire), séquence 2/3 (intervalles, reset, cooldown, calme avant), calibration, garde-fous | JUnit 5, Turbine, kotlinx-coroutines-test |
| Rejeu de traces | Taux de faux positifs/négatifs par scénario | JUnit 5 + traces CSV |
| Unitaires présentation | ViewModels : états, événements, effets | JUnit, Turbine, fakes |
| Intégration données | DataStore, sérialisation de la calibration | AndroidX Test |
| UI | Écran principal, calibration, zone de test, activation | Compose UI Test + Hilt test |
| Architecture | Domaine sans Android, sens des dépendances | Konsist ou ArchUnit |
| Manifest | Liste blanche des permissions sur le manifest fusionné de `release` | Tâche Gradle ou test |
| Localisation | Clés FR/EN cohérentes | Lint + test dédié |

Objectifs : couverture du domaine ≥ 90 %, tous les ViewModels testés, chaque cas limite du §14 couvert. Les tests unitaires tournent sans émulateur, en CI.

## 12. Conventions de code et documentation

- SOLID, injection par constructeur, pas de singletons statiques, fonctions courtes, nommage explicite.
- Commenter le **pourquoi** (seuils, contournements Android). KDoc en français sur toute API publique.
- Livrables : `README.md` (présentation, installation, activation, permissions et pourquoi), `docs/architecture.md`, `docs/detection.md` (algorithme, seuils, comment enregistrer et ajouter une trace), `docs/decisions/NNNN-titre.md`, `docs/testing.md`.
- ktlint et detekt bloquants en CI.

## 13. Permissions et distribution

Manifest fusionné `release`, liste blanche stricte :

- `android.permission.VIBRATE` (normale, accordée automatiquement).
- `android.permission.BIND_ACCESSIBILITY_SERVICE` et `android.permission.BIND_QUICK_SETTINGS_TILE` : uniquement comme `android:permission` sur les services (protection, pas des permissions demandées).
- Tout le reste fait échouer la CI. Si une bibliothèque en ajoute une, la retirer avec `tools:node="remove"` et le justifier en ADR.

Accéléromètre, gyroscope, proximité, `AudioManager.mode`, état de l'écran : **aucune permission**.

Distribution : APK signé sur GitHub Releases, puis F-Droid (même démarche que PhotoSwipe, métadonnées `fastlane/metadata/android/` FR + EN). Pas de Play Store.

## 14. Cas limites à couvrir

- Service d'accessibilité tué par le système ou le constructeur (optimisation de batterie agressive) : l'app le détecte et guide l'utilisateur.
- Service désactivé pendant que l'app est ouverte.
- Appareil sans gyroscope ou sans capteur de proximité.
- Fréquence réelle des capteurs inférieure à la demande (horodatages irréguliers, échantillons manquants).
- Frappe rapide au clavier, jeux, défilement énergique (taps côté écran).
- Marche, course, transports, téléphone dans une coque épaisse.
- Téléphone posé sur une table sur laquelle on tape.
- Passage écran éteint/allumé en plein milieu d'une séquence.
- Changement de N (2 ↔ 3) alors qu'une calibration existe pour l'autre valeur.
- Capture impossible (écran protégé `FLAG_SECURE`) : le système refuse, l'app ne plante pas.
- Changement de langue système, rotation, mode multi-fenêtre.

## 15. Roadmap et ordre de réalisation

Jalons dans cet ordre, chacun livré avec ses tests (ils correspondent aux **Epics** du kanban) :

1. **Squelette & outillage** : modules, conventions, Hilt, thème M3, i18n, CI, test du manifest, test d'architecture.
2. **Détection** : modèles, filtre, détecteur, séquence, pipeline, signaux synthétiques.
3. **Capteurs & données** : source capteurs, DataStore, état de l'appareil, état de l'écran.
4. **Traces & rejeu** : enregistreur debug, premières traces réelles, tests de rejeu, ajustement des seuils.
5. **Service & capture** : service bridé, capture, vibration, statut partagé.
6. **Activation** : parcours d'activation, paramètres restreints, batterie.
7. **Calibration & zone de test**.
8. **Réglages & garde-fous** : écran principal, 2/3 taps, sensibilité, garde-fous, à propos.
9. **Tuile de réglages rapides**.
10. **Docs & publication** : documentation finale, release GitHub, F-Droid.

**Idées post-v1** : autres actions sans permission (lampe torche, retour, accueil, volet de notifications, écran de verrouillage), une action différente pour 2 et 3 taps, modèle ML optionnel, widget d'état.

## 16. Points tranchés (2026-12-04)

1. `minSdk` : **29 (Android 10)**.
2. Nombre de taps par défaut : **3**, modifiable dans les réglages.
3. Geste sur l'écran de verrouillage (écran allumé) : **réglage, désactivé par défaut**.
4. « En téléphone » (appel ou sonnerie) : **réglage « Geste actif pendant un appel », désactivé par défaut** (le garde-fou d'appel est donc actif par défaut).
5. `applicationId` : **`fr.babeuloula.tapshot`**.
6. Sens du choc : **dos** du téléphone (signe sur l'axe Z à confirmer sur traces réelles).
7. Icône de l'app et de la tuile : **au moment du design**, après l'alpha.
