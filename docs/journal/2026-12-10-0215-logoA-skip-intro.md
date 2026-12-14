# 2026-12-10: the start-up logos are gone, and the intro movies can be skipped (logoA, #5539)

A player's request (#5539, drequivalent): the EAX and Nvidia logos at start carry no information in this build and
are only a delay; make them skippable or drop them.

**How PC starts** (`WinMain`, `src/Game/win/osw.cpp`; the ports' `main`, `port/linux/platform/osw_linux.cpp`, is the
same loop):

| State | Screen | How it advances on PC |
| --- | --- | --- |
| `GS_START_UP` | the EAX title, then the Nvidia title (`loadscs.txd`'s `eax` and `nvidia`) | timed in frames: `DoPCTitleFadeIn` (50 + 1) and `DoPCTitleFadeOut` (200 held + 50), 301 frames each, no input read and no message loop (about 5 s each at 60 Hz) |
| `GS_LOGO_MPEG` | `movies\Logo.mpg` | the movie's end, or WinMain's skip test |
| `GS_INTRO_MPEG` | `movies\GTAtitles.mpg` (`GTAtitlesGER.mpg` in French and German) | the same |
| `GS_INIT_ONCE` | the title (`title_pc_US`) fades in, the first load runs | the load |
| `GS_INIT_FRONTEND` | the title held 200 frames, then fades out | timed in frames, no input |
| `GS_FRONTEND` | the main menu | |

WinMain's skip test, a copy in each movie state: a joystick button just down, any pad input (`NewState.CheckForInput`,
so a key or mouse button bound to a control, held or not: the right button, aiming, skips too), a left click, Return,
space, Alt or Tab. A key bound to nothing (B in the default controls) doesn't skip. The Windows exes play the movies through
DirectShow, the ports through `port/linux/movie/dshow_ffmpeg.cpp` (FFmpeg) in the same states.

**Done.**

- **The EAX and Nvidia titles are gone** (Almamu on #5567, 02:32Z: "We'd be better just removing the logos and jumping
  straight for the intro videos"). `GS_START_UP` now only chooses: the movies (`GS_INIT_LOGO_MPEG`), or with
  `SkipIntro=1` the first load. Their only code went with them: `CLoadingScreen::LoadSplashes`' `use_splash_id`/`id`
  arguments (the `eax` and `nvidia` textures) and `Init`'s `dont_reload` (true only for them). `loadscs.txd` is still
  loaded, once, by `GS_INIT_ONCE`'s `Init` for the title and the loading splashes; the two loads of it for the
  titles are gone.
- `CPad::StartUpSkipJustDown` (Pad.cpp): PC's test as its first line, plus any key just down (every `CKeyboardState`
  key) and the right, middle and X buttons. Both movie states call it (one case for the two in osw.cpp and
  osw_linux.cpp).
- `CLoadingScreen::TitleSkipped` (loadingscreen.cpp): `DoPCTitleFadeIn`'s and `DoPCTitleFadeOut`'s loops read the
  window's messages (`MessageLoop`) and the pads each frame and stop when it answers yes; the skip holds from a
  title's fade in to its fade out, which ends it. So the title's hold after the first load skips too (and, until
  they were removed, the EAX and Nvidia titles did). The load itself is never skipped. Closing the window stops a title too (PC read no message there).
- `SkipIntro=1`: settings.ini's `[GTA:San Andreas]` on the ports, the registry value on Windows, read once by
  `CLoadingScreen::SkipIntroSetting`. `GS_START_UP` goes straight to `GS_INIT_ONCE` (no movie; no movie player
  made), and the title around the first load doesn't wait. Absent, a `SkipIntro=0` line is written
  so it's there to find, as `AllowTearing` is.
- A held key bound to a control (Return, a pad button) is pad input for as long as it's held, as on PC, where one
  press skipped both movies: now one such press can skip every start-up screen in a row. A key bound to nothing skips
  one screen per press.

**Measured** (the i386 SDL2 port, Vulkan on llvmpipe, a private Xvfb, a fresh user folder, `GTASA_PORT_SELECT=skip`;
the input every 0.5 s through `$GTASA_PORT_TEST_PAD` until the menu; seconds from launch, `GTASA_PORT_TRACE`'s state
lines). The present had no vsync (IMMEDIATE), so the titles' frames ran at about 135 fps: 4.2 s for both titles here,
about 10 s at 60 Hz.

The first version kept the logos, skippable ("after" below):

| Run | EAX + Nvidia | Logo | GTAtitles | menu |
| --- | ---: | ---: | ---: | ---: |
| before, no input | 4.3 | 15.4 | 88.8 | 111.3 |
| before, B | 4.3 | 15.4 | 88.8 | 111.1 |
| before, Return | 4.3 | 0.4 | 0.0 | 7.2 |
| before, pad button A | 4.2 | 0.0 | 0.4 | 7.2 |
| after, no input | 4.2 | 15.4 | 88.8 | 110.9 |
| after, `SkipIntro=0` | 4.3 | 15.4 | 88.8 | 111.0 |
| after, B | 0.6 | 0.5 | 0.5 | 2.5 |
| after, Return | 0.2 | 0.0 | 0.0 | 0.6 |
| after, pad button A | 0.1 | 0.0 | 0.0 | 0.6 |
| after, `SkipIntro=1` | - | - | - | 0.44 |
| before, left click | 4.2 | 0.4 | 0.0 | 7.0 |
| before, right click | 4.2 | 0.0 | 0.4 | 7.0 |
| after, left click | 0.1 | 0.0 | 0.0 | 0.5 |
| after, right click | 0.1 | 0.0 | 0.0 | 0.5 |

(The clicks through xdotool, held 150 ms.) `SkipIntro=1` with the old exe changes nothing (111.0 s).

The first load (`GS_INIT_ONCE`, about 0.4 s here) ran in every run; the selection's first-start mode
(`VideoMode=1280x720x32`, #5555) was written the same in every run, and `GS_INIT_FRONTEND` passed each time. Into a
game (`$GTASA_PORT_PLAY`), the game's load (`GS_INIT_PLAYING_GAME`) took 1.52 s with `SkipIntro=1` and 1.51 s with
the old exe, with the same log lines.

**With the logos removed** (the same setup, after merging origin/main with #5559): launch to menu with no input
106.5 s (4.4 s less: both titles at this rig's 135 fps, about 10 s at 60 Hz); one press of B per screen 1.5 s; one
press of Return or pad button A 0.56 s; `SkipIntro=1` 0.46 s. `GS_START_UP` passes in no time (the Logo movie's
state is entered with it). The first-start `VideoMode=1280x720x32` was written in all seven runs, and the game's load
into play took 1.40 s with `SkipIntro=1` and 1.36 s without, with the same log lines.
