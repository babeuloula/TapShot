# 0002 — Tâches KSP une à une, hors du cache de build

- **Statut** : accepté
- **Date** : 2026-12-04
- **Ticket** : TS-1

## Contexte
Sur PhotoSwipe (son ADR 0021), deux tâches KSP lancées en même temps dans le même démon Gradle (`kspDebugKotlin` et `kspReleaseKotlin`) se gênaient : l'une finissait parfois sans fichier généré, les classes `Hilt_*` manquaient et la transformation Hilt échouait. KSP incrémental et les résultats KSP restaurés depuis le cache perdaient aussi des sources générées après un changement de branche.

## Décision
`applyKsp()` (`build-logic`, utilisé par `tapshot.android.hilt`) applique KSP, fait passer toutes ses tâches par un service partagé limité à un usage à la fois (`KspOneAtATime`) et les exclut du cache de build. `ksp.incremental=false` dans `gradle.properties`.

## Alternatives envisagées
- **Attendre le problème avant de s'en protéger** : il est intermittent, donc coûteux à diagnostiquer ; la protection est connue, testée et peu chère.
- **Désactiver le parallélisme de Gradle** : ralentirait tout le build pour une seule famille de tâches.

## Conséquences
- Builds un peu plus lents sur les tâches KSP (quelques secondes), mais déterministes en local comme en CI.
- À réévaluer quand KSP corrigera ces pertes de sources générées.
