#!/usr/bin/env bash
# run-unit-tests.sh — Gerbang unit test PENGGANTI testDebugUnitTest (lihat PIPELINE.md §6.4).
#
#   tools/run-unit-tests.sh                  # verifikasi (golden Roborazzi)
#   ROBORAZZI_RECORD=1 tools/run-unit-tests.sh   # rekam ulang golden image
#
# Menjalankan sebelas kelas test (MoneyTest, ReceiptTest, BackupTest,
# FontFallbackTest, ThemeTokensTest, CategoryTest, SubcategoryTest,
# RobolectricSmokeTest, RoborazziSmokeTest, JollyLogoCrashTest,
# JollyLogoResourceTest) LANGSUNG dengan JUnitCore terhadap
# kelas hasil kompilasi Gradle yang sama. Lokasi kelas (AGP 9.5.3, Kotlin
# bawaan AGP): app/build/intermediates/built_in_kotlinc/debug(+UnitTest)/
# compileDebug(+UnitTest)Kotlin/classes — jalur lama
# app/build/tmp/kotlin-classes/debug(+UnitTest) dipakai sebagai fallback bila
# ada (AGP 8.x).
# Dipakai karena gerbang resmi `./tools/run-gradle.sh testDebugUnitTest` gagal
# deterministik di VM ini: worker JVM Gradle mati (NPE
# TestResultProcessor.completed, resultProcessor null) sebelum satu pun test
# berjalan — infrastruktur IPC loopback yang dicegat sandbox, bukan kegagalan
# assertion (lihat VERIFICATION.md §1a).
# Prasyarat: kelas test sudah terkompilasi — jalankan dulu
#   ./tools/run-gradle.sh compileDebugUnitTestKotlin
# (atau testDebugUnitTest, yang kompilasinya sukses walau worker-nya mati).
# R.jar butuh processDebugResources (ikut dalam assembleDebug).
# Keluar 0 hanya bila SEMUA test lolos; JUnitCore keluar non-zero bila ada gagal.
#
# Classpath (Gelombang 1, 2026-12-07): TIDAK lagi daftar jar manual — daftar
# itu cepat basi (288 koordinat). Sebagai gantinya script ini membaca
# app/build/tmp/junit-classpath.txt, yaitu file-file ter-resolve Gradle
# (debugUnitTestRuntimeClasspath) yang ditulis task
# printDebugUnitTestRuntimeClasspath (app/build.gradle.kts); AAR di dalamnya
# diekstrak classes.jar-nya. Berkas diregenerasi otomatis bila belum ada /
# lebih tua dari app/build.gradle.kts atau tools/roots-test.json.
# Robolectric jalan mode OFFLINE (Java di VM ini tidak bisa jaringan):
#   -Drobolectric.offline=true
#   -Drobolectric.dependency.dir=<proyek>/tools/robolectric-deps
# (berisi android-all-instrumented-15-robolectric-14663667-2-i7.jar,
# diunduh via curl; lihat tools/roots-test.README.md).
set -euo pipefail

PROJECT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
export JAVA_HOME="${JAVA_HOME:-/home/hatch/workspace/android-tooling/jdk17}"
# AGP 9.5.3 butuh Gradle ≥ 9.6.0 (code 6: Gradle 9.9.3). run-gradle.sh
# default-nya masih Gradle 8.11.1 lama — paksa 9.9.3 kecuali pemanggil
# sudah menentukan GRADLE_HOME sendiri.
export GRADLE_HOME="${GRADLE_HOME:-/home/hatch/workspace/android-tooling/gradle-9.9.3}"

# Lokasi kelas hasil kompilasi (berubah di AGP 9.5.3 — lihat header).
resolve_classes_dir() {
  local new_path="$1" old_path="$2"
  if [ -d "$new_path" ]; then echo "$new_path"; elif [ -d "$old_path" ]; then echo "$old_path"; else return 1; fi
}
MAIN_CLASSES="$(resolve_classes_dir \
  "$PROJECT_DIR/app/build/intermediates/built_in_kotlinc/debug/compileDebugKotlin/classes" \
  "$PROJECT_DIR/app/build/tmp/kotlin-classes/debug")" \
  || { echo "[run-unit-tests] KELAS BELUM ADA: kelas main — jalankan dulu ./tools/run-gradle.sh compileDebugUnitTestKotlin" >&2; exit 2; }
