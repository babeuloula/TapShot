# 0009 — Détails du détecteur de taps candidats

- **Statut** : accepté
- **Date** : 2026-12-04
- **Ticket** : TS-8

## Contexte
La SPEC (§3.2) fixe les critères d'un tap candidat (amplitude, netteté, dominance de Z, sens, gyroscope calme, période réfractaire de 80 ms) sans préciser où un choc commence et finit, ce que mesure le « calme » avant le premier tap (§3.3), ni la fréquence de coupure du filtre passe-haut. Le sens du choc au dos est confirmé par Jérémy (§16), mais pas son signe sur l'axe Z.

## Décision
- **Filtre passe-haut** du premier ordre (gravité estimée par un passe-bas, coefficient recalculé à chaque échantillon d'après l'écart réel des horodatages), **coupure à 2 Hz**. À 5 Hz, un tap échantillonné à 200 Hz perdait 13 % de son amplitude dès le premier échantillon (la gravité estimée suit le pic) ; à 2 Hz il en perd 6 %, et la gravité suit toujours un changement d'orientation en moins d'une demi-seconde.
- **Bornes d'un choc** : il commence quand |Z filtré| dépasse la moitié du seuil, finit quand il repasse dessous, ou quand le retour dépasse 40 ms (pic trop large). La montée se mesure du début au pic, le retour du pic à la fin.
- **Sens** : signe de la première excursion. Un tap au dos pousse le téléphone vers l'utilisateur, donc vers les Z positifs (`backTapSign = +1`, convention des axes d'Android). À confirmer sur traces réelles (TS-16) ; un changement de signe ne demande que de modifier `backTapSign`.
- **Période réfractaire** après **tout** choc qui atteint le seuil, retenu ou non : sans elle, la deuxième oscillation (positive) d'un tap sur l'écran passerait pour un tap au dos.
- **Gyroscope calme** : la norme du gyroscope reste sous 1,5 rad/s (valeur de départ) depuis 50 ms avant le début du choc jusqu'à sa fin. Sans aucun échantillon de gyroscope dans cette fenêtre, le critère est sauté (appareil sans gyroscope, détection dégradée).
- **Calme avant le premier tap** : le détecteur mesure la moyenne quadratique de la **norme 3 axes** du signal filtré sur les 300 ms qui précèdent le début du choc (`DetectedTap.precedingEnergy`). La norme plutôt que Z seul : la marche agite surtout l'axe Y. La calibration mesurera le bruit de fond de la même façon, pour que la comparaison avec `noiseFloor × 3` ait un sens.
- **Seuil par défaut 3 m/s², bruit de fond par défaut 0,2 m/s²** : valeurs de départ sans calibration, à ajuster sur traces (TS-16).

## Alternatives envisagées
- **`TYPE_LINEAR_ACCELERATION`** : écarté par la SPEC (absent ou en retard sur certains appareils).
- **Réfractaire seulement après un candidat retenu** : laisse passer les rebonds d'un tap sur l'écran.
- **Fenêtre de gyroscope après le choc** : imposerait d'attendre avant de décider ; la fenêtre avant + pendant suffit à reconnaître une manipulation.

## Conséquences
- Toute la logique est dans `TapCandidateDetector` (`:domain`), testée sur signaux synthétiques à 200 et 100 Hz, avec et sans gyroscope, à chaque phase d'échantillonnage.
- Les valeurs de départ (seuil, bruit, coupure, gyroscope, signe) seront revues avec les traces réelles, chacune par un ADR.
