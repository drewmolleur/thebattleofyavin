#!/bin/bash
# Makes the footage the game plays, src/View/<name>.mjpg, from the original
# 24 fps videos in footage/<name>.mp4.
#
# The game plays the footage slower than the film: 15 film frames a second in
# the cutscenes and 13.3 in the title, briefing and gameplay backgrounds. RIFE
# (an AI tool, downloaded to tools/rife the first time) makes the frames in
# between, up to 60. It cannot follow cuts, flashes and laser bolts;
# tools/PickFrames.java keeps the original frames there.
#
# The game plays the GIFs when a .mjpg is missing. The .mjpg files are not
# in git; the videos are, in Git LFS. Needs macOS, ffmpeg and Java 11 or later. Existing
# files are kept; delete one to make it again.
#
# Usage: tools/make-smooth-footage.sh [clip name ...]
set -euo pipefail
cd "$(dirname "$0")/.."

RIFE_NAME=rife-ncnn-vulkan-20221029-macos
RIFE_SHA256=4a63a1f3c9c715773c57d2ee51df1b315ed20cd6c63103e45c483ecc4400b595

rm -rf .footage-work.* # left behind if an earlier run was stopped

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

make_clip() { # name, "loop" or "once", 60 fps frames per two film frames, film frames to keep
    local name=$1 loop=$2 per_two=$3 work frames; shift 3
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
    "tools/rife/$RIFE_NAME/rife-ncnn-vulkan" -i "$work/film" -o "$work/rife" -m "$PWD/tools/rife/$RIFE_NAME/rife-v4.6" -n $((frames * per_two / 2)) 2> "$work/rife.log" \
        || { cat "$work/rife.log" >&2; return 1; }
    java tools/PickFrames.java "$work/film" "$work/rife" "$work/picked" "$loop" "$@"
    to_mjpg "$name" in_range=pc -framerate 60 -i "$work/picked/%08d.png"
    rm -rf "$work"
}

[ $# -gt 0 ] || set -- begin completed repair backUp youWin youLose dashboard 3dGameplay 2dGameplay onStart
for name in "$@"; do
    [ -s "src/View/$name.mjpg" ] && { echo "$name: already there"; continue; }
    [ -s "footage/$name.mp4" ] || { echo "$name: footage/$name.mp4 is missing" >&2; exit 1; }
    [ "$(wc -c < "footage/$name.mp4")" -gt 1000 ] || { echo "$name: the video is not downloaded yet, run 'git lfs pull' first" >&2; exit 1; }
    case $name in
        # The ranges are shots where RIFE loses the wings of ships in front of
        # the rushing trench walls, or bends the letters of USE THE FORCE.
        begin) make_clip "$name" once 8 214-242 ;;
        completed) make_clip "$name" once 8 79-101 ;;
        backUp) make_clip "$name" once 8 0-36 74-125 162-198 ;;
        repair|youWin|youLose) make_clip "$name" once 8 ;;
        onStart|2dGameplay|3dGameplay) make_clip "$name" loop 9 ;;
        dashboard) make_clip "$name" once 9 ;;
        *) echo "$name: unknown clip" >&2; exit 1 ;;
    esac
    echo "$name: done"
done
