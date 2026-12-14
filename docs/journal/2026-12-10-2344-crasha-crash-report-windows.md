# 2026-12-10: the Windows exes' crash report (crashA, #5619)

**Done.** `src/Game/win/crashreport.cpp` (not PC's: PC had no handler of its own). `psInitialize` installs it once
the user folder is known. An exception nothing handles goes to `SetUnhandledExceptionFilter`. The CRT's invalid
parameter, pure virtual call and `abort()` reach it too, raised as exceptions of their own (`0xE0000100`-`102`).
Either way it writes `crash-<date>-<time>.txt` and a `MiniDumpNormal` minidump, `crash-<date>-<time>.dmp`, in the user
folder.
- **On the crashed thread:** the filter only wakes a reporter thread made at the start, and waits up to 30 s. It may be
  low on stack, and it holds whatever locks it held.
- **On the reporter thread:**
  - It writes the exception with its module + offset (and, for an access violation, the address read or written).
  - It writes the exe's architecture and link date, the Windows version (Wine said so), and the game's state:
    `DescribeGameForCrash` in osw.cpp, which runs under `__try`.
  - It writes every thread's `StackWalk64` backtrace: the crashed one's from its exception context, the others' from
    a context taken while each is suspended for a moment. Frames are named from `gta_sa.pdb` (DbgHelp, loaded at the
    start, with line numbers), else from `gta_sa.symbols.txt`.
  - `%USERPROFILE%` stands for the profile folder.
- The filter then returns what the filter before it (or the OS) would, so a debugger and Windows Error Reporting are
  as before.
- `GTASA_PORT_CRASH_TEST=main|worker` crashes the game once it plays, as on Linux (#5635).

**Checked.**
- CI's MSVC exes (x86 and x64, built by `tools/windows.py` on a scratch branch that uploaded them), under Wine 11 in a
  private prefix on a private Xvfb, data from a symlink shadow, a new game started from the menu:
  - `=main` on both: frame #0 `CrashTestOnMainThread+0x5 (crashreport.cpp:496)`; on x64, #1 is
    `WinMain+0xd1a (osw.cpp:4301)`.
  - `=worker` on both: `"CrashTest" crashed: CrashTestWorker`.
  - Every report has the main thread, the CD stream, OpenAL's, the audio streaming and fade threads and Discord's
    worker named from the PDB, the game's line (game state 9, the player at Grove Street, 08:00, d3d9, 640x480), and
    a 45 KB minidump.
  - A normal run of 60 s on each played on (a screenshot of CJ in Grove Street) and wrote nothing.
- A scratch harness of the file alone (clang-cl and lld-link with xwin's SDK, x64; xwin has no x86 CRT): main, worker,
  `abort()` and no crash, under Wine the same.
- **x86's limit:** on x86, a leaf function with no frame pointer can hide its caller from StackWalk64.
  `CrashTestOnMainThread`'s #1 was `__scrt_common_main_seh`, not `WinMain`; x64's unwind data has no such gap.

**Decided.**
- DbgHelp is loaded with `LoadLibrary` at the start, not linked: nothing changes in the link, and a missing DbgHelp
  only loses the backtraces and the minidump.
- No message box at crash time. Telling the player on the next start (the issue's note) is the next step, for every
  platform.
- The issue template and the Linux side are #5635's.
