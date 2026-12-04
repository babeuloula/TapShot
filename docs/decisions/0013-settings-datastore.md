# 0013 — Réglages en DataStore Preferences, calibration en clés séparées

- **Statut** : accepté
- **Date** : 2026-12-04
- **Ticket** : TS-12

## Contexte
La SPEC (§6, §7) range les réglages dans DataStore (« Preferences ou Proto + kotlinx.serialization ») et la calibration comme un objet (seuil, bruit, intervalle maximal, nombre de taps, date).

## Décision
- **DataStore Preferences**, un seul fichier `settings.preferences_pb` (instance unique fournie par Hilt : DataStore refuse deux instances sur le même fichier).
- Clés de la SPEC : `enabled`, `tap_count` (nom de l'énumération), `sensitivity_step`, `haptic_enabled`, `gate_in_call` / `gate_pocket` / `gate_flat` / `gate_lock_screen`, `onboarding_done`.
- **Calibration en cinq clés** `calibration_threshold`, `calibration_noise_floor`, `calibration_max_gap_ms`, `calibration_tap_count`, `calibration_date_ms`, écrites ensemble dans une même transaction. Elle n'existe que si toutes sont présentes et cohérentes (validation du modèle).
- **Lecture tolérante** : une valeur illisible (nombre de taps inconnu, cran hors bornes, calibration incohérente) retombe sur le défaut, sans planter.

## Alternatives envisagées
- **Proto DataStore** ou **JSON avec kotlinx.serialization** pour la calibration : un schéma ou une bibliothèque en plus pour cinq valeurs ; les clés séparées suffisent et se lisent dans un dump du fichier.
- **Room** : écarté par la SPEC, rien d'autre à stocker.

## Conséquences
- Ajouter un champ à la calibration = ajouter une clé ; une ancienne calibration sans elle est ignorée et l'utilisateur recalibre.
- Les tests d'intégration tournent sur la JVM, sur un vrai fichier (`PreferenceDataStoreFactory`), y compris un redémarrage simulé.
