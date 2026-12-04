plugins {
    `kotlin-dsl`
}

kotlin {
    jvmToolchain(17)
}

dependencies {
    // compileOnly : les plugins AGP, Kotlin, Compose, KSP, Hilt, ktlint et detekt sont fournis à l'exécution par le build principal.
    compileOnly(libs.android.gradlePlugin)
    compileOnly(libs.kotlin.gradlePlugin)
    compileOnly(libs.ksp.gradlePlugin)
    compileOnly(libs.hilt.gradlePlugin)
    compileOnly(libs.compose.gradlePlugin)
    compileOnly(libs.ktlint.gradlePlugin)
    compileOnly(libs.detekt.gradlePlugin)

    testImplementation(libs.android.gradlePlugin)
    testImplementation(libs.kotlin.gradlePlugin)
    testImplementation(libs.ksp.gradlePlugin)
    testImplementation(libs.hilt.gradlePlugin)
    testImplementation(libs.compose.gradlePlugin)
    testImplementation(libs.ktlint.gradlePlugin)
    testImplementation(libs.detekt.gradlePlugin)
    testImplementation(platform(libs.junit.bom))
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
}

tasks.test {
    useJUnitPlatform()
}

gradlePlugin {
    plugins {
        register("androidApplication") {
            id = libs.plugins.tapshot.android.application.get().pluginId
            implementationClass = "fr.babeuloula.tapshot.buildlogic.AndroidApplicationConventionPlugin"
        }
        register("androidLibrary") {
            id = libs.plugins.tapshot.android.library.get().pluginId
            implementationClass = "fr.babeuloula.tapshot.buildlogic.AndroidLibraryConventionPlugin"
        }
        register("androidHilt") {
            id = libs.plugins.tapshot.android.hilt.get().pluginId
            implementationClass = "fr.babeuloula.tapshot.buildlogic.AndroidHiltConventionPlugin"
        }
        register("androidCompose") {
            id = libs.plugins.tapshot.android.compose.get().pluginId
            implementationClass = "fr.babeuloula.tapshot.buildlogic.AndroidComposeConventionPlugin"
        }
        register("androidRobolectric") {
            id = libs.plugins.tapshot.android.robolectric.get().pluginId
            implementationClass = "fr.babeuloula.tapshot.buildlogic.AndroidRobolectricConventionPlugin"
        }
        register("quality") {
            id = libs.plugins.tapshot.quality.get().pluginId
            implementationClass = "fr.babeuloula.tapshot.buildlogic.QualityConventionPlugin"
        }
        register("jvmLibrary") {
            id = libs.plugins.tapshot.jvm.library.get().pluginId
            implementationClass = "fr.babeuloula.tapshot.buildlogic.JvmLibraryConventionPlugin"
        }
    }
}
