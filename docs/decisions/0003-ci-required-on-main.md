# 0003 — CI GitHub Actions obligatoire avant tout merge sur main

- **Statut** : accepté
- **Date** : 2026-12-04
- **Tickets** : TS-1, TS-2

## Contexte
TS-2 demande une CI qui détecte toute régression à chaque push (Android Lint, ktlint, detekt, tests unitaires, `assembleRelease` non signé), avec cache Gradle et rapports publiés. Jérémy fait merger chaque PR dès que la CI est verte, sans revue intermédiaire pendant l'alpha : la CI est donc la seule barrière avant `main`. PhotoSwipe a déjà rencontré et réglé ces questions (son ADR 0004 et PS-132).

## Décision
- **Un seul job** « Quality, unit tests and debug build » (`.github/workflows/ci.yml`), sur chaque PR et chaque push sur `main` : tests des scripts Python, puis une seule invocation `./gradlew test quality assembleDebug assembleRelease --continue`, pour que Gradle parallélise et remonte toutes les erreurs d'un coup.
- **Cache Gradle** par `gradle/actions/setup-gradle`, écrit seulement par `main`, lu seul par les PR.
- **Rapports** : résumé JUnit dans le run, et un artefact `reports` (journal du build, rapports de tests, ktlint, detekt et Lint) gardé 7 jours, que le run soit vert ou rouge.
- **Dépréciations** : relevées dans le journal (`scripts/deprecation_report.py`, compilation Kotlin hors cache par `.github/ci/kotlin-warnings.init.gradle.kts`), en avertissements et en un commentaire de PR mis à jour à chaque push. Elles ne bloquent pas.
- **Ruleset « main: CI required »** : le job est un check obligatoire, `main` ne peut être ni supprimée ni réécrite par un force push. Aucune revue exigée, contournement possible par un administrateur en cas d'urgence. Les PR se mergent en merge commit et leurs branches sont supprimées au merge.

## Alternatives envisagées
- **Plusieurs jobs (qualité, tests, build) en parallèle** : chacun recompile le projet de zéro ; une seule invocation Gradle parallélisée est plus rapide et plus simple à exiger dans le ruleset.
- **Protection de branche « classique »** : GitHub recommande désormais les rulesets.
- **Bloquer sur les dépréciations** : elles viennent souvent des plugins (detekt, ktlint-gradle) et non du code ; les rendre bloquantes empêcherait de merger pour des raisons hors de notre contrôle.

## Conséquences
- Une PR ne peut être fusionnée que si sa CI est verte.
- Le ruleset référence le nom du job : renommer le job sans mettre à jour le ruleset bloque toutes les PR. Il s'inspecte avec `gh api repos/babeuloula/TapShot/rulesets`.
- Tout nouveau check (tests d'architecture, vérification du manifeste, nouveau module) s'ajoute à ce job dans la PR qui l'introduit.
