#!/bin/bash
# Makes 60 fps versions of the GIF backgrounds: src/View/<name>.mjpg
#
# The GIFs hold 24 fps film converted to 30 fps by repeating every fifth
# frame, and the game plays them at half speed. That leaves about 13 distinct
# frames a second with an uneven rhythm, which looks choppy. This drops the
# repeats, spaces the rest evenly, and has ffmpeg compute the in-between
# frames by tracking motion.
#
# The game uses a .mjpg when it is there and the GIF when it is not. The files
# are not in git. Needs ffmpeg. Existing files are kept; delete one to redo it.
#
# Usage: tools/make-smooth-footage.sh [clip name ...]
set -euo pipefail
cd "$(dirname "$0")/../src/View"

make_clip() {
    local name=$1 frames seconds
    [ -s "$name.mjpg" ] && { echo "$name: already there"; return; }
    if [ "$(wc -c < "$name.gif")" -lt 1000 ]; then
        echo "$name: the GIF is a Git LFS pointer, run 'git lfs pull' first" >&2; return 1
    fi
    frames=$(ffprobe -v error -count_packets -select_streams v:0 -show_entries stream=nb_read_packets -of csv=p=0 "$name.gif" | tr -dc 0-9)
    # Half speed: each stored 30 ms frame lasts 60 ms.
    seconds=$(awk "BEGIN { print $frames * 0.06 }")
    # These two are shorter than their scenes (16 s and 19 s), so they used to
    # freeze on the last frame. Stretch them slightly to fill the scene.
    case $name in
        backUp) seconds=16.2 ;;
        begin)  seconds=19.2 ;;
    esac
    ffmpeg -v error -nostdin -y -i "$name.gif" -vf "format=rgba,premultiply=inplace=1,setpts=N/(30*TB),decimate=cycle=5,setpts=N*$seconds/($frames*0.8)/TB,format=yuv420p,minterpolate=fps=60:mi_mode=mci:mc_mode=aobmc:me_mode=bidir:vsbmc=1,scale=in_range=tv:out_range=pc,format=yuvj420p" \
        -c:v mjpeg -q:v 4 -f mjpeg "$name.mjpg.part"
    mv "$name.mjpg.part" "$name.mjpg"
    echo "$name: done, $seconds s"
}
export -f make_clip

if [ $# -eq 0 ]; then
    # The clips the game shows, longest first.
    set -- onStart 2dGameplay youWin begin backUp dashboard youLose completed repair 3dGameplay
fi
printf '%s\n' "$@" | xargs -P 6 -I{} bash -c 'make_clip "$1"' _ {}
