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

## 2. Modules

| Module | Type | Package | Rôle |
|---|---|---|---|
| `:app` | Application Android | `fr.babeuloula.tapshot` | `TapShotApplication` (racine Hilt), `MainActivity` (seule activité) |
| `:data` | Bibliothèque Android | `fr.babeuloula.tapshot.data` | Implémentations Android des ports (à venir, epic 3) |
| `:domain` | Kotlin JVM | `fr.babeuloula.tapshot.domain` | Détection et règles métier (à venir, epic 2) |

## 3. Build

- **Gradle 9.9.3** par le wrapper (somme de contrôle de la distribution vérifiée), configuration en Kotlin DSL, cache de configuration et de build activés, modules construits en parallèle.
- **`build-logic/`** (build inclus, ADR 0001) : plugins de convention. Chaque module applique la sienne et ne déclare que ce qui lui est propre.

| Plugin | Rôle |
|---|---|
| `tapshot.android.application` | AGP application, SDK (`ProjectConfig`), JVM 17, Lint bloquant, qualité |
| `tapshot.android.library` | AGP bibliothèque, mêmes réglages |
| `tapshot.jvm.library` | Kotlin JVM, tests JUnit Platform, qualité |
| `tapshot.android.hilt` | KSP (une tâche à la fois, ADR 0002) + Hilt et son processeur |
| `tapshot.quality` | ktlint + detekt + tâche `quality` (appliqué d'office) |

- SDK : `minSdk` 29 (Android 10, SPEC §16), `compileSdk` et `targetSdk` 37 (Android 17, dernière stable).

## 4. Bibliothèques et versions

Toutes les versions vivent dans `gradle/libs.versions.toml`. Chaque entrée est justifiée ici (SPEC §0.6).

| Bibliothèque | Version | Pourquoi |
|---|---|---|
| Android Gradle Plugin | 9.5.3 | Construction Android ; Kotlin intégré (pas de plugin `kotlin-android`) |
| Kotlin | 2.4.21 | Langage ; 2.5 attend une version de Hilt qui lit ses métadonnées (ADR 0001) |
| KSP | 2.3.15 | Processeur d'annotations de Hilt, plus rapide que kapt |
| Hilt | 2.61 | Injection de dépendances (SPEC §5.6) |
| AndroidX Activity | 1.13.0 | `ComponentActivity`, socle de l'activité Compose |
| JUnit 4 | 4.13.2 | Tests des modules Android |
| JUnit (BOM) | 6.1.3 | JUnit Jupiter pour `:domain` et `build-logic` |
| ktlint-gradle / ktlint | 14.2.0 / 1.8.0 | Format du code, bloquant |
| detekt | 1.23.8 | Analyse statique, bloquante ; dernière stable |
