# Production release runbook — Catatan Keuangan

This runbook is for the application owner. It deliberately contains no real credentials. Never send a keystore, password, or secret through chat, an issue, a pull request, or a repository commit.

## 1. Create the one permanent release keystore (once)

Create it on a trusted, owner-controlled computer with a current JDK. Choose strong unique passwords locally and keep them in an approved password manager. Do not reuse a debug/lab keystore. The release identity must remain stable for future updates.

From a private directory outside the repository:

```bash
umask 077
keytool -genkeypair -v \
  -keystore catatan-keuangan-release.p12 \
  -storetype PKCS12 \
  -alias keuangan \
  -keyalg RSA -keysize 3072 -validity 10000
```

Let keytool prompt interactively for passwords and certificate details. Do not put passwords in command arguments, shell history, scripts, or this repository. Record the alias exactly. Keep the keystore outside the project and never rename/replace it casually.

Inspect the certificate and fingerprint:

```bash
keytool -list -v -keystore catatan-keuangan-release.p12 -alias keuangan
```

Record the SHA-256 certificate fingerprint in the owner's secure release record. This fingerprint is the identity expected on future updates.

## 2. Back up the keystore

Before configuring CI, make at least two independent encrypted backups on separate secure offline media/locations. Verify that each backup can be read and that its SHA-256 file hash matches the original. Keep passwords separate from the keystore backups. Restrict access to the owner and establish a recovery procedure.

Loss of this identity can prevent ordinary sideloaded updates and may jeopardize future store updates. Do not create a replacement key as a workaround.

## 3. Configure the four GitHub Actions secrets

On GitHub, open repository **Settings → Secrets and variables → Actions → New repository secret**. Add exactly:

| Secret name | Value |
|---|---|
| `RELEASE_KEYSTORE_BASE64` | Base64 encoding of the exact keystore file bytes |
| `KEYSTORE_PASSWORD` | Keystore password |
| `KEY_ALIAS` | Exact alias (the example above uses `keuangan`) |
| `KEY_PASSWORD` | Private-key password |

Generate the base64 value locally without printing it to a shared terminal/log. On Linux:

```bash
base64 -w 0 catatan-keuangan-release.p12
```

Copy the output directly into the GitHub secret field. On macOS use `base64 < catatan-keuangan-release.p12 | tr -d '\\n'`. Do not commit the output or save it in repository files. Confirm all four secret names exist; GitHub does not expose secret values for later reading.

## 4. Run the release workflow

1. Ensure the release PR is reviewed and merged by the repository owner/team.
2. Follow `VERSIONING.md`; confirm versionCode exceeds every previously distributed build.
3. Confirm the release dry-run workflow passed on the exact release commit.
4. Open **Actions → Android Release APK → Run workflow** on `main`.
5. Wait for the run to complete successfully. A missing secret, invalid keystore, incorrect alias/password, R8 failure, or signature verification failure must block distribution.
6. Download artifact `catatan-keuangan-production-release`.

The workflow builds both APK and AAB, verifies the APK with Android `apksigner`, verifies the AAB JAR signature, and retains `mapping.txt` and `SHA256SUMS.txt`.

## 5. Verify the downloaded artifact

Extract the ZIP locally. Verify checksums from the extracted directory:

```bash
sha256sum -c SHA256SUMS.txt
```

Verify the APK signature:

```$ANDROID_HOME/build-tools/36.0.0/apksigner verify --verbose --print-certs app-release.apk```

Compare the signer certificate SHA-256 fingerprint with the fingerprint recorded when the permanent keystore was created. Do not distribute if it differs. Keep the APK/AAB, mapping file, checksum file, workflow run URL, commit SHA, version, and certificate fingerprint together in the secure release record. Treat mapping.txt as sensitive operational material; do not publish it publicly.

## 6. Install and test on a physical phone

For direct APK sideload testing, enable installation from the chosen file source temporarily, transfer the verified APK, and install it. With Android platform-tools:

```bash
adb install app-release.apk
```

For an update test on a phone that already has a prior **production-signed** build:

```bash
adb install -r app-release.apk
```

Do not uninstall the existing app to make an update test pass: uninstalling normally deletes local app data. A debug-signed installation cannot be upgraded in place by a release-signed APK because the signing certificates differ. If the phone currently has a debug build, export and verify an encrypted in-app backup first; then plan the clean install/restore test explicitly.

On the phone, verify launch, login, existing data preservation after upgrade, transaction create/edit/delete, wallet balances, backup and restore, camera permission, receipt camera/OCR, offline operation, TalkBack, larger font scale, process-kill/relaunch recovery, and responsiveness. Record device model, Android version, test result, and any defects. CI cannot perform these physical-device checks.

## 7. Choose the distribution channel

- **Sideload/private distribution:** distribute the verified APK through a controlled channel. Provide the SHA-256 checksum and update instructions. Future APK updates must use the same signing identity.
- **Google Play:** use the AAB and complete Play Console app setup, signing configuration, policy/data-safety declarations, testing track, and review. Decide deliberately whether to use Play App Signing; understand the distinction between the upload key and Play app-signing key before the first upload. Do not assume the local APK certificate will equal the Play-delivered APK certificate if Play App Signing is enabled.

The owner must choose the channel; this repository change does not publish anything.

## 8. Important boundaries

- The CI dry-run artifact is explicitly **NOT FOR DISTRIBUTION** and signed with a disposable key.
- Only a successful manual production workflow using the permanent owner keystore can create the production-signed artifact.
- Artifact retention is finite (30 days). Download and archive release evidence securely.
- The app's Android backup/device-transfer rules exclude local data. The app's encrypted `.ckbackup` export is the recovery mechanism.
- Local Room/SQLite data is not separately encrypted at rest yet. That is a known security limitation, not something this release workflow fixes.
