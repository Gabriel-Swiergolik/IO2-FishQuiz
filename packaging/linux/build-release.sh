#!/usr/bin/env bash
# Buduje paczki release FishQuiz dla systemu Linux (amd64/x86_64):
#   - target/release/fishquiz_<wersja>_amd64.deb       (instalator .deb z wbudowana Java)
#   - target/release/FishQuiz-<wersja>-linux-x64.tar.gz (wersja przenosna z wbudowana Java)
#   - target/release/FishQuizFrontend-<wersja>.jar     (uruchamialny fat-JAR)
#   - target/release/SHA256SUMS                        (sumy kontrolne SHA-256)
#
# Uzycie:
#   ./packaging/linux/build-release.sh [--skip-tests]
#
# Wymagania (Ubuntu/Debian):
#   - JDK 21+ z narzedziami jdeps, jlink, jpackage (JAVA_HOME ustawione lub java w PATH)
#   - dpkg-deb, fakeroot, binutils (strip/objcopy)

set -euo pipefail

SKIP_TESTS=false
for arg in "$@"; do
    case "$arg" in
        --skip-tests) SKIP_TESTS=true ;;
        -h|--help)
            sed -n '2,15p' "$0" | sed 's/^# \?//'
            exit 0
            ;;
        *)
            echo "Nieznana opcja: $arg" >&2
            exit 2
            ;;
    esac
done

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
cd "$ROOT_DIR"

if [ "$(uname -s)" != "Linux" ]; then
    echo "Blad: ten skrypt buduje natywne artefakty dla Linuksa i musi byc uruchomiony na Linuksie." >&2
    exit 1
fi

if [ -n "${JAVA_HOME:-}" ] && [ -x "$JAVA_HOME/bin/jpackage" ]; then
    export PATH="$JAVA_HOME/bin:$PATH"
fi

for tool in java jdeps jlink jpackage dpkg-deb fakeroot strip tar sha256sum; do
    if ! command -v "$tool" >/dev/null 2>&1; then
        echo "Blad: brak wymaganego narzedzia '$tool' w PATH." >&2
        exit 1
    fi
done

echo "==> Odczytywanie wersji projektu z pom.xml..."
VERSION="$(./mvnw -B -q help:evaluate -Dexpression=project.version -DforceStdout | tail -n 1 | tr -d '[:space:]')"
if [ -z "$VERSION" ] || [[ "$VERSION" == *-SNAPSHOT ]]; then
    echo "Blad: jpackage wymaga stabilnej wersji numerycznej (bez -SNAPSHOT), otrzymano: '$VERSION'" >&2
    exit 1
fi
echo "    Wersja: $VERSION"

if [ "$SKIP_TESTS" = true ]; then
    echo "==> Budowanie fat-JAR (z pominieciem testow)..."
    ./mvnw -B clean package -DskipTests
else
    echo "==> Pelny build i testy (mvnw -B clean verify)..."
    ./mvnw -B clean verify
fi

FAT_JAR="target/FishQuizFrontend-${VERSION}.jar"
if [ ! -f "$FAT_JAR" ]; then
    echo "Blad: nie znaleziono pliku $FAT_JAR" >&2
    exit 1
fi

WORK_DIR="target/release-work"
INPUT_DIR="$WORK_DIR/input"
RUNTIME_DIR="$WORK_DIR/runtime"
APP_IMAGE_PARENT="$WORK_DIR/app-image"
APP_IMAGE_DIR="$APP_IMAGE_PARENT/FishQuiz"
RELEASE_DIR="target/release"

rm -rf "$WORK_DIR" "$RELEASE_DIR"
mkdir -p "$INPUT_DIR" "$APP_IMAGE_PARENT" "$RELEASE_DIR"

cp "$FAT_JAR" "$INPUT_DIR/"

echo "==> Analiza wymaganych modulow JDK (jdeps)..."
JDEPS_MODULES="$(jdeps \
    --ignore-missing-deps \
    --multi-release 21 \
    --print-module-deps \
    "$FAT_JAR" 2>/dev/null | tr -d '[:space:]')"

