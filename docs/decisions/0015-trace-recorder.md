# 0015 — Enregistreur de traces en debug, format CSV dans les fixtures du domaine

- **Statut** : accepté
- **Date** : 2026-12-04
- **Ticket** : TS-14

## Contexte
La SPEC (§10, niveau 2) veut un enregistreur de traces capteurs, debug seulement, qui exporte un CSV `type,timestamp_ns,x,y,z` étiqueté (scénario, gestes attendus, appareil) par la feuille de partage. Les mêmes traces seront relues par les tests de rejeu du domaine (TS-15). L'écran principal, qui donnera accès aux outils développeur, n'existe pas encore (epic 8), alors que Jérémy doit pouvoir enregistrer des traces dès l'alpha.

## Décision
- **Format** (`SensorTrace`, `SensorTraceCsv`, `TraceScenario`) dans les **fixtures de test du domaine** (`domain/src/testFixtures`, package `fixtures.trace`) : les tests du domaine les relisent, et l'app debug les écrit grâce à `debugImplementation(testFixtures(project(":domain")))`, comme les données de démo de PhotoSwipe. Rien de tout cela n'entre dans la release.
- En-tête en commentaires `# clé=valeur` (`scenario`, `tap_count`, `expected_gestures`, `device`), puis la ligne des colonnes, puis un échantillon par ligne ; nombres au format de Kotlin, indépendant de la langue. La proximité suit la convention 0/1 de l'ADR 0007.
- **Enregistreur** (`app/src/debug`, package `debug.trace`) : `TraceRecorderActivity` avec sa propre icône « TapShot traces » (accessible sans l'écran principal), `TraceRecorderViewModel` qui garde les échantillons en mémoire pendant l'enregistrement (une minute ≈ 24 000 échantillons), `TraceFileStore` qui écrit `files/traces/<scénario>-<date>.csv`, `FileProvider` debug qui ne partage que ce dossier. L'écran reste allumé pendant l'enregistrement (`keepScreenOn`, sans permission) : écran éteint, les capteurs s'arrêteraient.
- **Variantes** : les tests de `src/testRelease` sont activés et seuls lancés pour la release (`app/build.gradle.kts`) ; ils vérifient que les classes de l'enregistreur n'existent pas en release.

## Alternatives envisagées
- **Format dans `:domain` (production)** : il entrerait dans la release pour ne servir qu'en debug.
- **Module Gradle dédié aux outils** : une configuration de plus pour trois classes.
- **Écriture en continu dans le fichier** : inutile pour quelques minutes de capteurs, et plus complexe à tester.

## Conséquences
- Pour enregistrer une trace : installer la version debug, ouvrir « TapShot traces » (procédure dans `docs/detection.md`).
- L'absence du format des traces dans la release ne se teste pas en test unitaire (le classpath des tests contient les fixtures) : elle tient à la portée `debugImplementation`, vérifiée à la main dans l'APK (`dexdump`) lors de ce ticket.
- Quand l'écran principal existera, il donnera aussi accès à l'enregistreur en debug (SPEC §4.2).
