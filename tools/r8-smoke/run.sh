#!/usr/bin/env bash
# Shrinks the dataset-package code with R8 (Android's optimize rules + app/proguard-rules.pro),
# then runs Smoke.java against the shrunk result. Run from the project folder:
#     bash tools/r8-smoke/run.sh
# Needs: JDK 17+, and Gradle caches filled by an earlier build (./gradlew assembleRelease).
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
CACHE="${GRADLE_USER_HOME:-$HOME/.gradle}/caches/modules-2/files-2.1"
WORK="$(mktemp -d)"; trap 'rm -rf "$WORK"' EXIT
jar_of() { find "$CACHE/$1" -name "$2" | head -1; }

"$ROOT/gradlew" -q -p "$ROOT" :core:datasetpackage:jar :domain:jar :app:assembleRelease
R8="$(jar_of com.android.tools.build/builder 'builder-*.jar' | sort | tail -1)"
DEFAULT_RULES="$(find "$ROOT/app/build/intermediates/default_proguard_files" -name 'proguard-android-optimize.txt*' | head -1)"
LIBS=(
  "$ROOT/core/datasetpackage/build/libs/datasetpackage.jar"
  "$ROOT/domain/build/libs/domain.jar"
  "$(jar_of org.bouncycastle/bcprov-jdk18on 'bcprov-jdk18on-*.jar')"
  "$(jar_of org.jetbrains.kotlin/kotlin-stdlib 'kotlin-stdlib-2*.jar')"
  "$(jar_of org.jetbrains.kotlinx/kotlinx-serialization-json-jvm '*.jar')"
  "$(jar_of org.jetbrains.kotlinx/kotlinx-serialization-core-jvm '*.jar')"
)
CP="$(IFS=:; echo "${LIBS[*]}")"

mkdir -p "$WORK/classes"
javac -d "$WORK/classes" -cp "$CP" "$ROOT/tools/r8-smoke/Smoke.java"
(cd "$WORK/classes" && jar cf ../smoke.jar Smoke.class)
echo "== before R8"; java -cp "$WORK/classes:$CP" Smoke

cat > "$WORK/keep.pro" <<'RULES'
-keep public class Smoke { public static void main(java.lang.String[]); }
-dontwarn java.lang.invoke.StringConcatFactory
-dontwarn org.jetbrains.annotations.**
-dontwarn org.intellij.lang.annotations.**
RULES
JAVA_HOME_DIR="$(dirname "$(dirname "$(readlink -f "$(command -v java)")")")"
java -cp "$R8" com.android.tools.r8.R8 --classfile --release --output "$WORK/shrunk.jar" --lib "$JAVA_HOME_DIR" \
  --pg-conf "$DEFAULT_RULES" --pg-conf "$ROOT/app/proguard-rules.pro" --pg-conf "$WORK/keep.pro" \
  "$WORK/smoke.jar" "${LIBS[@]}" >"$WORK/r8.log" 2>&1 || { cat "$WORK/r8.log"; exit 1; }
# Library jar signatures are copied by R8 but no longer match; Android drops them too.
zip -q -d "$WORK/shrunk.jar" 'META-INF/*.SF' 'META-INF/*.DSA' 'META-INF/*.RSA' 'META-INF/*.EC' >/dev/null 2>&1 || true
echo "== after R8"; java -cp "$WORK/shrunk.jar" Smoke
