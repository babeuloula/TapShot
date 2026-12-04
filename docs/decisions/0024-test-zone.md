# 0024 — Zone de test

- **Statut** : accepté
- **Date** : 2026-12-04
- **Ticket** : TS-25

## Contexte
La SPEC (§4.5) veut un écran qui montre en direct chaque tap, la progression de la séquence, le geste reconnu ou le garde-fou qui l'a bloqué, avec le service en mode test, et un mini graphe du signal Z en debug. Les événements peuvent venir du service (qui les produit déjà, ADR 0011) ou d'une détection propre à l'écran.

## Décision
- **Détection propre à l'écran** : use case `TryGesture` (domaine), même chaîne que le service (`GesturePipeline`, réglages et garde-fous actuels, vrai état du téléphone), sans réponse au geste. Elle tourne même quand le geste est en pause ou le service désactivé : c'est là qu'on cherche pourquoi un geste ne marche pas. Le service, lui, reste en mode test (`HoldTestMode`, ADR 0023).
- **Signal Z** : sur demande, `TryGesture` émet aussi l'axe Z filtré de chaque échantillon (`TrialEvent.Signal`), tiré du même flux que la détection : les capteurs ne sont écoutés qu'une fois par l'écran. Le ViewModel garde les 2 dernières secondes et redessine 20 fois par seconde.
- **Debug seulement** : `DeveloperOptions(signalGraph)`, fourni par un `DeveloperOptionsModule` dans chaque variante (`true` en debug, `false` en release), testé dans les deux.
- **Issues affichées** : geste reconnu, bloqué (garde-fou nommé), séquence abandonnée ; effacées au premier tap de la séquence suivante. Compteur des gestes reconnus depuis l'ouverture.

## Alternatives envisagées
- **Relayer les événements du service** (bus en mémoire) : rien ne s'affiche quand le service est désactivé ou arrêté, précisément quand on a besoin de comprendre ; et un canal de plus entre le service et l'interface.
- **`BuildConfig.DEBUG`** : demande d'activer `buildConfig` pour un seul booléen, et ne se remplace pas dans les tests ; l'injection par variante se teste dans les deux variantes.

## Conséquences
- Pendant la zone de test, l'écran et le service écoutent les capteurs en même temps, comme pendant la calibration.
- Les libellés des garde-fous (`gate_*`) servent aussi aux réglages (epic 8).
