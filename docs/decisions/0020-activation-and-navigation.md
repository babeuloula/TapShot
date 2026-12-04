# 0020 — Parcours d'activation et navigation typée

- **Statut** : accepté
- **Date** : 2026-12-04
- **Ticket** : TS-20

## Contexte
La SPEC (§4.1) affiche l'activation « au premier lancement et tant que le service n'est pas actif », avec un retour automatique quand le service tourne ; l'écran principal (§4.2) signale lui-même un service désactivé « avec un lien vers l'activation ». La SPEC (§5.4) prévoit la navigation Compose avec routes typées.

## Décision
- **Navigation Compose 2.10, routes typées** (`@Serializable`, plugin de sérialisation de Kotlin) : `HomeDestination`, `ActivationDestination` (`ui/navigation`). Les noms `XxxDestination` évitent la confusion avec les composables `XxxRoute`.
- **Premier écran** (`AppViewModel`, choisi une seule fois au lancement) : l'activation tant que le parcours n'a jamais abouti (`onboarding_done` faux) et que le service ne tourne pas ; sinon l'accueil. Après le premier succès, un service arrêté ou désactivé ne force plus l'activation : l'accueil le signale et propose « Activer le service ».
- **Retour automatique** : dès que le service tourne, `ActivationViewModel` enregistre `onboarding_done` (`CompleteOnboarding`) puis l'accueil remplace l'activation dans la pile (`popUpTo … inclusive`), même si l'utilisateur est encore dans les réglages. L'état est relu à chaque `ON_RESUME`.
- **Réglages d'Android** : `Settings.ACTION_ACCESSIBILITY_SETTINGS`, avec repli sur les réglages généraux si un constructeur a retiré l'écran (`openSystemSettings`).

## Alternatives envisagées
- **Porte d'activation qui masque toute l'interface** (comme `MediaAccessGate` de PhotoSwipe) : contraire au §4.2, qui laisse l'accueil accessible avec un service désactivé une fois le premier lancement passé.
- **Ramener l'application au premier plan dès l'activation** : l'utilisateur est dans les réglages d'Android ; le faire revenir de force serait brutal.

## Conséquences
- Les écrans suivants (calibration, zone de test, à propos) s'ajoutent comme destinations du même graphe.
- Lint (AGP 9.5) plante en analysant un test qui cite dans `@UninstallModules` un module Hilt de `:data` : `MainActivityTest` ne remplace donc que l'état du service (`ServiceModule`, de `:app`) et garde les vrais réglages DataStore.
