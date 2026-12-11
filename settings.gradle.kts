// settings.gradle.kts — Catatan Keuangan (pipeline proof)
// Plugin + dependensi HANYA dari repo Maven lokal (maven-local/), karena
// proses Java di VM ini tidak bisa mengakses jaringan (sandbox other_tcp).
// Lihat PIPELINE.md.
pluginManagement {
    repositories {
        maven { url = uri("maven-local") }
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        maven { url = uri("maven-local") }
    }
}
rootProject.name = "catatan-keuangan"
include(":app")
