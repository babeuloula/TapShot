// Module données : implémentations Android des ports du domaine (SPEC §5.3).
plugins {
    alias(libs.plugins.tapshot.android.library)
    alias(libs.plugins.tapshot.android.hilt)
    alias(libs.plugins.tapshot.android.robolectric)
}

android {
    namespace = "fr.babeuloula.tapshot.data"
}

dependencies {
    implementation(project(":domain"))
    implementation(libs.androidx.datastore.preferences)

    testImplementation(libs.junit4)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.androidx.test.core)
    // Signaux synthétiques et fakes du domaine (SPEC §10).
    testImplementation(testFixtures(project(":domain")))

    // Tests instrumentés sur appareil ou émulateur : ./gradlew :data:connectedDebugAndroidTest
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.kotlinx.coroutines.test)
}
