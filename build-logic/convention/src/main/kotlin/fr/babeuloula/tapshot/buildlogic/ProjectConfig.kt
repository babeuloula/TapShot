package fr.babeuloula.tapshot.buildlogic

/**
 * Valeurs de configuration partagées par tous les modules (SPEC §7).
 * Une seule source de vérité : les modules ne répètent jamais ces nombres.
 */
object ProjectConfig {
    /**
     * Android 10 (SPEC §16) : la capture par le service d'accessibilité
     * (`GLOBAL_ACTION_TAKE_SCREENSHOT`) existe depuis Android 9.
     */
    const val MIN_SDK = 29

    /** Dernière API stable (Android 17), maximum supporté par AGP 9.5. */
    const val COMPILE_SDK = 37

    /**
     * Version mineure de l'API de compilation : Android 17 QPR2 (37.2), dernière stable. Les
     * bibliothèques Compose de la BOM 2026.12 exigent au moins la 37.1.
     */
    const val COMPILE_SDK_MINOR = 2

    /** Cible alignée sur la dernière API stable. */
    const val TARGET_SDK = 37

    /**
     * Seules permissions que l'application peut demander (SPEC §0 règle 3, §13) : la vibration du
     * retour haptique. Toute autre, même ajoutée par une bibliothèque, fait échouer `quality`.
     */
    val ALLOWED_PERMISSIONS: List<String> = listOf("android.permission.VIBRATE")

    /** Version de JVM minimale requise par AGP 9.5. */
    const val JVM_VERSION = 17

    /** Runner des tests instrumentés (`src/androidTest`), fourni par `androidx.test:runner`. */
    const val TEST_INSTRUMENTATION_RUNNER = "androidx.test.runner.AndroidJUnitRunner"
}
