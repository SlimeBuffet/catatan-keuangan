# DATABASE-ENCRYPTION-PLAN.md

**Project:** Catatan Keuangan Android  
**Audit date:** 12 December 2026  
**Status:** Design plan — not implemented or enabled  
**Current database:** Room v3, catatan-keuangan.db

## 1. Executive decision

The live Room database is currently a plaintext SQLite database in Android app-private storage. Android's application sandbox and device-level encryption are useful protections, but they are not the same as application-level database encryption.

The selected candidate for a controlled implementation spike is:

- SQLCipher for Android Community Edition 4.21.0 (stable as of this audit).
- AndroidX SQLite 2.7.0.
- Room 2 integration through SQLCipher's SupportOpenHelperFactory.
- A random database passphrase generated locally and wrapped by an Android Keystore AES-GCM key.
- A copy-based plaintext-to-encrypted conversion using sqlcipher_export.
- A durable file-based migration journal and a recoverable rename/swap sequence.

The old android-database-sqlcipher library is deprecated; the long-term replacement is sqlcipher-android. SQLCipher Android supports Room 2 through SupportOpenHelperFactory, loads its native library explicitly with System.loadLibrary("sqlcipher"), and supports Android API 23+ including both ARM ABIs currently configured by this project. [Official replacement and Room 2 integration](https://github.com/sqlcipher/sqlcipher-android) · [Deprecation notice](https://github.com/sqlcipher/android-database-sqlcipher).

**Do not add SQLCipher to the active application dependency graph or switch the production database filename until the migration and recovery tests below pass.** A successful dependency resolution or APK build is not sufficient evidence that an existing user's database can be migrated safely.

## 2. Current state and constraints

- Room database version is 3. Version 3 adds restore_journal for recoverable restore of Room data and DataStore settings.
- The current production file name remains catatan-keuangan.db.
- Room migrations 1→2 and 2→3 must remain registered and non-destructive.
- The current project builds with compileSdk 36, targetSdk 36, and minSdk 26.
- Android backup and device-to-device extraction are disabled. The database encryption key must therefore be treated as local-device key material, not as a portable backup credential.
- User backup files remain independently encrypted with the existing AES-256-GCM backup envelope. Database encryption must not replace or weaken that portability mechanism.
- The project must preserve current wallet balances, transactions, transfers, profiles, categories, budgets, bills/payments, debts/payments, savings goals/deposits, price history, Room version, and restore journal state.

### Current release facts

The SQLCipher Android release page marks 4.21.0 as Latest and 5.0.0-rc as a pre-release. Version 5's release candidate includes AEAD AES-256-GCM and breaking changes; it must not be treated as a stable production dependency. [SQLCipher Android releases](https://github.com/sqlcipher/sqlcipher-android/releases).

Zetetic's current Community integration guide lists net.zetetic:sqlcipher-android:4.21.0 and androidx.sqlite:sqlite:2.7.0. [Community integration](https://www.zetetic.net/sqlcipher/sqlcipher-for-android-community/).

There is a platform constraint to verify before dependency adoption: SQLCipher Android 4.18.0 announced a compileSdk 37 requirement. This project is currently on SDK 36. The exact aar-metadata.properties of the chosen 4.21.0 artifact must be inspected in CI; do not assume SDK 36 remains sufficient. [4.18.0 release note](https://github.com/sqlcipher/sqlcipher-android/releases). If 4.21.0 requires API 37, the SQLCipher implementation branch must separately install and validate Android 17 SDK / matching Build Tools, while keeping targetSdk = 36 until Android 17 behavior has been tested.

## 3. Key hierarchy and storage

### 3.1 Key generation

1. Generate a cryptographically random 32-byte SQLCipher database passphrase using SecureRandom.
2. Generate or retrieve a versioned AES-256 key in AndroidKeyStore.
3. Wrap the SQLCipher passphrase with AES/GCM/NoPadding using a fresh 96-bit nonce for each wrap operation.
4. Persist only a small versioned key envelope in the app's noBackupFilesDir, not in Room, DataStore, JSON backup, logs, analytics, crash reports, or a static constant.
5. Authenticate the envelope using AAD containing the application ID, logical database name, and key-envelope version.
6. Keep key bytes in memory only as long as needed, avoid logging them, and zero mutable byte arrays after the SQLCipher helper has taken ownership.

Android Keystore keeps key material outside the app process and can enforce cryptographic operations through the secure environment where supported. Hardware-backed protection is device-dependent and must not be promised on every Android device. [Android Keystore](https://developer.android.com/privacy-and-security/keystore) · [Keystore security features](https://source.android.com/docs/security/features/keystore/features).

### 3.2 Separation of credentials

- Do not derive the database key from the user's login password or PIN. Those credentials may be changed, upgraded, or reset independently of the local database.
- Do not reuse the .ckbackup password as a database key.
- Do not store a plaintext SQLCipher passphrase in DataStore, SharedPreferences, the manifest, Gradle properties, source code, or a static constant.
- Do not upload the Android Keystore key or local key envelope to cloud storage or Git.
- Do not export local device key material in a backup.

### 3.3 Recovery consequences

Database encryption introduces a real recovery boundary:

- If the Keystore wrapping key and local envelope remain available, the app can open the encrypted database after restart.
- If the wrapping key is permanently invalidated or the envelope is lost/corrupt, the existing encrypted database cannot be decrypted by asking the user for their account password.
- The supported recovery path in that case is a previously exported .ckbackup plus its user-selected backup password, or another explicitly supported recovery method designed and tested before release.
- The UI must explain this limitation before enabling encryption and must encourage a successful encrypted backup first.

## 4. Plaintext-to-encrypted migration protocol

Zetetic documents migration by creating a new encrypted database and copying the complete source database with sqlcipher_export. This function copies schema objects and data; it does not update SQLite user_version, so that value must be handled and verified separately. [SQLCipher plaintext conversion guide](https://www.zetetic.net/sqlcipher/encrypting-plaintext-databases/) · [SQLCipher API reference](https://www.zetetic.net/sqlcipher/sqlcipher-api/).

### 4.1 Preflight

Before touching the existing file:

1. Run the application's normal encrypted backup export and verify that the result can be decrypted and parsed.
2. Run SQLite PRAGMA integrity_check on the plaintext database.
3. Capture a migration manifest: source file size, Room user_version, table names, row counts for every financial table, and selected financial invariants (wallet balances, transaction sums, payment history counts).
4. Check available internal storage for the source database, WAL/SHM files, encrypted temporary database, and a rollback copy. Abort cleanly if the safety margin is insufficient.
5. Gate all application writes and close every Room/database connection. Do not migrate while another repository or screen can continue writing.

### 4.2 Export to a new encrypted file

1. Create a new unique temporary output path in the same app-private filesystem as the final database.
2. Open the existing plaintext database through the supported SQLCipher Android database API without supplying a key.
3. Attach a new SQLCipher database using the newly generated database passphrase.
4. Execute SELECT sqlcipher_export('encrypted') through an API that actually executes the SELECT and drains/checks its result. Do not swallow exceptions from this operation.
5. Detach the encrypted database and close both connections.
6. Open the temporary result with the SQLCipher key and run integrity/schema checks.
7. Verify Room schema version is still 3, and compare the migration manifest (table names, counts, selected aggregates, restore-journal state) to the plaintext source.

The exact Android API call sequence must be proven with an instrumentation test against SQLCipher Android 4.21.0; the SQLCipher core documentation describes the SQL operation, but does not by itself prove the correct wrapper API behavior.

### 4.3 Recoverable installation / swap

Use a small file-based migration journal under noBackupFilesDir, written atomically (temporary file + fsync + rename). Suggested states:

- PREPARED: encrypted key envelope exists; original plaintext DB is intact.
- ENCRYPTED_TEMP_VALIDATED: temporary encrypted DB has passed integrity and Room-open checks.
- ORIGINAL_RENAMED: original database and its sidecar files are preserved under a versioned rollback name.
- ENCRYPTED_INSTALLED: encrypted database is at the canonical path and opens successfully.
- COMPLETE: encrypted startup succeeded and cleanup may proceed.

Recovery must inspect the journal and the actual files rather than trust the last recorded phase alone. The code must never delete the only verified copy.

Do not perform filesystem renames while any Room handle or SQLite connection remains open. WAL and SHM handling must be explicitly tested; checkpoint and close all connections before the swap. Keep temp and final paths on the same filesystem so rename semantics can be tested.

The plaintext rollback copy may only be removed after:
- encrypted database opens through the production Room builder;
- Room migration/version validation passes;
- integrity checks pass;
- row-count and financial invariant checks match;
- a new encrypted user backup has been created and verified;
- the next normal startup succeeds.

Deleting a file is not a guarantee of forensic erasure on flash storage. Do not claim secure erasure of old plaintext blocks.

## 5. Application startup and restore integration

- Database encryption initialization must occur before any Room flow or DAO query opens the canonical database.
- The existing startup readiness gate must be extended so it resolves: encryption migration journal → key-envelope validation → encrypted database open → Room restore journal replay → normal seeding → UI readiness.
- If encryption migration recovery fails, do not silently fall back to opening a plaintext database or create a fresh empty database at the canonical path.
- If key material is unavailable, present a clear recovery screen that explains the encrypted local database cannot be opened and offers restore from a valid backup after explicit confirmation.
- The Room restore_journal continues to handle cross-store Room/DataStore restore. It is separate from the filesystem-level encryption migration journal; do not conflate their states.
- Restoring a .ckbackup into an encrypted database must write through the active encrypted Room connection. It must not create a plaintext intermediate database.

## 6. Required test matrix before enabling encryption

### Automated tests

- Empty install creates an encrypted database and can create/read a profile.
- Existing Room v1 → v2 → v3 plaintext installation upgrades and then encrypts without losing rows.
- Existing Room v2 → v3 plaintext installation upgrades and then encrypts without losing rows.
- Current Room v3 plaintext installation encrypts and reopens after simulated process death at each migration phase.
- Encrypted DB rejects missing, incorrect, truncated, or tampered key envelopes.
- A valid encrypted database cannot be opened by standard SQLite without the key.
- Failed encryption export leaves the original plaintext database intact and usable.
- A process death after original rename or encrypted install resumes or rolls back without a zero-data state.
- Low-storage preflight aborts before renaming/deleting source data.
- WAL/SHM files are not lost, double-applied, or imported into the wrong database.
- Existing .ckbackup export/import remains portable and encrypted; restoring a backup on a second clean device generates a new local SQLCipher key.
- Database/table row counts, wallet balances, transaction ledger invariants, debt payments, bill payments, savings deposits, price history, and app profile/session state remain consistent.
- Robolectric tests cover orchestration where possible; native SQLCipher, actual file operations, and process-kill behavior require Android emulator/device instrumentation tests.

### Device matrix

At minimum test:
- Android API 26 minimum supported device/emulator.
- Android 13/14/15/16 devices or emulator images used by QA.
- Android 17/API 37 preview after SDK/toolchain alignment.
- arm64-v8a and armeabi-v7a packaging (both are current app ABI filters).
- cold start, force-stop/restart, low storage, app update, backup restore, wrong key, key invalidation, and app reinstall/recovery scenarios.

## 7. Licensing and supply-chain requirements

The Community Edition is distributed from Maven Central. The SQLCipher Android license is BSD-style; binary redistribution must reproduce the copyright notice, conditions and disclaimer in the documentation and/or other distribution materials. Add the exact license text to the app's third-party notices and any required in-app/legal surface before bundling the library. [Official license](https://github.com/sqlcipher/sqlcipher-android/blob/master/LICENSE) · [Community Edition distribution](https://www.zetetic.net/sqlcipher/sqlcipher-for-android-community/).

Pin the exact artifact version, record its checksum/provenance, inspect the AAR metadata and native ABIs, and include it in dependency/license/security audits. Do not adopt the deprecated android-database-sqlcipher package.

## 8. Rollout and release decision

Do not enable SQLCipher for existing installations in a single unconditional startup switch.

Recommended rollout:
1. Add the library behind an internal-only migration entry point in a separate implementation commit.
2. Build and run the instrumentation migration harness on copied v1/v2/v3 fixtures and real-device backups.
3. Test interruption and rollback at every journal state.
4. Run performance and memory profiling on minimum supported hardware.
5. Ship a controlled migration build with a verified backup requirement, visible recovery flow, and a tested support procedure.
6. Only after the migration has demonstrated safe recovery, make encrypted database creation the default for new installs.
7. Retain a tested import-from-backup recovery route for lost local keys.

**Release gate:** do not mark the app production-ready while the live database is plaintext, and do not turn on SQLCipher until migration, key recovery, cross-store restore interaction, and real-device process-death tests all pass.

## 9. Official source register (checked 12 December 2026)

- SQLCipher Android releases: https://github.com/sqlcipher/sqlcipher-android/releases
- SQLCipher Android integration README (Room 2 / SupportOpenHelperFactory): https://github.com/sqlcipher/sqlcipher-android
- Community Edition version / AndroidX SQLite dependency: https://www.zetetic.net/sqlcipher/sqlcipher-for-android-community/
- Plaintext database conversion via sqlcipher_export: https://www.zetetic.net/sqlcipher/encrypting-plaintext-databases/
- SQLCipher API details and user_version note: https://www.zetetic.net/sqlcipher/sqlcipher-api/
- Android Keystore: https://developer.android.com/privacy-and-security/keystore
- SQLCipher Android license: https://github.com/sqlcipher/sqlcipher-android/blob/master/LICENSE