# jdk.unsupported (sun.misc.Unsafe uzywany m.in. przez JavaFX/SQLite),
# jdk.localedata (polskie formatowanie dat/liczb), jdk.crypto.ec (standardowe algorytmy JCE).
ALL_MODULES="${JDEPS_MODULES:-java.base,java.desktop,java.logging,java.naming,java.sql,java.xml}"
for mod in jdk.unsupported jdk.localedata jdk.crypto.ec; do
    case ",$ALL_MODULES," in
        *",$mod,"*) ;;
        *) ALL_MODULES="${ALL_MODULES},${mod}" ;;
    esac
done
echo "    Moduly jlink: $ALL_MODULES"

echo "==> Tworzenie odchudzonego srodowiska uruchomieniowego (jlink)..."
jlink \
    --add-modules "$ALL_MODULES" \
    --include-locales pl,en \
    --strip-debug \
    --no-man-pages \
    --no-header-files \
    --compress zip-6 \
    --output "$RUNTIME_DIR"

echo "==> Budowanie obrazu aplikacji (jpackage app-image)..."
jpackage \
    --type app-image \
    --name FishQuiz \
    --app-version "$VERSION" \
    --vendor "Zespol IO_2 (Politechnika Czestochowska)" \
    --description "System Fiszek - aplikacja do nauki z fiszek i quizow z powtorkami interwalowymi (offline)" \
    --input "$INPUT_DIR" \
    --main-jar "FishQuizFrontend-${VERSION}.jar" \
    --main-class pl.pcz.io2.fishquizfrontend.AppLauncher \
    --runtime-image "$RUNTIME_DIR" \
    --icon packaging/linux/fishquiz.png \
    --java-options "-Dfile.encoding=UTF-8" \
    --dest "$APP_IMAGE_PARENT"

if [ ! -x "$APP_IMAGE_DIR/bin/FishQuiz" ]; then
    echo "Blad: jpackage nie utworzyl pliku wykonywalnego $APP_IMAGE_DIR/bin/FishQuiz" >&2
    exit 1
fi

TAR_NAME="FishQuiz-${VERSION}-linux-x64.tar.gz"
echo "==> Pakowanie archiwum przenosnego ($TAR_NAME)..."
tar -C "$APP_IMAGE_PARENT" -czf "$RELEASE_DIR/$TAR_NAME" FishQuiz

echo "==> Budowanie instalatora .deb (jpackage deb)..."
# Zaleznosci JavaFX 21 (GTK 3 dla Ubuntu 24.04+/26.04 t64 oraz starszych wydan, OpenGL/Mesa, X11;
# libc6, libx11-6, libxtst6 i xdg-utils sa dodawane automatycznie przez jpackage)
DEB_DEPS="libgtk-3-0t64 | libgtk-3-0, libgl1, libgl1-mesa-dri, libxxf86vm1"
jpackage \
    --type deb \
    --app-image "$APP_IMAGE_DIR" \
    --name FishQuiz \
    --app-version "$VERSION" \
    --vendor "Zespol IO_2 (Politechnika Czestochowska)" \
    --description "System Fiszek - nauka z fiszek i quizow z powtorkami interwalowymi (tryb offline, lokalna baza SQLite)" \
    --copyright "Copyright (c) 2026 Zespol IO_2, Politechnika Czestochowska" \
    --icon packaging/linux/fishquiz.png \
    --resource-dir packaging/linux/resources \
    --linux-package-name fishquiz \
    --linux-menu-group "Education" \
    --linux-app-category "education" \
    --linux-shortcut \
    --linux-deb-maintainer "io2@pcz.pl" \
    --linux-package-deps "$DEB_DEPS" \
    --dest "$RELEASE_DIR"

cp "$FAT_JAR" "$RELEASE_DIR/"

echo "==> Generowanie sum kontrolnych SHA256SUMS..."
(
    cd "$RELEASE_DIR"
    sha256sum *.deb *.tar.gz *.jar > SHA256SUMS
)

echo "==> Gotowe artefakty w $RELEASE_DIR:"
ls -lh "$RELEASE_DIR"
cat "$RELEASE_DIR/SHA256SUMS"
