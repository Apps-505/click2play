import io.gitlab.arturbosch.detekt.Detekt

// Tests sur émulateur de la version release, réduite par R8 : celle que les utilisateurs installent.
// Lancés dans leur propre processus, sans rien partager avec l'application testée.
plugins {
    alias(libs.plugins.android.test)
    alias(libs.plugins.detekt)
    alias(libs.plugins.ktlint)
}

android {
    namespace = "com.leclaude.click2play.releasetest"
    compileSdk {
        version =
            release(37) {
                minorApiLevel = 1
            }
    }

    defaultConfig {
        minSdk = 31
        targetSdk = 37
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        create("release") {
            isDebuggable = true
            signingConfig = signingConfigs.getByName("debug")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    targetProjectPath = ":app"
    experimentalProperties["android.experimental.self-instrumenting"] = true
}

androidComponents {
    beforeVariants { it.enable = it.buildType == "release" }
}

detekt {
    buildUponDefaultConfig = true
    config.setFrom(rootProject.file("config/detekt/detekt.yml"))
    source.setFrom(files("src"))
}

// Longueur des écrans Compose : seuil différent, donc seconde passe, lancée par « detekt ».
val detektCompose =
    tasks.register<Detekt>("detektCompose") {
        description = "Limite la longueur des fonctions Compose."
        group = "verification"
        config.setFrom(rootProject.file("config/detekt/detekt-compose.yml"))
        setSource(files("src"))
        // Résultat dans la console : les rapports restent ceux de « detekt ».
        reports {
            html.required.set(false)
            xml.required.set(false)
            txt.required.set(false)
            sarif.required.set(false)
            md.required.set(false)
        }
    }
tasks.named("detekt") { dependsOn(detektCompose) }

ktlint {
    version.set(libs.versions.ktlint)
    android.set(true)
}

dependencies {
    implementation(libs.androidx.test.core)
    implementation(libs.androidx.test.runner)
    implementation(libs.androidx.test.ext.junit)
    implementation(libs.truth)
}
