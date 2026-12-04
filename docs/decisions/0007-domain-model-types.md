# 0007 — Types des modèles du domaine, proximité et posture lues dans le flux des capteurs

- **Statut** : accepté
- **Date** : 2026-12-04
- **Ticket** : TS-7

## Contexte
La SPEC (§5.2) liste les modèles du domaine (`SensorSample`, `TapCount`, `DetectionConfig`, `CalibrationResult`, `DeviceState`, `GestureEvent`, `Settings`) sans fixer leurs types. Elle fait aussi fournir à `:data` un `DeviceState` qui contient la dernière valeur de proximité et la gravité estimée (§5.3), alors que le domaine reçoit déjà l'accéléromètre et que la proximité est enregistrée « en complément » du même flux. Le §16 ajoute un garde-fou d'écran de verrouillage.

## Décision
- **Horodatage des échantillons** : `Long` en nanosecondes monotones (`SensorEvent.timestamp`), pas un `Instant` : ce n'est pas une date, et 400 échantillons par seconde ne doivent pas allouer d'objets en plus.
- **Durées de la détection** : `kotlin.time.Duration` (`450.milliseconds`), lisibles et sans allocation (classe de valeur), converties en nanosecondes au moment de comparer. La seule date (celle d'une calibration) est un `java.time.Instant`, lu sur une `Clock` injectée.
- **Proximité** : un `SensorType.PROXIMITY` du flux des capteurs, ramené par `:data` à deux états (`PROXIMITY_NEAR` = 0, `PROXIMITY_FAR` = 1) : chaque capteur a sa propre échelle (binaire 0/5 cm, ou 0/1), seul `:data` connaît sa portée maximale.
- **Posture (à plat et immobile)** : calculée par le domaine à partir du flux qu'il reçoit déjà (gravité par passe-bas, mouvement récent), au lieu d'un second abonnement à l'accéléromètre dans `:data`.
- **`DeviceState`** ne contient donc que ce que seul Android sait : appel en cours (`AudioManager.mode`) et écran verrouillé (`KeyguardManager`).
- **Garde-fous** : `GateId` (`IN_CALL`, `POCKET`, `FLAT`, `LOCK_SCREEN`) ; les réglages gardent l'ensemble des garde-fous actifs (`Settings.enabledGates`), tous actifs par défaut. Le réglage « geste actif pendant un appel / sur l'écran de verrouillage », désactivé par défaut (§16), est l'inverse du garde-fou correspondant, actif par défaut.
- **`SequenceProgress(count = 0)`** signale une séquence abandonnée (tap suivant trop tardif), pour que la zone de test remette sa progression à zéro.
- **Invariants** vérifiés à la construction (`require`) : seuil positif, bruit non négatif, intervalle maximal dans [250, 700] ms, cran de sensibilité dans [0, 4].

## Alternatives envisagées
- **`DeviceState` complet fourni par `:data`** (spec à la lettre) : un second abonnement à l'accéléromètre pour la gravité, et une logique de posture (seuils, fenêtre d'une seconde) en dehors du domaine, donc non testable sur traces.
- **Valeur brute de proximité dans le domaine** : obligerait à lui transmettre la portée maximale du capteur, propre à chaque appareil.
- **`java.time.Duration` partout** : verbeux (`Duration.ofMillis(450)`) dans une configuration qui en compte une dizaine.

## Conséquences
- Les traces CSV (SPEC §10) contiennent aussi la proximité, avec la même convention 0/1.
- `:data` ne fait que traduire Android : `AudioManager`, `KeyguardManager`, capteurs.
- La logique de posture et de proximité se teste sur des signaux synthétiques et des traces, comme le reste de la détection.
