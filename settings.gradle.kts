// Public repositories make clean-clone builds reproducible. Keep maven-local
// as an optional cache for the offline development pipeline documented in PIPELINE.md.
pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
        maven { url = uri("maven-local") }
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        maven { url = uri("maven-local") }
    }
}

rootProject.name = "catatan-keuangan"
include(":app")
