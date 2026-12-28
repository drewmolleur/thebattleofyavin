# The Battle of Yavin

A Star Wars arcade game in Java. Shoot down the TIE fighters, survive Darth
Vader, and use the Force to destroy the Death Star.

Made by Drew Molleur for Object Oriented Software Design & Construction,
Fall 2019.

## Install and play (Mac)

Paste this into Terminal:

```bash
GIT_LFS_SKIP_SMUDGE=1 git clone --depth 1 https://github.com/drewmolleur/thebattleofyavin.git && cd thebattleofyavin && ./play.command
```

It installs what is missing, builds the game and starts it. The first time
takes about 10 to 20 minutes, mostly making the footage, and needs about 10 GB of
free space while it works. To play again, run `./play.command` or double-click
it in Finder; that takes a few seconds.

You need [Homebrew](https://brew.sh) if Java 11 or later or ffmpeg is not
installed yet. The script uses it to install them.

## How to play

1. Click **Prepare for Mission**, then **Start Game**.
2. **Stage one:** shoot down all six TIE fighters.
3. **Stage two:** dodge Darth Vader and his wingmen until **Request Back-Up**
   lights up, then click it.
4. **Stage three:** **Use the Force** lights up for a third of a second at a
   time. Click it while it is lit. You get three chances.

| Control | Action |
|---|---|
| W A S D | Fly |
| Mouse | Aim |
| Click | Fire |

The bar at the top is your health. **Repair X-Wing** lights up when it is down to half.

## If something goes wrong

- **Black backgrounds:** the footage is missing. Run `./play.command` again.
- **It stopped halfway:** run it again. Finished steps are skipped.
- **Choppy on a second screen:** check that the screen runs at 60 Hz or more.
- **Windows or Linux:** `./play.command` builds the game with the original
  GIFs instead (a 1.6 GB download). This has not been tested. The full
  footage is only set up for macOS.

Working on the code, or want your AI to? See [AGENTS.md](AGENTS.md).
