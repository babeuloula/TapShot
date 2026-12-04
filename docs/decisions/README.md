# Décisions d'architecture (ADR)

Chaque décision structurante absente de la spécification est écrite ici, avec son contexte, les alternatives écartées et ses conséquences, plutôt qu'improvisée en silence. Un ajustement d'un seuil de détection l'est aussi (SPEC §0.8), et reporté dans [`../detection.md`](../detection.md).

Pour en ajouter une : copier [`0000-template.md`](0000-template.md) sous le numéro suivant, puis l'ajouter à cette liste.

| ADR | Décision | Ticket |
|---|---|---|
| [0001](0001-build-logic-convention-plugins.md) | Conventions Gradle partagées dans un build inclus `build-logic`, outillage repris de PhotoSwipe | TS-1 |
| [0002](0002-ksp-one-task-at-a-time.md) | Tâches KSP une à une, hors du cache de build | TS-1 |
| [0003](0003-ci-required-on-main.md) | CI GitHub Actions obligatoire avant tout merge sur main |  |
| [0004](0004-robolectric-offline-api-34.md) | Robolectric hors ligne, sur l'API 34 et l'API 29 | TS-3 |
| [0005](0005-release-manifest-permission-allowlist.md) | Liste blanche des permissions vérifiée sur le manifeste fusionné de la release | TS-5 |
| [0006](0006-konsist-architecture-tests.md) | Tests d'architecture avec Konsist, dans un module dédié | TS-6 |
| [0007](0007-domain-model-types.md) | Types des modèles du domaine, proximité et posture lues dans le flux des capteurs | TS-7 |
| [0008](0008-sensitivity-direction.md) | Sens du curseur de sensibilité | TS-7 |
| [0009](0009-tap-candidate-detector.md) | Détails du détecteur de taps candidats | TS-8 |
| [0010](0010-tap-sequence.md) | Détails de la reconnaissance de séquence | TS-9 |
| [0011](0011-gesture-pipeline.md) | Pipeline du geste, garde-fous et use case de détection | TS-10 |
| [0012](0012-android-sensor-stream.md) | Source des capteurs Android et tests instrumentés | TS-11 |
| [0013](0013-settings-datastore.md) | Réglages en DataStore Preferences, calibration en clés séparées | TS-12 |
| [0014](0014-device-state.md) | État du téléphone : appel, verrouillage, écran et posture | TS-13 |
| [0015](0015-trace-recorder.md) | Enregistreur de traces en debug, format CSV dans les fixtures du domaine | TS-14 |
| [0016](0016-trace-replay.md) | Tests de rejeu, traces synthétiques et rejeu sur l'appareil | TS-15 |
| [0017](0017-shock-direction-and-sampling-rate.md) | Sens du choc et fréquence d'échantillonnage | TS-16 |
| [0018](0018-accessibility-service.md) | Service d'accessibilité bridé, session de détection et capture d'écran |  |
| [0019](0019-service-status.md) | État du service d'accessibilité : publié par le service, repli sur les réglages | TS-19 |
| [0020](0020-activation-and-navigation.md) | Parcours d'activation et navigation typée | TS-20 |
| [0021](0021-battery-optimization-step.md) | Étape facultative de l'optimisation de la batterie | TS-22 |
| [0022](0022-calibration-calculator.md) | Calcul de la calibration | TS-23 |
| [0023](0023-calibration-flow-and-test-mode.md) | Parcours de calibration et mode test du service | TS-24 |
| [0024](0024-test-zone.md) | Zone de test | TS-25 |
| [0025](0025-quick-settings-tile.md) | Tuile des réglages rapides | TS-32 |
| [0026](0026-signed-release-workflow.md) | Release signée publiée par la CI | TS-34 |
| [0027](0027-fdroid-ready.md) | Préparation pour F-Droid, soumission différée | TS-35 |
