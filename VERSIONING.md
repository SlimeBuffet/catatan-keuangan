# Release versioning — Catatan Keuangan

This procedure is mandatory for every production release.

## Current baseline

- applicationId: `id.catatan.keuangan`
- Current repository baseline: `versionCode = 8`, `versionName = "1.0.0"`
- The next production release must use a versionCode strictly greater than every version already distributed. Never reuse a code, including after a failed or withdrawn release.

## Version policy

1. Increment `versionCode` by exactly one for each published release candidate that is distributed outside CI. CI dry runs do not require a version bump.
2. Use semantic `versionName`:
   - patch: bug/security fixes, e.g. 1.0.1;
   - minor: backward-compatible user-facing functionality, e.g. 1.1.0;
   - major: intentional incompatible product/data behavior, e.g. 2.0.0.
3. Update both values in `app/build.gradle.kts` in the same PR as the release changes.
4. Confirm the new code is greater than the highest code already uploaded to Play Console or otherwise distributed. Play Console is authoritative if it differs from Git.
5. Record the version, commit SHA, release date, signing certificate SHA-256, APK/AAB SHA-256, and distribution channel in the release record.
6. Never change the permanent signing identity for an update. A replacement key requires a separately planned, platform-supported key rotation/recovery path.

## Pre-release check

Run the PR CI and the release dry-run workflow. The dry-run proves the minified release variants build and that their temporary signatures verify; it does not produce a distributable artifact.

For the real release, use `.github/workflows/android-release.yml` only after the owner has created and backed up the permanent keystore and configured all four Actions secrets. Verify the real artifact's signer certificate and checksum before distribution.

Do not bump versions merely to make a CI dry run look like a release.
