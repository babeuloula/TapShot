# 0010 — Détails de la reconnaissance de séquence

- **Statut** : accepté
- **Date** : 2026-12-04
- **Ticket** : TS-9

## Contexte
La SPEC (§3.3) décrit la machine à états `TapSequenceRecognizer` sans préciser ce que voit la zone de test pendant le cooldown, si un tap trop tardif qui fait repartir la séquence doit lui aussi être précédé de calme, ni comment la zone de test apprend qu'une séquence a été abandonnée.

## Décision
- Les intervalles se mesurent **de pic à pic**.
- Pendant le **cooldown**, les chocs ne produisent **aucun** événement, pas même `TapCandidate` : la vibration et l'animation de capture ne doivent pas allumer la zone de test.
- Un tap **trop rapide** (< `minGap`) est ignoré sans événement : c'est en pratique un rebond tardif du tap précédent.
- Un tap qui **fait repartir** la séquence (intervalle > `maxGap`) est traité comme un premier tap : il n'ouvre la séquence que si le téléphone était calme avant lui. Il reste visible comme `TapCandidate`.
- Un tap qui arrive pendant un mouvement est aussi un `TapCandidate` visible, sans progression : la zone de test montre qu'il a été vu mais pas compté.
- **Abandon** : appelé à chaque échantillon, `onTime` émet `SequenceProgress(count = 0)` dès que `maxGap` s'est écoulé sans le tap suivant, pour que la zone de test remette sa progression à zéro.

## Alternatives envisagées
- **Laisser passer les candidats pendant le cooldown** : la zone de test s'allumerait à chaque capture, sans rapport avec le geste.
- **Exiger le calme seulement au tout premier tap** : un tap isolé pendant la marche, suivi d'un vrai geste plus tard, ouvrirait une séquence en mouvement.

## Conséquences
- Le service et la zone de test reçoivent les mêmes événements ; seul `GestureDetected` déclenche une action.
- `onTime` doit être appelé régulièrement : le pipeline (TS-10) l'appelle à chaque échantillon.
