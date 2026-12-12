# PIPELINE.md — Build, release dry run, and production release

## 1. Continuous integration

Workflow: `.github/workflows/android-ci.yml`.

Runs on pull requests targeting `main` and pushes to `main`. It verifies unit tests, Room schema fixtures/migrations, debug APK compilation, and Android lint. The debug artifact is for development/testing only.

Environment: Ubuntu, Temurin JDK 21, Android SDK Platform 36 / Build Tools 36.0.0, Gradle Wrapper 9.9.3. GitHub Actions are pinned to immutable commit SHAs and Gradle uses the basic cache provider.

## 2. Release dry run (no production secrets)

Workflow: `.github/workflows/android-release-dry-run.yml`.

Runs on pull requests targeting `main`, pushes to `main`, and manual dispatch. It generates a random, disposable PKCS12 signing key on the hosted runner, then runs:

```bash
./gradlew --no-daemon --stacktrace :app:assembleRelease :app:bundleRelease
```

This exercises the actual release build type, including R8 minification and resource shrinking, without needing or reading any Actions secrets. It verifies the APK with `apksigner` and the AAB with `jarsigner`, and retains `mapping.txt` plus SHA-256 checksums.

Artifact name: `catatan-keuangan-release-dry-run-NOT-FOR-DISTRIBUTION` (14-day retention).

**The dry-run APK/AAB are signed with a throwaway key and MUST NEVER be installed as production updates, distributed to users, or uploaded to Play Console.** The dry run proves build/signature mechanics only; it does not validate the permanent signing identity or physical-device behavior.

## 3. Production release (owner-controlled secrets)

Workflow: `.github/workflows/android-release.yml`. It is manual-only (`workflow_dispatch`) and requires these repository Actions secrets:

- `RELEASE_KEYSTORE_BASE64`: base64-encoded bytes of the owner's permanent keystore.
- `KEYSTORE_PASSWORD`: keystore password.
- `KEY_ALIAS`: exact key alias.
- `KEY_PASSWORD`: private-key password.

No secret values belong in source, issues, pull requests, logs, or chat. Only the owner should create and custody the permanent signing identity and enter these values in GitHub Settings. Follow [RELEASE.md](RELEASE.md) for the complete one-time setup, backup, run, verification, and phone installation procedure.

The workflow validates required values, restores the keystore with restrictive file permissions, checks the alias/store password, builds APK + AAB, verifies the APK signature using `apksigner` and the AAB signature using `jarsigner`, and uploads the APK, AAB, R8 mapping, and SHA-256 checksums. It removes the keystore in an `always()` cleanup step. Artifact retention is 30 days.

A successful dry run is not evidence that production secrets exist or that a production-signed APK has been created. A production release exists only after this manual workflow succeeds and its real signing certificate is checked.

## 4. Versioning

Follow [VERSIONING.md](VERSIONING.md) for the mandatory versionCode/versionName policy. Never reuse a versionCode already distributed. CI dry runs do not require a version bump.

## 5. Local build

Requirements: JDK 21, Android SDK Platform 36, Build Tools 36.0.0.

```bash
./gradlew --no-daemon :app:testDebugUnitTest :app:assembleDebug :app:lintDebug
```

For a local release build, use only the owner's permanent keystore and the documented secret-safe environment setup. Do not put passwords on command lines or in shell history.

## 6. Security and release boundaries

- Do not commit `*.keystore`, `*.jks`, signing passwords, or base64 keystore data.
- The project debug key is not a production signing identity.
- The dry-run key is per-run, ephemeral, and never distributable.
- The production keystore must be backed up offline in at least two secure locations before the first production release.
- App data backup is intentionally disabled in Android backup/device-transfer rules. The app's encrypted `.ckbackup` export is the user-controlled recovery path.
- Room/SQLite data is not separately encrypted at rest yet. This remains a security limitation and must not be confused with encryption of exported backup files.
- CI does not replace physical-device tests: upgrade from a previous production install, camera/OCR, TalkBack, font scaling, process-kill recovery, backup/restore, and performance remain owner/release QA gates.
