/*
 * build.gradle.kts (racine) — VERSIONS DES OUTILS DE CONSTRUCTION
 *
 * Déclare les extensions de Gradle et leur version, sans les appliquer ici (apply false) :
 * c'est le module app/ qui les utilise.
 *   - Android Gradle Plugin (AGP) 9.5.2 : sait fabriquer une application Android
 *     (et intègre la compilation Kotlin) ;
 *   - plugin Compose 2.4.21 : même numéro que la version de Kotlin utilisée.
 */
plugins {
    id("com.android.application") version "9.5.2" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.4.21" apply false
}