TEST_CLASSES="$(resolve_classes_dir \
  "$PROJECT_DIR/app/build/intermediates/built_in_kotlinc/debugUnitTest/compileDebugUnitTestKotlin/classes" \
  "$PROJECT_DIR/app/build/tmp/kotlin-classes/debugUnitTest")" \
  || { echo "[run-unit-tests] KELAS BELUM ADA: kelas test — jalankan dulu ./tools/run-gradle.sh compileDebugUnitTestKotlin" >&2; exit 2; }

# Direktori ekstraksi classes.jar dari AAR (idempoten, lihat di bawah).
CPDIR="$PROJECT_DIR/app/build/tmp/junit-compose-cp"
mkdir -p "$CPDIR"
# AAR -> classes.jar. AAR tanpa classes.jar (hanya resources/manifest)
# dilewati diam-diam — bukan error. Nama jar hasil disambiguasi dengan
# hash path AAR supaya dua AAR ber-basename sama tidak saling timpa.
extract_aar_abs() { # $1 = path AAR absolut, $2 = nama jar hasil
  local aar="$1" jar="$CPDIR/$2"
  if [ ! -f "$jar" ] || [ "$aar" -nt "$jar" ]; then
    if ! unzip -l "$aar" classes.jar >/dev/null 2>&1; then return 0; fi
    local tmp="$CPDIR/.tmp-extract"; rm -rf "$tmp"; mkdir -p "$tmp"
    unzip -o -q "$aar" classes.jar -d "$tmp"
    mv "$tmp/classes.jar" "$jar"; rmdir "$tmp"
  fi
}

RJAR="$PROJECT_DIR/app/build/intermediates/compile_and_runtime_r_class_jar/debug/processDebugResources/R.jar"
[ -f "$RJAR" ] || RJAR="$PROJECT_DIR/app/build/intermediates/compile_and_runtime_not_namespaced_r_class_jar/debug/processDebugResources/R.jar"
[ -f "$RJAR" ] || { echo "[run-unit-tests] R.jar BELUM ADA — jalankan dulu ./tools/run-gradle.sh assembleDebug" >&2; exit 2; }

# test_config.properties untuk Robolectric (dibaca RobolectricTestRunner dari
# classpath /com/android/tools/test_config.properties; lihat
# DefaultManifestFactory: kunci android_merged_manifest +
# android_custom_package + android_resource_apk). Tanpa berkas ini Robolectric
# memakai manifest default (package org.robolectric.default) dan assertion
# packageName gagal. AGP 8.5.2 tidak lagi membuat task generateDebugUnitTestConfig,
# jadi berkas ini dibuat di sini dari merged manifest hasil build. Regenerasi
# manifest bila belum ada / lebih tua dari AndroidManifest.xml sumber.
# android_resource_apk WAJIB ada: AndroidTestEnvironment.loadAppPackage
# hanya mem-parse PackageParser$Package dari APK; bila apkFile null, package
# aplikasi jatuh ke "org.robolectric.default" meski manifest sudah benar
# (terbukti: properti terbaca di sandbox, manifest valid, package tetap
# default sebelum kunci ini ditambah).
TESTCFG_DIR="$PROJECT_DIR/app/build/tmp/junit-test-config"
TESTCFG="$TESTCFG_DIR/com/android/tools/test_config.properties"
MANIFEST="$PROJECT_DIR/app/build/intermediates/merged_manifest/debug/processDebugMainManifest/AndroidManifest.xml"
DEBUG_APK="$PROJECT_DIR/app/build/outputs/apk/debug/app-debug.apk"
if [ ! -f "$MANIFEST" ] || [ "$PROJECT_DIR/app/src/main/AndroidManifest.xml" -nt "$MANIFEST" ]; then
  echo "[run-unit-tests] meregenerasi merged manifest (processDebugMainManifest) ..."
  "$PROJECT_DIR/tools/run-gradle.sh" processDebugMainManifest || exit $?
fi
if [ ! -f "$DEBUG_APK" ]; then
  echo "[run-unit-tests] APK debug belum ada — membangun (assembleDebug) ..."
  "$PROJECT_DIR/tools/run-gradle.sh" assembleDebug || exit $?
fi
mkdir -p "$(dirname "$TESTCFG")"
printf 'android_merged_manifest=%s\nandroid_custom_package=id.catatan.keuangan\nandroid_resource_apk=%s\n' "$MANIFEST" "$DEBUG_APK" > "$TESTCFG"

