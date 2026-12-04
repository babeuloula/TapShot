# 0012 — Source des capteurs Android et tests instrumentés

- **Statut** : accepté
- **Date** : 2026-12-04
- **Ticket** : TS-11

## Contexte
TS-11 demande `AndroidSensorStream` (`callbackFlow`, période de 5 000 µs, désenregistrement dans `awaitClose`), la présence de chaque capteur, sans permission, et un test instrumenté qui prouve la réception des échantillons et le désenregistrement à l'arrêt.

## Décision
- **Fil dédié** : les événements arrivent sur un `HandlerThread` créé pour la collecte et arrêté dans `awaitClose`, pas sur le fil principal de l'application (400 événements par seconde, alors que l'interface tourne dans le même processus).
- **Tampon** : 512 échantillons (un peu plus d'une seconde), les plus anciens perdus si la détection prend du retard (`BufferOverflow.DROP_OLDEST`) ; la détection tolère les échantillons manquants (SPEC §14), pas une mémoire qui gonfle.
- **Capteurs** : `getDefaultSensor` pour l'accéléromètre, le gyroscope et la proximité ; ceux qui manquent ne sont pas enregistrés et `availableSensors()` les omet (port `SensorStream`). Pas de traitement par lots (`maxReportLatencyUs` = 0).
- **Proximité** : « proche » quand la distance est sous la portée maximale du capteur (ADR 0007).
- **Tests** : la traduction des événements et l'enregistrement / désenregistrement se testent sous Robolectric (`ShadowSensorManager` garde ses écouteurs) ; sur émulateur, un test instrumenté reçoit de vrais échantillons et vérifie dans `dumpsys sensorservice` qu'aucune connexion du processus ne reste ouverte après l'arrêt de la collecte (la seule vue indépendante de notre code sur l'état réel du service des capteurs).
- **CI** : un job « Instrumented tests » lance `connectedDebugAndroidTest` sur émulateur, API 34 et Android 10 (API 29), comme sur PhotoSwipe. Il n'est pas un check obligatoire du ruleset (émulateur parfois instable sur les runners), mais une PR n'est mergée que s'il est vert (processus, `CLAUDE.md`).

## Alternatives envisagées
- **Événements sur le fil principal** : plus simple, mais 400 réveils par seconde du fil de l'interface.
- **Tampon illimité** : aucune perte, mais aucune borne mémoire si la détection se bloque.
- **Abstraction de `SensorManager` pour compter les enregistrements** : du code en plus seulement pour les tests ; Robolectric et `dumpsys` vérifient la même chose sans lui.

## Conséquences
- L'émulateur livre l'accéléromètre à 100 Hz (`samplingPeriod= 10000us` dans `dumpsys`) : la détection doit tenir à 100 Hz, ce que ses tests vérifient déjà.
- Le format de `dumpsys sensorservice` peut changer d'une version d'Android à l'autre : si le test instrumenté casse sur une nouvelle API, regarder d'abord ce format.
