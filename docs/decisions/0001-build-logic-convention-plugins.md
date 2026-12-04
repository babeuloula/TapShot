# 0001 — Conventions Gradle partagées dans un build inclus `build-logic`, outillage repris de PhotoSwipe

- **Statut** : accepté
- **Date** : 2026-12-04
- **Ticket** : TS-1

## Contexte
TS-1 demande trois modules (`:app`, `:data`, `:domain`), un version catalog, des conventions Gradle, Hilt + KSP, ktlint et detekt. PhotoSwipe, l'autre projet Android de Jérémy, a déjà tranché ces questions (ses ADR 0001, 0003 et 0021) et sert de référence de qualité pour TapShot.

## Décision
- Un **build inclus `build-logic/`** (module `convention`) expose des plugins de convention écrits en Kotlin : `tapshot.android.application`, `tapshot.android.library`, `tapshot.jvm.library`, `tapshot.android.hilt` (KSP + Hilt) et `tapshot.quality` (ktlint + detekt + tâche `quality`, appliqué d'office par les trois conventions de module). Les valeurs partagées (SDK 29/37, JVM 17) vivent dans `ProjectConfig`. Chaque convention est testée (`ProjectBuilder`), tests reliés à la tâche racine `test`.
- **Qualité** reprise de PhotoSwipe : ktlint 1.8 par `org.jlleitschuh.gradle.ktlint`, style `ktlint_official` (`.editorconfig`) ; detekt 1.23.8 (dernière stable, son Kotlin interne isolé de celui du projet), règles ajustées et justifiées dans `config/detekt/detekt.yml`, dont la KDoc obligatoire sur l'API publique dès le départ (SPEC §12) ; Android Lint bloquant avec `MissingTranslation` en erreur.
- **Versions** : les dernières stables vérifiées le 2026-12-04 sur Google Maven, Maven Central et services.gradle.org (Gradle 9.9.3 avec somme de contrôle du wrapper, AGP 9.5.3, KSP 2.3.15, Hilt 2.61), **sauf Kotlin** : 2.4.21 et non 2.5.0. Hilt 2.61 embarque une `kotlin-metadata-jvm` qui refuse les métadonnées 2.5 (« maximum supported version is 2.4.0 ») : le build de `:app` échoue en 2.5.0.

## Alternatives envisagées
- **`buildSrc`** : toute modification invalide le cache de tout le build ; Gradle et Google recommandent un build inclus.
- **Blocs `subprojects {}`** : couplage implicite entre modules, incompatible avec l'isolation de projet.
- **Kotlin 2.5.0 avec kapt pour Hilt, ou forcer une `kotlin-metadata-jvm` plus récente** : kapt est déprécié et lent ; forcer une dépendance interne de Hilt est fragile. On attend une version de Hilt compatible.

## Conséquences
- Un nouveau module s'écrit en quelques lignes ; un réglage commun se change à un seul endroit.
- Passer à Kotlin 2.5 dès qu'une version de Hilt le supporte (le build de `:app` le dira immédiatement).
- Avec Gradle 9.9, detekt 1.23 et ktlint-gradle déclenchent deux avertissements de dépréciation internes (`ReportingExtension.file`, `Configuration.setVisible`), relevés par la CI sans bloquer (ADR 0003). Ils viennent des plugins, pas de notre code : à surveiller avant Gradle 10.
- Les conventions Compose et Robolectric arrivent avec les tickets qui en ont besoin (TS-3), comme nouveaux plugins de `build-logic`.