# Classpath test ter-resolve Gradle (lihat header). Regenerasi bila belum
# ada / lebih tua dari build.gradle.kts / roots-test.json.
CPFILE="$PROJECT_DIR/app/build/tmp/junit-classpath.txt"
if [ ! -f "$CPFILE" ] || [ "$PROJECT_DIR/app/build.gradle.kts" -nt "$CPFILE" ] || [ "$PROJECT_DIR/tools/roots-test.json" -nt "$CPFILE" ]; then
  echo "[run-unit-tests] meregenerasi $CPFILE (printDebugUnitTestRuntimeClasspath) ..."
  "$PROJECT_DIR/tools/run-gradle.sh" printDebugUnitTestRuntimeClasspath || exit $?
fi
[ -f "$CPFILE" ] || { echo "[run-unit-tests] classpath file hilang: $CPFILE" >&2; exit 2; }

CP="$TESTCFG_DIR:$MAIN_CLASSES"
CP="$CP:$TEST_CLASSES"
CP="$CP:$RJAR"
# android.jar (stub SDK, targetSdk 35) WAJIB ada di classpath: anotasi
# @Config Robolectric punya default application = android.app.Application,
# dan JUnitCore membaca anotasi itu di system classloader SEBELUM sandbox
# Robolectric dibuat — tanpa stub ini kedua kelas Robolectric gagal
# initializationError (TypeNotPresentException). Stub hanya dipakai di
# luar sandbox; di dalam sandbox Robolectric memakai android-all-instrumented
# yang asli. (Gradle menambahkan android.jar ini sendiri saat menjalankan
# testDebugUnitTest; di gerbang JUnitCore kita harus menambahkannya manual.)
# Bila agen revisi menaikkan targetSdk (mis. ke 36), sesuaikan angka 35 di sini.
ANDROID_HOME="${ANDROID_HOME:-/home/hatch/workspace/android-tooling/android-sdk}"
ANDROID_JAR="$ANDROID_HOME/platforms/android-35/android.jar"
[ -f "$ANDROID_JAR" ] || { echo "[run-unit-tests] android.jar BELUM ADA: $ANDROID_JAR" >&2; exit 2; }
CP="$CP:$ANDROID_JAR"
while IFS= read -r entry || [ -n "$entry" ]; do
  # (|| [ -n ... ]: baris terakhir file tanpa newline di akhir tetap dibaca —
  # tanpanya entri terakhir, byte-buddy-agent, pernah hilang diam-diam.)
  [ -n "$entry" ] || continue
  case "$entry" in
    *.aar)
      base="$(basename "$entry" .aar)"
      tag="$(printf '%s' "$entry" | sha1sum | cut -c1-8)"
      extract_aar_abs "$entry" "${tag}-${base}.jar"
      [ -f "$CPDIR/${tag}-${base}.jar" ] && CP="$CP:$CPDIR/${tag}-${base}.jar"
      ;;
    *)
      CP="$CP:$entry"
      ;;
  esac
done < "$CPFILE"

# Robolectric offline: jangan pernah mengunduh android-all saat test jalan
# (Java tidak bisa jaringan di VM ini). Golden Roborazzi direkam ulang
# hanya bila ROBORAZZI_RECORD=1.
# DEBUG_CP=1: tulis classpath final ke app/build/tmp/junit-cp-used.txt
# (untuk diagnosis tanpa mengubah perintah java).
if [ "${DEBUG_CP:-0}" = "1" ]; then printf '%s' "$CP" | tr ':' '\n' > "$PROJECT_DIR/app/build/tmp/junit-cp-used.txt"; fi

JAVA_ARGS=(-Drobolectric.offline=true "-Drobolectric.dependency.dir=$PROJECT_DIR/tools/robolectric-deps")
if [ "${ROBORAZZI_RECORD:-0}" = "1" ]; then JAVA_ARGS+=(-Droborazzi.test.record=true); fi

exec "$JAVA_HOME/bin/java" "${JAVA_ARGS[@]}" -cp "$CP" org.junit.runner.JUnitCore \
  id.catatan.keuangan.MoneyTest \
  id.catatan.keuangan.ReceiptTest \
  id.catatan.keuangan.BackupTest \
  id.catatan.keuangan.FontFallbackTest \
  id.catatan.keuangan.ThemeTokensTest \
  id.catatan.keuangan.CategoryTest \
  id.catatan.keuangan.SubcategoryTest \
  id.catatan.keuangan.RobolectricSmokeTest \
  id.catatan.keuangan.RoborazziSmokeTest \
  id.catatan.keuangan.JollyLogoCrashTest \
  id.catatan.keuangan.JollyLogoResourceTest
