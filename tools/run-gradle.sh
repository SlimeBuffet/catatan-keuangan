#!/usr/bin/env bash
# run-gradle.sh — SATU perintah build proyek Catatan Keuangan di VM ini.
#
#   tools/run-gradle.sh assembleDebug
#   tools/run-gradle.sh clean assembleDebug
#
# Menjalankan Gradle SECARA EMBEDDED (in-process) lewat Tooling API, karena
# CLI `gradle`/`./gradlew` men-fork daemon yang butuh soket TCP loopback dan
# soket itu dicegat sandbox (other_tcp=Deny). Lihat PIPELINE.md §0.
# Semua dependensi diambil --offline dari maven-local/ (diunduh dulu lewat
# tools/fetch-deps.py). Env: GRADLE_RUNNER_XMX (default 1g).
set -euo pipefail

PROJECT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
GRADLE_HOME="${GRADLE_HOME:-/home/hatch/workspace/android-tooling/gradle}"
export JAVA_HOME="${JAVA_HOME:-/home/hatch/workspace/android-tooling/jdk17}"
export ANDROID_HOME="${ANDROID_HOME:-/home/hatch/workspace/android-tooling/android-sdk}"
export ANDROID_SDK_ROOT="${ANDROID_SDK_ROOT:-$ANDROID_HOME}"
export PATH="$JAVA_HOME/bin:$ANDROID_HOME/cmdline-tools/latest/bin:$ANDROID_HOME/platform-tools:$GRADLE_HOME/bin:$PATH"

XMX="${GRADLE_RUNNER_XMX:-1g}"
TOOLS_DIR="$PROJECT_DIR/tools"
RUNNER_CLASSES="$TOOLS_DIR/.runner-classes"
mkdir -p "$RUNNER_CLASSES"

# Classpath: seluruh jar distribusi Gradle (dibutuhkan Tooling API embedded).
CP="$RUNNER_CLASSES:$(ls "$GRADLE_HOME"/lib/*.jar "$GRADLE_HOME"/lib/plugins/*.jar 2>/dev/null | tr '\n' ':')"

if [ ! -f "$RUNNER_CLASSES/GradleRunner.class" ] || [ "$TOOLS_DIR/GradleRunner.java" -nt "$RUNNER_CLASSES/GradleRunner.class" ]; then
  echo "[run-gradle] mengompilasi GradleRunner.java ..."
  "$JAVA_HOME/bin/javac" -encoding UTF-8 -cp "$CP" -d "$RUNNER_CLASSES" "$TOOLS_DIR/GradleRunner.java"
fi

if [ "$#" -eq 0 ]; then
  set -- assembleDebug
fi

exec "$JAVA_HOME/bin/java" "-Xmx$XMX" "-Dproject.dir=$PROJECT_DIR" -cp "$CP" GradleRunner "$@"
