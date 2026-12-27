import io.gitlab.arturbosch.detekt.Detekt

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    alias(libs.plugins.room)
    alias(libs.plugins.detekt)
    alias(libs.plugins.ktlint)
    alias(libs.plugins.kover)
    alias(libs.plugins.roborazzi)
}

// Version : nom dans gradle.properties (remplacé par l'étiquette Git lors d'une Release),
// code fourni par le CI (nombre de commits, toujours croissant) pour que les mises à jour s'installent.
val appVersionName: String = providers.gradleProperty("appVersionName").get()
val appVersionCode: Int = providers.gradleProperty("appVersionCode").map(String::toInt).getOrElse(1)

// Clé de test : fournie par la CI (Secrets GitHub) via des variables d'environnement.
val debugKeystorePath: String? = System.getenv("DEBUG_KEYSTORE_PATH")

// Clé de publication, propre à click2play : fournie par la CI (Secrets GitHub) via des variables d'environnement.
// En leur absence, la version release n'est pas signée.
val releaseKeystorePath: String? = System.getenv("RELEASE_KEYSTORE_PATH")

// Tests sur émulateur de la version release (module releasetest) : signée avec la clé de test, pour s'installer.
val testSignedRelease: Boolean = providers.gradleProperty("testSignedRelease").isPresent

android {
    namespace = "com.leclaude.click2play"
    compileSdk {
        // Android 17.1 : exigé par les bibliothèques Compose récentes.
        version =
            release(37) {
                minorApiLevel = 1
            }
    }

    defaultConfig {
        applicationId = "com.leclaude.click2play"
        minSdk = 31
        targetSdk = 37
        versionCode = appVersionCode
        versionName = appVersionName

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        // Clé de test fixe, fournie par la CI (Secrets GitHub DEBUG_KEYSTORE_*), jamais committée :
        // une nouvelle version s'installe par-dessus l'ancienne sans désinstallation.
        // Sans ces variables (machine locale, PR Dependabot), la clé de debug générée par la machine est utilisée.
        // Ne sert qu'aux versions de test ; une publication exige une clé secrète distincte.
        if (debugKeystorePath != null) {
            getByName("debug") {
                storeFile = file(debugKeystorePath)
                storePassword = System.getenv("DEBUG_KEYSTORE_PASSWORD")
                keyAlias = "androiddebugkey"
                keyPassword = System.getenv("DEBUG_KEYSTORE_PASSWORD")
            }
        }
        if (releaseKeystorePath != null) {
            create("release") {
                storeFile = file(releaseKeystorePath)
                storePassword = System.getenv("RELEASE_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("RELEASE_KEY_ALIAS")
                keyPassword = System.getenv("RELEASE_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("debug")
        }
        release {
            if (releaseKeystorePath != null) {
                signingConfig = signingConfigs.getByName("release")
            } else if (testSignedRelease) {
                signingConfig = signingConfigs.getByName("debug")
            }
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }

    sourceSets {
        // Emojis générés (tools/emojis), à part des autres ressources.
        getByName("main") { res.directories.add("src/main/res-emoji") }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }

    testOptions {
        unitTests.isReturnDefaultValues = true
        // Robolectric (tests d'écran) a besoin des ressources Android.
        unitTests.isIncludeAndroidResources = true
    }

    lint {
        // Les avertissements bloquent la compilation : ils sont corrigés au fil de l'eau.
        warningsAsErrors = true
        abortOnError = true
        checkDependencies = false
        // Mises à jour de bibliothèques : gérées par Dependabot, pas par le lint.
        // Dessins longs des emojis générés : voir lint.xml.
        lintConfig = file("lint.xml")
        disable += setOf("GradleDependency", "NewerVersionAvailable", "AndroidGradlePluginVersion")
    }
}

kotlin {
    compilerOptions {
        // En CI (variable CI=true), un avertissement du compilateur est une erreur ; pas en compilation locale.
        allWarningsAsErrors.set(providers.environmentVariable("CI").map(String::toBoolean).orElse(false))
    }
}

detekt {
    buildUponDefaultConfig = true
    config.setFrom(rootProject.file("config/detekt/detekt.yml"))
    // Tous les jeux de sources, y compris les tests instrumentés (androidTest).
    source.setFrom(files("src"))
    parallel = true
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
    // Moteur ktlint figé dans le catalogue de versions : un même code donne toujours le même verdict.
    version.set(libs.versions.ktlint)
    android.set(true)
    // Le style est décrit dans .editorconfig.
    filter {
        exclude("**/build/**")
    }
}

roborazzi {
    // Images de référence versionnées avec le code.
    outputDir.set(file("src/test/screenshots"))
}

kover {
    reports {
        filters {
            excludes {
                // Code généré (Room) et points d'entrée Android sans logique.
                classes(
                    "*_Impl*",
                    "*.BuildConfig",
                    "*ComposableSingletons*",
                )
                annotatedBy("androidx.compose.ui.tooling.preview.Preview")
            }
        }
        verify {
            rule {
                // Niveau atteint : à relever quand la couverture monte, jamais à baisser.
                minBound(72)
            }
        }
    }
}

room {
    schemaDirectory("$projectDir/schemas")
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.service)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.navigation.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    debugImplementation(libs.androidx.compose.ui.tooling)

    implementation(libs.androidx.glance.appwidget)

    implementation(libs.androidx.media3.exoplayer)

    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    implementation(platform(libs.koin.bom))
    implementation(libs.koin.android)
    implementation(libs.koin.compose.viewmodel)

    implementation(libs.kotlinx.coroutines.android)
    // Aligne kotlinx.serialization (utilisée par Navigation et par room-testing) sur une seule version :
    // sans cela, l'APK de test hérite d'une version trop ancienne et MigrationTestHelper plante.
    implementation(platform(libs.kotlinx.serialization.bom))
    implementation(libs.reorderable)

    testImplementation(libs.junit)
    testImplementation(libs.truth)
    testImplementation(libs.turbine)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(platform(libs.koin.bom))
    testImplementation(libs.koin.test)

    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.ext.junit)
    testImplementation(libs.roborazzi)
    testImplementation(libs.roborazzi.compose)
    testImplementation(libs.roborazzi.junit.rule)
    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.test.manifest)

    androidTestImplementation(libs.androidx.test.core)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.room.testing)
    androidTestImplementation(libs.truth)
    androidTestImplementation(libs.kotlinx.coroutines.test)
}
