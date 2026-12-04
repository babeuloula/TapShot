# 0019 — État du service d'accessibilité : publié par le service, repli sur les réglages

- **Statut** : accepté
- **Date** : 2026-12-04
- **Ticket** : TS-19

## Contexte
L'application doit savoir si le geste peut fonctionner (SPEC §5.5, §14) : service désactivé, désactivé pendant que l'application est ouverte, ou tué par le système alors qu'il est activé. La SPEC prévoit un état en mémoire publié par le service, avec repli sur `Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES`, rafraîchi au retour dans l'application. Elle cite aussi un « mode test » (zone de test, TS-25).

## Décision
- Trois états (`ServiceState`, domaine) : **`DISABLED`** (absent des réglages d'accessibilité), **`STOPPED`** (activé mais pas connecté : tué par le système, une optimisation de batterie, un arrêt forcé), **`RUNNING`** (connecté).
- `AndroidServiceStatusRepository` (`:app`, port `ServiceStatusRepository`) combine l'état publié par le service (`AccessibilityConnection.attached`, même processus) et la liste des services activés, lue sans permission, relue à chaque changement du réglage (`ContentObserver` : service désactivé pendant que l'application est ouverte) et à chaque `refresh()`. Les deux formes, longue et courte, des noms de composants sont reconnues.
- L'accueil (`HomeViewModel`) demande une relecture à chaque `ON_RESUME` (`LifecycleEventEffect`) et affiche l'état ; c'est le premier écran relié à Hilt (`MainActivity` est `@AndroidEntryPoint`).
- Le **mode test** arrivera avec la zone de test (TS-25), là où il sert.
- En debug, l'enregistreur de traces a sa propre tâche (`taskAffinity`) : sans elle, l'icône de TapShot ramenait l'enregistreur resté ouvert.

## Alternatives envisagées
- **`AccessibilityManager.getEnabledAccessibilityServiceList`** : liste les services activés **et** liés, mais ne distingue pas « activé » de « arrêté », et ses rappels dépendent de la version d'Android.
- **Relecture seulement au retour dans l'application** : rate la désactivation pendant que l'application est ouverte (SPEC §14).

## Conséquences
- L'activation (epic 6) et la tuile (epic 9) s'appuient sur le même port.
- Vérification manuelle : un outil qui passe par l'accessibilité (`uiautomator dump`) suspend les autres services le temps de son travail ; l'application affiche alors justement « arrêté ». Préférer des captures d'écran pour observer l'état sur l'émulateur.
