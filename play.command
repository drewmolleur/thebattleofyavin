#!/bin/bash
# Installs what is missing, builds the game and starts it.
#
#   ./play.command               install, build and play
#   ./play.command --build-only  the same without starting the game
#
# Safe to run again at any time: finished steps are skipped, so after the
# first run it starts the game in a few seconds. On a Mac you can also
# double-click this file in Finder.
set -euo pipefail
cd "$(dirname "$0")"

say() { printf '\n==> %s\n' "$*"; }
fail() { printf '\nERROR: %s\n' "$*" >&2; exit 1; }

mac=false
[ "$(uname -s)" = Darwin ] && mac=true
# A window opened by double-clicking may not know about Homebrew yet.
$mac && export PATH="$PATH:/opt/homebrew/bin:/usr/local/bin"

brew_install() { # package, what it is
    command -v brew > /dev/null || fail "$2 is missing. Install Homebrew from https://brew.sh and run this again, or install $2 yourself."
    say "Installing $2 with Homebrew"
    brew install "$1"
}

# --- Java 11 or later, with a compiler. On Apple Silicon it has to be a
# native one: an Intel Java works but is far too slow for the footage.
java_ok() { # folder with java and javac
    local info version
    [ -x "$1/java" ] && [ -x "$1/javac" ] || return 1
    info=$("$1/java" -XshowSettings:properties -version 2>&1) || return 1
    version=$(printf '%s\n' "$info" | awk '/java.specification.version =/ { print int($3) }')
    [ "${version:-0}" -ge 11 ] || return 1
    if $mac && [ "$(sysctl -n hw.optional.arm64 2> /dev/null || echo 0)" = 1 ]; then
        printf '%s\n' "$info" | grep -q 'os.arch = aarch64' || return 1
    fi
}

java_folders() {
    [ -n "${JAVA_HOME:-}" ] && echo "$JAVA_HOME/bin"
    command -v javac > /dev/null && dirname "$(command -v javac)"
    if $mac; then
        /usr/libexec/java_home 2> /dev/null | sed 's|$|/bin|' || true
        echo /opt/homebrew/opt/openjdk/bin
        echo /usr/local/opt/openjdk/bin
    fi
}

find_java() {
    local folder
    while IFS= read -r folder; do
        if java_ok "$folder"; then
            export PATH="$folder:$PATH"
            return
        fi
    done < <(java_folders)
    return 1
}

if ! find_java; then
    $mac || fail "Java 11 or later (a JDK, with javac) is missing."
    brew_install openjdk Java
    find_java || fail "Java was installed but cannot be found."
fi

# --- Footage. Large files are in Git LFS; until downloaded, a small text
# file that names the real one is in their place.
is_pointer() { [ "$(wc -c < "$1")" -lt 1000 ] && grep -q '^version https://git-lfs' "$1"; }

download_video() {
    local file=$1 sha256
    sha256=$(awk '/^oid/ { sub("sha256:", "", $2); print $2 }' "$file")
    curl -fL --progress-bar -o "$file.part" "https://media.githubusercontent.com/media/drewmolleur/thebattleofyavin/master/$file"
    echo "$sha256  $file.part" | shasum -a 256 -c - > /dev/null || fail "$file did not download correctly. Run this again."
    mv "$file.part" "$file"
}

if $mac; then
    if [ "$(find src/View -name '*.mjpg' | wc -l)" -lt 10 ]; then
        command -v ffmpeg > /dev/null || brew_install ffmpeg ffmpeg
        for video in footage/*.mp4; do
            if is_pointer "$video"; then
                say "Downloading $video"
                download_video "$video"
            fi
        done
        say "Making the footage. This happens once and takes about 10 to 20 minutes."
        tools/make-smooth-footage.sh
    fi
elif is_pointer src/View/onStart.gif; then
    # RIFE, which makes the smooth footage, is only set up for macOS here.
    command -v git-lfs > /dev/null || fail "Git LFS is missing. Install it from https://git-lfs.com and run this again."
    say "Downloading the GIF footage (1.6 GB)"
    git lfs pull --include 'src/View/*.gif'
fi

# --- Build and play
say "Building"
rm -rf build/classes
mkdir -p build/classes
find src -name '*.java' -print0 | xargs -0 javac -nowarn -d build/classes

if [ "${1:-}" = --build-only ]; then
    say "Built. Start the game with: ./play.command"
    exit
fi
say "Starting the game"
exec java -cp build/classes:src Controller.Main
