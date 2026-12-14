# 2026-12-11: the hang watchdog makes no report once exit() has begun (tsanC, #4427)

**Done.** tsanB's ThreadSanitizer sweep (#4427) left a lead it had found only by reading the code: `exit()`'s static
destructors free what a hang report reads, and the watchdog's thread is detached and runs on through them. tsanC
reproduced it in the x86-64 headless port (null renderer, OpenAL Soft), using a scratch tree's atexit hooks that widen
the window:
- **SIGQUIT at exit, after the destructors.** One report was asked for at exit's start, so the symbols were loaded as
  any earlier report loads them, and a second came once the destructors had run. AddressSanitizer: 13
  heap-use-after-free reports. `Describe` read the freed `symbols` vector and its names, `Report` read
  `PortUserDirectory`'s freed `std::string`, and its `fopen` (the port's `gtasa_fopen`) read win32.cpp's freed
  `resolvedPaths` map. The ThreadSanitizer build crashed on the quit: SIGSEGV in the `HangWatchdog` thread in
  `SymbolBefore`/`Describe`.
- **A stall at exit.** With `GTASA_PORT_HANG_SECONDS=2` and a 6 s stall after the destructors, the watchdog's own
  report read the same freed data, 12 or 13 AddressSanitizer reports. Its "exe" line printed the freed `exePath` as `r`,
  and the ThreadSanitizer build crashed the same way. Without an earlier report there were still 9.
- **Without the scratch hooks** it needs a report while exit runs. That happens if the player sends SIGQUIT to a game
  that seems stuck on quitting, if exit itself stalls for 10 s (a library's teardown) after the last frame, or if
  something crashes during exit, when the crash handler asks the watchdog for its report.

**Fix.** `PortHangWatchdogStart` registers `StopReports` with `atexit`. It's registered after every static is made, so
it runs before any of their destructors. Reports are made under a lock, so `StopReports` waits for one under way, and
none starts after. A crash during exit gets the handler's short report straight away (`PortHangWatchdogCrashReport`
returns false), not a 20 s wait for a report that won't come.

**Checked.** Same hooks after the fix: 0 AddressSanitizer reports in 3 of 3 SIGQUIT runs and 3 of 3 stall runs. The
ThreadSanitizer build quits with exit 66 (reports only) in 6 of 6 runs, where before the fix the `HangWatchdog` thread
crashed (SIGSEGV) in 4 of 4. Those reports are tsanA's PC audio hand-overs (`GetPlayTime`, `PlayTrack`,
`PrepareStream`), none from the watchdog. The report asked for at exit's start, before `StopReports`, is still written
whole. Two SIGQUITs during play still give two `hang-*.txt` files. `GTASA_PORT_CRASH_TEST=main` and `worker` still give
the full crash report through the watchdog (`CrashTestOnMainThread+0x6d`, `CrashTestWorker+0x81`). The plain i386 build
passes its 4 ctests (`crash_report` among them).

**Decided.** The watchdog stops at exit rather than being made to read nothing that exit frees. That would mean
leaking the symbols, the user folder's name and win32.cpp's path cache, and still trusting every function a report
calls. The cost: a hang inside exit's own teardown gets no report. A hang anywhere before `main` returns, the game's
shutdown included, still does.
