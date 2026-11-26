/*
 * app/build.gradle.kts — RECETTE DE FABRICATION DE L'APPLICATION (Gradle, en Kotlin)
 *
 * Gradle est l'outil qui compile le code, assemble les ressources et produit l'APK.
 * Ce fichier lui dit : quel type de projet (application Android), avec quels réglages,
 * et quelles bibliothèques télécharger. Après modification : « Sync Now » dans Android Studio.
 */

// Extensions de Gradle utilisées (versions fixées dans le build.gradle.kts de la racine)
plugins {
    id("com.android.application")              // construire une application Android
    id("org.jetbrains.kotlin.plugin.compose")  // compilateur Jetpack Compose pour Kotlin
}

android {
    namespace = "com.perso.expresstravel" // paquet du code (classe R, BuildConfig…)
    compileSdk = 37                       // version d'Android utilisée pour compiler

    defaultConfig {
        applicationId = "com.perso.expresstravel" // identifiant unique sur le téléphone / Play Store
        minSdk = 26                               // Android 8.0 minimum
        targetSdk = 37                            // version d'Android pour laquelle l'app est testée
        versionCode = 1                           // numéro interne, à augmenter à chaque publication
        versionName = "1.0"                       // version affichée à l'utilisateur
    }

    buildTypes {
        // version « release » (publication) : code réduit et optimisé, ressources inutiles retirées
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
        }
    }
    compileOptions {
        // niveau de langage Java/Kotlin du code produit
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        compose = true // active Jetpack Compose
    }
}

// Bibliothèques externes, téléchargées automatiquement depuis Internet (Google / Maven Central)
dependencies {
    // BOM (« nomenclature ») : fixe en une ligne des versions compatibles de toutes les bibliothèques Compose
    val composeBom = platform("androidx.compose:compose-bom:2026.09.00")
    implementation(composeBom)
    implementation("androidx.core:core-ktx:1.19.1")                          // extensions Kotlin d'Android
    implementation("androidx.activity:activity-compose:1.13.0")              // setContent { } dans l'activité
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.11.1")  // ViewModel
    implementation("androidx.compose.ui:ui")                                 // base de Compose (Modifier, dessin…)
    implementation("androidx.compose.foundation:foundation")                 // listes, gestes, Canvas…
    implementation("androidx.compose.material3:material3")                   // composants Material (Text, Scaffold, AlertDialog…)
    implementation("androidx.compose.ui:ui-tooling-preview")                 // aperçus dans Android Studio
    debugImplementation("androidx.compose.ui:ui-tooling")                    // outils d'inspection (version debug seulement)

    testImplementation("junit:junit:4.13.2")                                 // tests automatiques (app/src/test)
}
