# 2026-12-10: the crash report on Linux and macOS (crashA, #5619)

**Done.** The ports' crash handler (`osw_linux.cpp`'s `CrashHandler`, which printed the game state and an unnamed
backtrace to stderr) is now `platform/crash_report.cpp`: SIGSEGV, SIGBUS, SIGILL (newly caught), SIGFPE and SIGABRT
write `crash-<date>-<time>.txt` in the user folder and the same to stderr, whose last lines say where the file is and
link the new "Crash report" issue template. The report is the hang watchdog's (#4843), not a second writer:
- the crashing thread's handler takes its backtrace and writes a short report with `write()` only (no malloc or
  stdio): the build (`git describe`, from the configure), the `diagnostics:` line (kept by `PortDiagnosticsPrintLine`
  now), the signal with its code and address, the backtrace as `gta_sa+<offset>`, then the game's state;
- it then wakes the watchdog's thread, whose `Report` now also takes a crash: the crashing thread first, from the
  instruction that crashed, then every other thread as in a hang report, all named from `gta_sa.symbols.txt`, written
  to `.part` and renamed over the short report. Hang reports gain the build and diagnostics lines too, and both say
  the home folder as `~`.
- `GTASA_PORT_CRASH_TEST=main|worker` writes through a null pointer once the game plays, on the main thread or a
  thread of its own (the issue's "test env var"); `crash_report_test` (ctest) does the same with the two files alone.

**Checked.** The headless null-renderer port, RelWithDebInfo as released, i386 and x86-64, fpsF's save loaded:
- `GTASA_PORT_CRASH_TEST=main` and `=worker` on both: exit 139, one `crash-*.txt`, frame #0
  `CrashTestOnMainThread()+0x24` (x86-64) / `+0x31` (i386), `main+...` under it; the worker's `CrashTestWorker(void*)`,
  with the main thread's backtrace (in the frame limiter's sleep), the CD stream's reader and the worker pool among the
  other threads; the game line had game state 9, the player's position and 08:00.
- A normal run of 90 s on each (and 40 s with `GTASA_PORT_TRACE=1`, which showed game state 9): no file, no `crash:`
  line. `kill -QUIT` still writes the hang report, now with the build and diagnostics lines.
- `crash_report_test` passes on both (main thread, worker, `abort()`, the short report with no watchdog, no crash).

**Learned.**
- glibc's `backtrace()` unwinds through the signal's trampoline on both architectures (i386's `__kernel_sigreturn` in
  the vDSO has its CFI), so the handler's own backtrace has the crash's frames, starting at the context's program
  counter exactly; a call through a null pointer has none past it, so the stack's top word (the return address) is
  printed as the caller on x86.
- The watchdog's capture signal can't take the crashing thread's backtrace (it's in its handler), so that one comes
  from the handler and the watchdog skips that thread.

**Decided.**
- The full report is made off the crashing thread, as the issue allows; a short report is written first so that a
  watchdog that can't make it (a broken heap, its own crash, the crash being its thread's) leaves something.
- The other threads have no alternate stack: a stack overflow on a worker still ends the game with no report.
- No message box at crash time (a crashed process's SDL call isn't safe); the next start's note is the issue's next
  step.

**Next.** The next start's note (the issue's message box), the macOS watchdog for full reports there, and Windows'
`SetUnhandledExceptionFilter` report.
