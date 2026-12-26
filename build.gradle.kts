// Proje seviyesi build dosyasi.
// Not: Bu dosyadaki plugin surumleri, bu projenin yazildigi tarihte (Aralik 2026)
// bilinen son kararli surumlerle uyumlu secildi. Android Studio ilk ac Gradle
// sync yaptiginda, IDE "Upgrade Assistant" uzerinden daha yeni surumler
// onerebilir; bu normaldir, kabul edebilirsin.

plugins {
    id("com.android.application") version "8.7.2" apply false
    id("org.jetbrains.kotlin.android") version "2.0.21" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.0.21" apply false
    id("com.google.devtools.ksp") version "2.0.21-1.0.28" apply false
}

tasks.register("clean", Delete::class) {
    delete(rootProject.layout.buildDirectory)
}
