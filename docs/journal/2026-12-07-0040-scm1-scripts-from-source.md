# 2026-12-07: the game's scripts compiled from source, and shipped with their fixes (scm1, #5055)

**Done.** main.scm and script.img are now built from source:
- the sources are Almamu/sa_scm_sources, the PC 1.0 `.sc` files with one commit per fix;
- the compiler is Almamu/sa_script_compiler, the decompiled `sc.exe`, with its Linux command line;
- both are pinned as submodules (`scm/sources`, `scm/compiler`), and `tools/build-scm.py` builds them.

`verify.yml` checks that the base still compiles to the 1.0 files. `release.yml` puts the fixed scripts in every
archive's `data/script/`, and the notes list the script fixes. The first fix is SYND4's `CREATE_BIRDS` sign, and it was
checked in game.

PRs: Almamu/sa_script_compiler#1 and Almamu/sa_scm_sources#1. Both must be merged keeping their commits (a merge commit
or a fast-forward), because this repository pins them.

**Learned.**
- What it took to get from sa_scm_sources' `pc_1.00` to the 1.0 `main.scm`:
  - **compile id 574.** It's the second word of `main.scm`'s last header segment, and `aaa.scm` has it too. The
    compiler's default is 1.
  - **The PC script layout** (`SERGEANUR_PATCH`: 32 locals, `TIMERA`/`TIMERB` at 32 and 33). Without it every timer is
    40@/41@ and "Most Locals" is 972 against 964.
  - **Upper-case debug strings.** The 2004 compiler wrote `SAVE_STRING_TO_DEBUG_FILE`'s text in upper case; this is
    the new `--uppercase-strings`.
  - **10 coordinates** that 3master's rounding left a float step off. They were fixed in the base's sources.
- The compiler needs the game's model tables and Rockstar's AI editor files (`../Scripts/aiedit/*.txt`, never
  shipped). sa_scm_sources now carries derived tables, so CI needs no game files:
  - the models: id and name only, the only fields the compiler keeps;
  - the events: those of the game's `data/Decision/PedEvent.txt`;
  - the tasks: the ones the scripts name;
  - the ids: from our `EventTypes.h` and `TaskTypes.h`.

  The output is the same bytes either way.
- **What can't match:** the bytes after the terminating zero of fixed-size string arguments.
  - That's 6,539 bytes of `main.scm`: 2,121 in 8-byte text labels and 4,418 in `SAVE_STRING_TO_DEBUG_FILE`'s 128-byte
    strings. In `script.img` it's 6,278 bytes, in 40 of its 79 scripts.
  - The 2004 compiler left its stack there: stack addresses such as `0x0012fb1c`, return addresses such as
    `0x0041a8d8` in its own code, and small numbers from earlier calls. Without its binary that can't be reproduced.
  - `build-scm.py --originals` checks that every differing byte is such padding. `scm/originals.sha256` keeps both the
    1.0 files' sha256 and their sha256 with that padding zeroed, which is what the base compiles to.
- **script.img** is a VER2 archive with the scripts sorted by upper-case name, data from sector 2, and zero padding.
  Each directory entry's name sits on a fixed background of 16-bit words counting up from 0xa6, left by Rockstar's
  tool. Reproduced, the directory matches.
- The Linux build hit `_FORTIFY_SOURCE` ("buffer overflow detected"): `RecordConstantUsage` lets a whole line overflow
  `szName` into `szType`, as `sc.exe` does. NixOS's hardening found it; Ubuntu's default would too. It's fixed in the
  compiler's PR.

**Decided.**
- sa_scm_sources' `master` is the fix branch:
  - the base is commit `c39a623` (`scm/base-commit`);
  - each fix is one commit after it, with a row in its readme's list;
  - the pinned commit is the fixes' head.
- The other UndefinifiedGrove refs were deleted from sa_scm_sources. Their SHAs are in its first commit and readme,
  and all of them are still in Sergeanur/UndefinifiedGrove. A bundle of every ref is in
  `~/.cache/gtasa-maintainer/sa_scm_sources-all-refs-2026-12-07.bundle`.
- `patch/` went. The compiler needed only its three PC files, which moved to `compiler/data/`.

**Checked.**
- `build-scm.py --originals deps/game/data/script`: every difference is string padding. `--check` prints `matches`.
- The fixed build differs from the base in one byte of `main.scm`: the float's sign at 0x18bfac. `script.img` is
  unchanged.
- **In game.** Setup: the headless x86-64 port (null renderer, the scene hook), a scratch game folder with each build's
  scripts, the user's slot-1 save, `GTASA_START_MISSION=SYND4`, and gdb pinning the player on the club door's marker.
  - With the base, `CBirds::CreateNumberOfBirds` gets `from 2682.42 1420.24 28 to -2630.36 1411.70 28`.
  - With the fix, it gets `from -2682.42 1420.24 28 to -2630.36 1411.70 28` (3 seagulls).
- `actionlint` reports nothing new in `release.yml` and `verify.yml`. `check-build-tools.py` reports 0 problems,
  `gen-ide.py --check` passes, and `build.py` matches.

**Next.** #5055's other fixes, one commit each (the checklist is in its comment).
- **Saves.** Saves store the running scripts' offsets into `main.scm`, so a fix that changes the size of the main part
  shifts them. Prefer fixes inside missions or streamed scripts, or of the same size, and check a save's load.
- **The compiler on Windows.** `build-scm.py` is Linux and macOS only, because the compiler's CLI is POSIX.
