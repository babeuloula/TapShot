// Module données : implémentations Android des ports du domaine (SPEC §5.3).
plugins {
    alias(libs.plugins.tapshot.android.library)
    alias(libs.plugins.tapshot.android.hilt)
}

android {
    namespace = "fr.babeuloula.tapshot.data"
}

dependencies {
    implementation(project(":domain"))

    testImplementation(libs.junit4)
}
