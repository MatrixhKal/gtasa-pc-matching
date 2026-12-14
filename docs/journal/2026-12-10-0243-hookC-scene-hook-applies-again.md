# 2026-12-10: the scene hook applies to main again (hookC, #4427)

logoA reported that `port/linux/tools/scene-hook.patch`, the test hook the frame-rate and other measuring agents apply
to a scratch tree (hookA last changed it, #5342), no longer applied to main: its `osw.cpp` hunk at line 319 failed.

**Done.**

- **What broke it.** Not the start-up and focus changes (#5541, #5542, #5546, #5555), whose lines the patch only
  shifted, but #5523 (wdatA), which rewrote `InitUserDirectories`: the hunk that puts `$GTASA_SCENE_USERDIR` in
  place of the documents' user folder hooked PC's `strcat(gUserFilesDir, "\\GTA San Andreas User Files")`, which is
  gone. Every other hunk still applied, at offsets.
- **The refresh.** `$GTASA_SCENE_USERDIR` now takes the user folder before #5523's candidates are tried
  (`gUserFolderState` set to 1, so they never are), and the folder and its Gallery and User Tracks are made as for
  any other. The same variable, the same effect: the run's own folder for gta_sa.set and the saves. The patch is
  otherwise the same text, written again with `git diff` from a tree at main with it applied (current line numbers,
  no offsets).
- **Open pull requests.** #5567 (logoA) adds its `SkipIntro` block right after `case GS_START_UP:`, where the
  patch's `$GTASA_SCENE_NOINTRO` block sat, so the old hunk would have failed there too. The hook's test is now just
  before the `switch` (`if (gGameState == GS_START_UP && getenv("GTASA_SCENE_NOINTRO")) gGameState = GS_INIT_ONCE;
  else switch ...`): that frame goes to GS_INIT_ONCE and does nothing else, as before, and its context is lines no
  open pull request changes. The refreshed patch applies (`git apply --check`) to main, to #5567's `logo-a-zsrv`, to
  #5559's `ws1-frontend`, and to both merged together.
- **A repeat.** `verify.yml`'s `scm` job (the scripts' and tools' checks, a few seconds) now runs
  `git apply --check port/linux/tools/scene-hook.patch` on the pull request merged into main, and fails with how to
  refresh it. docs/linux-port.md says so.
- **Checked** (headless null-renderer port, i386 and x86-64, from a scratch tree at 090d48b1f with the refreshed
  patch applied, game data from a read-only symlink shadow): fpsF's "Los Sepulcros" save in slot 0,
  `GTASA_LOAD_SLOT=0 GTASA_START_MISSION=SWEET1 GTASA_START_MISSION_AT="2515.07 -1673.98 13.7 90"
  GTASA_SKIP_CUTSCENES=1`. Both builds reported the save's load (day 22, 16:35, money 5,796,690, area 3), put CJ on
  Sweet's marker and started mission 13 SWEET1, then ran on for the 180 s limit with no crash; the user folder was
  the run's own. The two `osw.cpp` hunks are the Windows exes' only (the ports don't build `osw.cpp`), so they were
  checked by applying, not by a Windows build.

**Decided.** The CI step fails `gates` when the patch stops applying, so a pull request that changes the hooked lines
refreshes the hook with it. If that's more than Almamu wants of other contributors, it can be a `::warning::`
instead.
