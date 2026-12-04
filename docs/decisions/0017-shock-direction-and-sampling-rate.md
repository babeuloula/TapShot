# 0017 — Sens du choc et fréquence d'échantillonnage

- **Statut** : accepté (seuils par défaut à ajuster sur traces réelles, voir « Conséquences »)
- **Date** : 2026-12-04
- **Ticket** : TS-16

## Contexte
TS-16 demande de confirmer le sens du choc (dos ou écran) par les traces, d'ajuster les seuils par défaut pour n'avoir aucun faux positif sur la frappe, la marche et la prise en main, et de choisir entre 200 Hz et `HIGH_SAMPLING_RATE_SENSORS`. Jérémy a tranché le sens au §16 de la SPEC (« dos ») ; les traces réelles de son téléphone ne sont pas encore enregistrées (décision du 2026-12-04 : traces synthétiques d'abord).

## Décision
- **Sens figé : un tap au dos donne un premier pic sur Z positif** (`DetectionConfig.backTapSign = +1`). Les axes d'Android placent Z sortant de l'écran, vers l'utilisateur : un choc reçu au dos pousse le téléphone dans ce sens. Un tap sur l'écran (frappe au clavier) part dans l'autre sens et reste rejeté.
- **200 Hz, sans `HIGH_SAMPLING_RATE_SENSORS`** : c'est le plafond autorisé sans permission depuis Android 12 et la valeur demandée par `AndroidSensorStream`. Les tests de rejeu passent à 200 Hz, quelle que soit la phase du tap par rapport à l'échantillonnage. Demander plus exigerait une permission de plus (SPEC §0 règle 3) sans bénéfice mesuré.
- Un rejeu des traces synthétiques **décimées à 100 Hz** a été essayé puis écarté : le tap synthétique est une oscillation pure de 50 Hz, échantillonnée à 100 Hz pile sur sa fréquence de Nyquist ; selon la phase, ses pics tombent entre deux échantillons et le tap disparaît. Ce cas dégénéré est propre aux signaux synthétiques. Il confirme seulement qu'il faut demander la fréquence la plus haute permise, et que l'émulateur (100 Hz) ne sert pas à juger la détection.
- **Seuils par défaut inchangés** (seuil 3 m/s², bruit 0,2 m/s², coupure 2 Hz) : les traces synthétiques passent toutes sans faux positif ni faux négatif, frappe, marche et prise en main comprises.

## Alternatives envisagées
- **`HIGH_SAMPLING_RATE_SENSORS`** : une permission de plus, visible dans F-Droid, pour un gain non démontré.
- **Ajuster les seuils sur les seules traces synthétiques** : elles sont construites pour respecter les critères ; les régler dessus ne dirait rien des vrais téléphones.

## Conséquences
- **À faire sur traces réelles** (TS-16 reste ouvert pour cela) : enregistrer au moins une trace par scénario sur le téléphone de Jérémy, les ajouter aux tests de rejeu, puis ajuster seuil, bruit, netteté, gyroscope et seuils de posture si l'un échoue, chaque ajustement par un ADR et dans `docs/detection.md`. Si de vrais taps sont manqués à 200 Hz, réévaluer `HIGH_SAMPLING_RATE_SENSORS` par un nouvel ADR.
- Si une trace réelle montrait un premier pic négatif pour un tap au dos (axes d'un appareil non conformes), seul `backTapSign` serait à changer.
