# 2026-12-10: the scene hook skips the intro movies again (hookD, #4427)

smokeA reported that with main's `port/linux/tools/scene-hook.patch` applied, `GTASA_SCENE_NOINTRO=1` didn't skip the
intro movies.

**Done.**

- **Why.** The variable was only ever read in `osw.cpp`, the Windows exes' `WinMain` (win1 added it for the clang exe
  on real Windows, #4762). The ports start up in `port/linux/platform/osw_linux.cpp`, which the patch never touched, so
  on Linux it did nothing, before #5567 as after (smokeA saw the same on 118ef9460 with #5569's patch). On Windows,
  #5569's test ahead of the `switch` still worked after #5567: it sent `GS_START_UP` to `GS_INIT_ONCE` as
  `SkipIntro=1` now does.
- **The fix.** The hook no longer tests the variable in `WinMain`. It answers `CLoadingScreen::SkipIntroSetting()`,
  #5567's `SkipIntro` (#5539), which both start-ups ask at `GS_START_UP` and `CLoadingScreen::TitleSkipped` asks at the
  title after the first load: with the variable set it says "skip" without reading or writing the registry or
  settings.ini. So the variable now does what `SkipIntro=1` does, in every build: no movies, the first load at once,
  and no title hold after it (the old `osw.cpp` hunk left the title on). Every other variable is unchanged.
- **A repeat.** `verify.yml`'s step "The scene hook applies" also greps that `osw.cpp` and `osw_linux.cpp` still call
  `CLoadingScreen::SkipIntroSetting()`, so a start-up that stops asking it fails `gates` instead of leaving the hook
  applying and doing nothing. A grep of two files: under a second. docs/linux-port.md says so.
- **Checked** (the i386 SDL2 port on a private Xvfb, Vulkan on lavapipe, `GTASA_PORT_TRACE`, a fresh user folder, game
  data from a read-only symlink shadow; time from launch):

  | build | `GTASA_SCENE_NOINTRO` | states | first load (`GS_INIT_ONCE`) | menu | settings.ini |
  |---|---|---|---|---|---|
  | main (fde3d649d) + main's hook | 1 | 0 1 2 3 4 5 6 7 | 104.6 s | 106.5 s | `SkipIntro=0` written |
  | main + this hook | unset | 0 1 2 3 4 5 6 7 | 104.6 s | 106.6 s | `SkipIntro=0` written |
  | main + this hook | 1 | 0 5 6 7 | 0.39 s | 0.48 s | not written |

  A mission through the hook with the variable set (fpsF's "Los Sepulcros" save in slot 0, `GTASA_PORT_PLAY=1
  GTASA_LOAD_SLOT=0 GTASA_START_MISSION=SWEET1 GTASA_START_MISSION_AT="2515.07 -1673.98 13.7 90"`): in play at 1.9 s,
  the save's load reported (day 22, 16:35, money 5,796,690), CJ put on Sweet's marker and mission 13 SWEET1 started
  at 9.5 s, then 15 s more with no error. The `osw.cpp` side is the same function call, so it was checked by
  applying, not by a Windows build.
