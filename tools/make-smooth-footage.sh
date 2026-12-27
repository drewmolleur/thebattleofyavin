#!/bin/bash
# Makes the footage the game plays, src/View/<name>.mjpg, from the original
# 24 fps videos in footage/<name>.mp4.
#
# Cutscenes play at film speed, so every frame of the video is used as it is.
#
# The title, briefing and gameplay backgrounds play at a little over half film
# speed. That leaves about 13 frames a second, so RIFE (an AI tool, downloaded
# to tools/rife the first time) makes the frames in between, up to 60. It
# cannot follow cuts and flashes; tools/PickFrames.java keeps the original
# frames there.
#
# The game plays the GIFs when a .mjpg is missing. Neither the videos nor the
# .mjpg files are in git. Needs macOS, ffmpeg and Java 11 or later. Existing
# files are kept; delete one to make it again.
#
# Usage: tools/make-smooth-footage.sh [clip name ...]
set -euo pipefail
cd "$(dirname "$0")/.."

RIFE_NAME=rife-ncnn-vulkan-20221029-macos
RIFE_SHA256=4a63a1f3c9c715773c57d2ee51df1b315ed20cd6c63103e45c483ecc4400b595

get_rife() {
    [ -x "tools/rife/$RIFE_NAME/rife-ncnn-vulkan" ] && return
    echo "downloading RIFE (440 MB)"
    mkdir -p tools/rife
    curl -fL --progress-bar -o tools/rife/rife.zip "https://github.com/nihui/rife-ncnn-vulkan/releases/download/20221029/$RIFE_NAME.zip"
    echo "$RIFE_SHA256  tools/rife/rife.zip" | shasum -a 256 -c -
    unzip -q tools/rife/rife.zip -d tools/rife
    rm tools/rife/rife.zip
}

# JPEG uses other colour rules than HD video, hence the conversion.
to_mjpg() { # output name, then ffmpeg input arguments
    local name=$1 from=$2; shift 2
    ffmpeg -v error -nostdin -y "$@" -an -vf "scale=$from:out_color_matrix=bt601:out_range=pc,format=yuvj420p" \
        -c:v mjpeg -q:v 3 -f mjpeg "src/View/$name.mjpg.part"
    mv "src/View/$name.mjpg.part" "src/View/$name.mjpg"
}

make_film_speed() {
    to_mjpg "$1" in_color_matrix=bt709:in_range=tv -i "footage/$1.mp4"
}

make_slow() { # name, "loop" or "once"
    local name=$1 loop=$2 work frames
    get_rife
    work=$(mktemp -d "$PWD/.footage-work.XXXXXX")
    mkdir "$work/film" "$work/rife" "$work/picked"
    ffmpeg -v error -nostdin -y -i "footage/$name.mp4" -an -vf "scale=in_color_matrix=bt709:in_range=tv,format=rgb24" -fps_mode passthrough "$work/film/%08d.png"
    frames=$(find "$work/film" -name '*.png' | wc -l | tr -d ' ')
    if [ "$loop" = loop ]; then
        # Smooth the step from the last frame back to the first as well.
        frames=$((frames + 1))
        cp "$work/film/00000001.png" "$work/film/$(printf %08d "$frames").png"
    fi
    # Each film frame lasts 75 ms, which is 4.5 frames at 60 fps.
    "tools/rife/$RIFE_NAME/rife-ncnn-vulkan" -i "$work/film" -o "$work/rife" -m "$PWD/tools/rife/$RIFE_NAME/rife-v4.6" -n $((frames * 9 / 2)) 2> "$work/rife.log" \
        || { cat "$work/rife.log" >&2; return 1; }
    java tools/PickFrames.java "$work/film" "$work/rife" "$work/picked" "$loop"
    to_mjpg "$name" in_range=pc -framerate 60 -i "$work/picked/%08d.png"
    rm -rf "$work"
}

[ $# -gt 0 ] || set -- begin completed repair backUp youWin youLose dashboard 3dGameplay 2dGameplay onStart
for name in "$@"; do
    [ -s "src/View/$name.mjpg" ] && { echo "$name: already there"; continue; }
    [ -s "footage/$name.mp4" ] || { echo "$name: footage/$name.mp4 is missing" >&2; exit 1; }
    case $name in
        begin|completed|repair|backUp|youWin|youLose) make_film_speed "$name" ;;
        onStart|2dGameplay|3dGameplay) make_slow "$name" loop ;;
        dashboard) make_slow "$name" once ;;
        *) echo "$name: unknown clip" >&2; exit 1 ;;
    esac
    echo "$name: done"
done
