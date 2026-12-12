// Android application module for Catatan Keuangan.
 // Dependency versions are pinned centrally in gradle/libs.versions.toml.
 // Release signing is configured only from environment variables; see RELEASE.md.
import org.gradle.api.tasks.compile.JavaCompile
import org.gradle.api.tasks.InputDirectory
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.process.CommandLineArgumentProvider
import java.io.File
import org.gradle.api.tasks.testing.Test

plugins {
    alias(libs.plugins.android.application)
    // AGP 9.0+ includes built-in Kotlin support; do not apply kotlin.android.
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
}

android {
    namespace = "id.catatan.keuangan"
    compileSdk = 36
    buildToolsVersion = "36.0.0"

    defaultConfig {
        applicationId = "id.catatan.keuangan"
        minSdk = 26
        targetSdk = 36
        versionCode = 8 // Increment for every distributed release; see VERSIONING.md.
        versionName = "1.0.0"
        ndk {
            abiFilters += listOf("arm64-v8a", "armeabi-v7a")
        }
    }

    // Production identity is owner-managed and must never be committed.
    // The CI dry-run creates a disposable release.keystore on its runner.
    // The production workflow restores the owner's permanent keystore from Actions secrets.
    signingConfigs {
        create("release") {
            storeFile = file("../release.keystore")
            storePassword = System.getenv("KEYSTORE_PASSWORD")
            keyAlias = System.getenv("KEY_ALIAS") ?: "keuangan"
            keyPassword = System.getenv("KEY_PASSWORD")
        }
        // Stable project debug key for development/CI only; never production signing.
        getByName("debug") {
            storeFile = file("../debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
    }

    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("debug")
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfig = signingConfigs.getByName("release")
        }
    }

    testOptions {
        unitTests.isIncludeAndroidResources = true
    }

    lint {
        checkReleaseBuilds = false
        abortOnError = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlin {
        compilerOptions {
            jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
        }
    }
    buildFeatures {
        compose = true
    }
}

dependencies {
    implementation(platform(libs.compose.bom))
    implementation(libs.material3)
    implementation(libs.material.icons.extended)
    implementation(libs.activity.compose)
    implementation(libs.core.ktx)
    implementation(libs.startup.runtime)
    implementation(libs.exifinterface)

    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)
    kspTest(libs.room.compiler)
    implementation(libs.navigation.compose)
    implementation(libs.lifecycle.runtime.compose)
    implementation(libs.lifecycle.viewmodel.compose)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.mlkit.text.recognition)
    implementation(libs.camera.core)
    implementation(libs.camera.camera2)
    implementation(libs.camera.lifecycle)
    implementation(libs.camera.view)
    implementation(libs.datastore.preferences)

    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.mockk)
    testImplementation(libs.roborazzi)
    testImplementation(libs.ui.test.junit4)
    testImplementation(libs.roborazzi.compose)
}

// Room: generate Kotlin code and keep the schema output reproducible.
class RoomSchemaArgProvider(
    @get:InputDirectory
    @get:PathSensitive(PathSensitivity.RELATIVE)
    val schemaDir: File
) : CommandLineArgumentProvider {
    override fun asArguments(): Iterable<String> =
        listOf("room.schemaLocation=${schemaDir.path}")
}

ksp {
    arg("room.generateKotlin", "true")
    arg(RoomSchemaArgProvider(File(projectDir, "schemas")))
}

// Keep javac in-process; do not fork Gradle worker daemons.
afterEvaluate {
    tasks.withType<JavaCompile>().configureEach {
        options.isFork = false
    }
}

tasks.register("printDebugUnitTestRuntimeClasspath") {
    val testTask = tasks.named<Test>("testDebugUnitTest")
    doLast {
        val cp = testTask.get().classpath
        val out = layout.buildDirectory.file("tmp/junit-classpath.txt").get().asFile
        out.parentFile.mkdirs()
        out.writeText(cp.files.joinToString("\n") { it.absolutePath } + "\n")
        println("[printDebugUnitTestRuntimeClasspath] ${cp.files.size} files -> $out")
    }
}

tasks.withType<Test>().configureEach {
    maxHeapSize = "2g"
    maxParallelForks = 1
    forkEvery = 1
    testLogging {
        events("passed", "failed", "skipped")
        exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
        showExceptions = true
        showCauses = true
        showStackTraces = true
        showStandardStreams = false
    }
}
