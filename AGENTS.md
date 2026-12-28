# Guide for AI coding agents

Java Swing game, no build system and no dependencies beyond the JDK.

## Build and run

Use the script. It does every step in the right order and can be run again
safely:

```bash
./play.command --build-only   # install what is missing, make the footage, compile
./play.command                # the same, then start the game (opens a window)
```

- **Do not clone with Git LFS downloads on.** Use
  `GIT_LFS_SKIP_SMUDGE=1 git clone --depth 1 https://github.com/drewmolleur/thebattleofyavin.git`.
  Otherwise git downloads 1.6 GB of GIFs that macOS does not need.
- **The first run takes 10 to 20 minutes.** Run it in the background or with a
  long timeout. It downloads 120 MB of video and the RIFE tool (440 MB), and
  needs about 10 GB of free space while it works. If it is stopped, run it again.
- **It may install** `openjdk` and `ffmpeg` with Homebrew.
- **It worked if** the last line starts with `==> Built.` and
  `ls src/View/*.mjpg | wc -l` prints 10.
- The game needs a screen. Without one, use `--build-only`.
- Only macOS is tested. Elsewhere the script uses the GIFs.

To compile only, after the first run:

```bash
find src -name '*.java' -print0 | xargs -0 javac -d build/classes
java -cp build/classes:src Controller.Main
```

Images and sounds are loaded from the class path, so `src` has to be on it.
There are no automated tests. The game prints a `stats:` line every five
seconds; expect 60 to 120 frames per second.

## Where things are

| Path | What |
|---|---|
| `src/Controller/Main.java` | Start-up, game loop, sounds, collisions |
| `src/Model/` | Ships, shots, health and stage progress (`GameData`) |
| `src/View/BackgroundState_*.java` | One class per scene; `goNext` moves on to the next |
| `src/View/CountDown*.java` | Timers that end scenes and fire enemy shots |
| `src/View/MyWindow.java` | Window and buttons, and the scene lengths |
| `src/View/SmoothFootage.java` | Plays the `.mjpg` footage |
| `footage/*.mp4` | Original 24 fps videos (Git LFS) |
| `tools/make-smooth-footage.sh` | Makes `src/View/*.mjpg` from the videos |
| `out/` | Old compiled files, not used |

Scene order: Intro, Dashboard (title), Help (briefing), Transition_Offense,
2dGameplay_Offense, Transition_Offense_Completed, 2dGameplay_Defense,
Transition_BackUp, 3dGameplay_UseTheForce, then Outcome_YouWin or
Outcome_YouLose. 2dGameplay_Repair can interrupt either 2dGameplay stage and
returns to it.

## Rules that are easy to break

- **Change scenes and figures only on the game thread.** Timers must go
  through `Main.runOnGameThread`.
- **Do not ask Java for a font by name.** It makes Java load every installed
  font, which can freeze the window for seconds. Use `GameFonts`.
- **Movement is per update, not per frame.** There are 30 updates a second
  (`UPDATES_PER_SECOND`); drawing is faster and interpolates.
- **Everything is drawn in a fixed 1920 by 816 space.** Convert mouse
  positions with `MyCanvas.toGamePoint`.
- **Replay a sound with `Main.playSound`.** `Clip.start()` alone stays silent
  once the clip has finished.
- **Scene lengths match the clips.** If you change a clip or its speed, change
  its `CountDown` in `MyWindow` or `GameData` too.
- **To remake a clip,** delete its `.mjpg` and run
  `tools/make-smooth-footage.sh <name>`. The `.mjpg` files are not in git.
- **Do not commit `footage/` after a first install.** The script replaces the
  small Git LFS files with the real videos. Git may list them as changed, but
  they are not. Without Git LFS installed, `git add -A` would commit 117 MB.
