# TapShot

Application Android qui prend une **capture d'écran quand on tape 2 ou 3 fois au dos du téléphone**. Le geste est reconnu par l'accéléromètre et le gyroscope ; la capture passe par un service d'accessibilité volontairement bridé. TapShot ne demande ni Internet, ni le téléphone, ni les notifications : rien ne sort du téléphone.

> Projet en cours de développement (version alpha). La spécification complète est dans [`SPEC.md`](SPEC.md).

## Installer

Télécharger le dernier `tapshot-vX.Y.Z.apk` depuis la [page des releases](https://github.com/babeuloula/TapShot/releases), l'ouvrir sur le téléphone (Android 10 ou plus) et autoriser l'installation depuis cette source, puis activer le service (ci-dessous). Publier une release : [`docs/release.md`](docs/release.md). F-Droid : bientôt ([`docs/fdroid.md`](docs/fdroid.md)).

## Construire

### Prérequis

- **JDK 17**. Sur macOS avec Homebrew : `brew install openjdk@17`, puis `export JAVA_HOME=/opt/homebrew/opt/openjdk@17`.
- **SDK Android** (installé avec [Android Studio](https://developer.android.com/studio)). Le fichier `local.properties`, non commité, indique son emplacement : `sdk.dir=/Users/<vous>/Library/Android/sdk`.
- Un téléphone sous **Android 10** (API 29) ou plus récent.

Gradle est fourni par le wrapper (`./gradlew`) : rien d'autre à installer.

### Commandes

```bash
./gradlew assembleDebug   # APK de développement dans app/build/outputs/apk/debug/
./gradlew installDebug    # l'installe sur le téléphone branché (débogage USB activé)
./gradlew test quality    # tests et contrôles de qualité
```

La version de développement ajoute les outils développeur : l'enregistreur de traces (icône « TapShot traces ») et le mini graphe du signal dans la zone de test.

## Activer le service

Au premier lancement, TapShot explique pourquoi il a besoin d'un service d'accessibilité et ouvre les réglages : **Accessibilité → Applications installées → TapShot**, puis activer. L'application passe seule à la suite dès que le service tourne. Si TapShot est encore soumis à l'optimisation de la batterie, une étape facultative propose de l'en exclure (certains constructeurs arrêtent sinon le service) : elle ouvre la liste d'Android, sans demander de permission, et peut être passée.

Sur Android 13 et plus, une application installée hors d'un store (APK, F-Droid…) est grisée dans ces réglages. L'écran d'activation guide alors : essayer une fois d'activer TapShot (Android affiche « Paramètre restreint »), ouvrir **Infos de l'appli** (bouton de l'écran), menu **⋮** en haut à droite, **Autoriser les paramètres restreints**, confirmer, puis activer le service.

## Utiliser

- **Écran principal** : l'état du geste (actif, en pause, service à activer), l'interrupteur général, le choix 2 taps / 3 taps, la sensibilité, la vibration et les garde-fous : le geste est ignoré pendant un appel, en poche, posé à plat et écran verrouillé (chacun désactivable ; « indisponible » si le téléphone n'a pas le capteur).
- **Calibrer le geste** : 3 secondes immobile, 5 fois le geste, puis 3 essais pour vérifier. Sans calibration, des valeurs par défaut sont utilisées. Après un passage de 2 à 3 taps (ou l'inverse), l'application propose de recalibrer.
- **Essayer le geste** : la zone de test montre chaque tap, la progression, le geste reconnu ou le garde-fou qui l'a bloqué, sans prendre de capture.

## Tuile des réglages rapides

Ajoutez la tuile « TapShot » à vos réglages rapides pour mettre le geste en pause d'un appui (jeu, film…), et le réactiver. Elle suit l'interrupteur de l'application ; si le service est désactivé, elle l'indique et un appui ouvre TapShot.

## Permissions, et pourquoi

| Accès | Pourquoi |
|---|---|
| Vibration (`VIBRATE`) | Vibrer quand le geste est reconnu. **Seule permission demandée** ; une tâche du build (`checkReleaseManifestPermissions`) refuse toute autre. |
| Service d'accessibilité (activé par vous) | La seule façon pour une application de prendre une capture d'écran. Bridé : il ne lit jamais l'écran. |
| Accéléromètre, gyroscope, proximité | Reconnaître le geste et les garde-fous. Aucune permission nécessaire. |

Ni Internet, ni téléphone, ni notifications, ni stockage, ni service au premier plan, ni démarrage au boot.

## Confidentialité

TapShot n'a pas accès à Internet et ne demande qu'une permission, la vibration. Le service d'accessibilité ne lit jamais l'écran et ne reçoit aucun événement : il demande seulement la capture à Android, qui l'enregistre dans son dossier habituel. Les capteurs (accéléromètre, gyroscope, proximité) ne demandent aucune permission et ne sont écoutés que lorsque l'écran est allumé et le geste activé. L'écran « À propos et confidentialité » de l'application reprend tout cela.

## Documentation

Voir [`docs/`](docs/README.md) : guide pour les néophytes, architecture, détection du geste (algorithme, seuils, enregistrer et rejouer une trace), tests et décisions ([ADR](docs/decisions/README.md)).

## Licence

[Apache 2.0](LICENSE).
