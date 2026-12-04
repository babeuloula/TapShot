# 0016 — Tests de rejeu, traces synthétiques et rejeu sur l'appareil

- **Statut** : accepté
- **Date** : 2026-12-04
- **Ticket** : TS-15

## Contexte
TS-15 demande un lecteur de traces, des traces versionnées dans `domain/src/test/resources/traces/` (au moins une par scénario du §10), un test paramétré qui rejoue chaque trace dans le pipeline avec un rapport lisible, et une source `SensorStream` de rejeu utilisable en debug sur l'appareil. Les traces réelles doivent être enregistrées par Jérémy sur son téléphone ; il a décidé (2026-12-04) de commencer par des traces synthétiques et d'ajouter les réelles ensuite.

## Décision
- **Traces synthétiques**, une par scénario (`SyntheticTraces`, fixtures du domaine), écrites par `./gradlew :domain:generateSyntheticTraces` dans `synthetic-<scénario>.csv` et versionnées. `SyntheticTracesTest` échoue si les fichiers ne correspondent plus au générateur. Les traces réelles s'ajouteront à côté, sous un autre nom, sans toucher aux synthétiques.
- **Rejeu** (`TraceReplay`) : pipeline réel, configuration par défaut pour le nombre de taps de la trace, **tous les garde-fous actifs**. L'étiquette `expected_gestures` compte les gestes qui doivent **déclencher l'action** : un coup sur la table reconnu puis bloqué par le garde-fou « à plat » compte 0.
- **Garde-fous du domaine dès maintenant** : `InCallGate`, `PocketGate`, `FlatGate`, `LockScreenGate` (logique pure sur `GateContext`), sans quoi les scénarios « tapotements sur la table » et « poche » ne peuvent pas passer. Les tickets TS-28 et TS-29 gardent leur branchement dans les réglages et l'interface.
- **Rapport** : `build/reports/trace-replay.md` (trace, scénario, attendu, obtenu, bloqués, faux positifs, faux négatifs), aussi affiché dans la sortie des tests.
- **Rejeu sur l'appareil** : `ReplaySensorStream` (fixtures) rejoue des échantillons au rythme de leurs horodatages. `SensorStream` est désormais lié **dans `:app`, par variante** (comme `MediaSource` dans PhotoSwipe) : `AndroidSensorStream` en release ; en debug, `SwitchableSensorStream`, qui passe des vrais capteurs au rejeu d'une trace choisie dans l'enregistreur. L'enregistreur, lui, écoute toujours les vrais capteurs (`@Named(DEVICE_SENSORS)`).

## Alternatives envisagées
- **Attendre les traces réelles** : bloquerait l'epic 4 et la suite ; les traces synthétiques couvrent déjà chaque scénario et chaque critère.
- **Rejouer sans garde-fous** : les scénarios « table » et « poche » ne mesureraient pas ce que voit l'utilisateur.
- **Traces synthétiques générées à la volée dans les tests** : pas de fichiers versionnés, contraire au critère du ticket, et pas de CSV d'exemple pour comparer avec les vraies traces.

## Conséquences
- Une trace réelle qui échoue au rejeu montre un réglage à revoir (TS-16) : la corriger demande un ADR et la mise à jour de `docs/detection.md`.
- Les traces synthétiques pèsent environ 2 Mo dans le dépôt.
