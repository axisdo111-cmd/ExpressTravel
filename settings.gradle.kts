/*
 * settings.gradle.kts — ORGANISATION DU PROJET
 *
 * Indique à Gradle où télécharger les outils et bibliothèques (dépôts),
 * le nom du projet et la liste de ses modules (ici un seul : app).
 */

// Dépôts où chercher les EXTENSIONS de Gradle (plugins)
pluginManagement {
    repositories {
        google()            // dépôt de Google (Android, AndroidX)
        mavenCentral()      // grand dépôt public de bibliothèques Java/Kotlin
        gradlePluginPortal()
    }
}
// Dépôts où chercher les BIBLIOTHÈQUES du code
dependencyResolutionManagement {
    // interdit aux modules de déclarer leurs propres dépôts : tout est centralisé ici
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}
rootProject.name = "ExpressTravel"
include(":app") // le module de l'application (dossier app/)
