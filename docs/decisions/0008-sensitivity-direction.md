# 0008 — Sens du curseur de sensibilité

- **Statut** : accepté
- **Date** : 2026-12-04
- **Ticket** : TS-7

## Contexte
La SPEC (§3.4) décrit la sensibilité comme « un curseur à 5 crans appliquant un multiplicateur au seuil (0,7 / 0,85 / 1 / 1,2 / 1,4) ». Lus dans l'ordre des crans, ces multiplicateurs feraient monter le seuil quand on pousse le curseur : plus de « sensibilité » rendrait le geste plus difficile à déclencher.

## Décision
Le cran 0 est le moins sensible (seuil × 1,4), le cran 2 le défaut (× 1), le cran 4 le plus sensible (× 0,7). Pousser le curseur vers la droite rend le geste plus facile à déclencher, comme l'attend l'utilisateur d'un réglage nommé « sensibilité ».

## Alternatives envisagées
- **Multiplicateurs dans l'ordre de la SPEC** : contre-intuitif pour l'utilisateur.
- **Renommer le réglage en « seuil »** : vocabulaire technique, contraire à la SPEC (§4.2).

## Conséquences
- `Sensitivity.thresholdMultiplier` porte ce sens ; l'écran principal (epic 8) affiche « moins sensible » à gauche et « plus sensible » à droite.
- La valeur enregistrée (`sensitivity_step`, 0 à 4, défaut 2) reste celle de la SPEC (§6).
