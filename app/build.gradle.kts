// Module application : point d'entrée Android, UI, service d'accessibilité et assemblage DI (SPEC §5.4).
plugins {
    alias(libs.plugins.tapshot.android.application)
    alias(libs.plugins.tapshot.android.hilt)
    alias(libs.plugins.tapshot.android.compose)
    alias(libs.plugins.tapshot.android.robolectric)
}

android {
    namespace = "fr.babeuloula.tapshot"

    defaultConfig {
        applicationId = "fr.babeuloula.tapshot"
        versionCode = 1
        versionName = "0.0.0-dev"
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
        }
    }
}

dependencies {
    implementation(project(":domain"))
    // :data n'est utilisé que pour le câblage DI (règle vérifiée par le test d'architecture, TS-6).
    implementation(project(":data"))

    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)

    testImplementation(libs.junit4)
    testImplementation(libs.androidx.compose.ui.test.junit4)
}
