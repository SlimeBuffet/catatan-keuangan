# TOOLCHAIN.md — Catatan Keuangan Android

## 1. Pinned build environment

| Component | Version |
|---|---:|
| CI JDK | Temurin 21 |
| Gradle Wrapper | 9.9.3 |
| Android Gradle Plugin | 9.5.3 |
| Kotlin (AGP built-in) | 2.3.21 |
| KSP | 2.3.15 |
| compileSdk / targetSdk | 36 / 36 |
| Android Build Tools | 36.0.0 |
| minSdk | 26 |

Dependency versions are pinned in `gradle/libs.versions.toml`.

## 2. Local setup and debug verification

Install JDK 21 and Android SDK Platform 36 / Build Tools 36.0.0. From repository root:

```bash
./gradlew --no-daemon :app:testDebugUnitTest :app:assembleDebug :app:lintDebug
```

Debug APK: `app/build/outputs/apk/debug/app-debug.apk`. It is a development artifact, not a production release.

## 3. GitHub Actions

- `.github/workflows/android-ci.yml`: tests, Room schema checks, debug APK, lint.
- `.github/workflows/android-release-dry-run.yml`: real minified release APK + AAB builds signed using an ephemeral runner-only key; verifies both signatures; uploads mapping and checksums as NOT FOR DISTRIBUTION.
- `.github/workflows/android-release.yml`: manual production APK + AAB build using the owner's four Actions secrets; verifies signatures and retains mapping/checksums.

See `PIPELINE.md` and `RELEASE.md` for operational procedures. A dry-run success does not prove that the production keystore or secrets exist.

## 4. Release versioning

Follow `VERSIONING.md`. Increment versionCode for each distributed release and maintain semantic versionName. Never reuse a versionCode already distributed.

## 5. Limits

CI does not replace physical-device upgrade/install testing, camera/OCR testing, TalkBack, font scaling, process-kill recovery, backup/restore validation, or performance testing. Local Room/SQLite data is not separately encrypted at rest; exported backup files use AES-256-GCM. Android cloud backup and device-transfer backup are intentionally disabled.
