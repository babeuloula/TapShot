# 0021 — Étape facultative de l'optimisation de la batterie

- **Statut** : accepté
- **Date** : 2026-12-04
- **Ticket** : TS-22

## Contexte
La SPEC (§4.1) ajoute au parcours d'activation une étape facultative : exclure TapShot de l'optimisation de la batterie, pour qu'un constructeur agressif n'arrête pas le service (§14), **sans** la permission `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`. Le parcours d'activation (ADR 0020) repart vers l'accueil dès que le service tourne : une étape placée sur le même écran que l'accessibilité ne serait jamais vue par qui active le service en premier.

## Décision
- **Seconde étape du parcours**, après le service : quand le service tourne, `ActivationViewModel` enregistre `onboarding_done`, puis lit l'optimisation. TapShot déjà exclu : retour direct à l'accueil. Encore optimisé : l'écran passe à l'étape `ActivationStep.BATTERY`.
- **Passable** : « Passer cette étape » termine le parcours ; une fois TapShot exclu, l'écran le dit et propose « Continuer ». L'état est relu à chaque retour dans l'application (`ON_RESUME`), seulement pendant cette étape.
- **Sans permission** : `Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS` ouvre la liste d'Android, où l'utilisateur choisit TapShot lui-même. L'état se lit par `PowerManager.isIgnoringBatteryOptimizations`, qui ne demande rien.
- **Port du domaine** `BatteryOptimizationStatus` (`isExempt()`), implémenté par `AndroidBatteryOptimizationStatus` (`:data`), lu par le use case `IsExemptFromBatteryOptimization`. Une lecture ponctuelle suffit : Android ne signale pas ce changement, et l'utilisateur ne le fait que depuis les réglages, d'où il revient.

## Alternatives envisagées
- **`ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`** (boîte de dialogue directe) : exige la permission `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`, interdite par la SPEC (§0) et refusée par la liste blanche des permissions (ADR 0005).
- **Section sur l'écran d'accessibilité** : invisible pour qui active le service d'abord, à cause du retour automatique.
- **Étape obligatoire** : la SPEC la veut facultative ; beaucoup de téléphones n'arrêtent pas le service.

## Conséquences
- Un utilisateur qui passe l'étape ne la revoit pas dans le parcours ; l'écran principal (epic 8) pourra la reproposer si le service est arrêté.
- `MainActivityTest` couvre les deux chemins de bout en bout : TapShot exclu (accueil direct) et optimisé (étape puis « Passer »).
