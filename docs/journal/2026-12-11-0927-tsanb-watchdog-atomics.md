# 2026-12-11: the hang watchdog's and the crash report's shared words as atomics (tsanB, #4427)

**Done.** tsanB's ThreadSanitizer sweep (#4427) ran the crash report (#5635) with `GTASA_PORT_CRASH_TEST=main` and
`worker`, and asked for six hang reports (SIGQUIT, SIGUSR1) during a mission. The watchdog's thread reads four words
that other threads write, each without an atomic on one side:
- **What each thread waits on** (`PortWaitNote`): `what` was stored atomically but read plainly by `Report`, and
  `object` and `since` were plain on both sides. 9 reports in 3 of 3 runs.
- **The main thread's last beat:** `Report`'s "last progress" line read `lastBeat` plainly; `PortHangBeat` stores it
  atomically. 1 report. On i386 a plain 64-bit read can tear (two 32-bit loads), as `since` could.
- **The demand flag:** `DemandHandler` set `demanded` and the watchdog read and cleared it in two steps, both plain. A
  second SIGQUIT between the read and the clear would have been lost. 1 report.
- **The watchdog's thread id:** set on the watchdog's thread as it starts (`PortCrashReportSetWatchdogThread`) and read
  by a crashing thread's handler, both plain. 2 reports in 2 runs.

**Fix.** Atomics on both sides of each: `what` loaded with acquire, `object` and `since` relaxed (a moment's picture: a
report taken as a wait begins may pair the new wait with the last one's time), `lastBeat` loaded with acquire,
`demanded` taken and cleared in one `__atomic_exchange_n`, and `watchdogTid` stored and loaded atomically. No lock is
added; the handler's calls stay async-signal-safe.

**Checked.** x86-64 TSan port (headless, null renderer, OpenAL Soft): the four buckets in 3 of 3 runs before, none in 3
of 3 after. The crash reports still name the crashing thread (`CrashTestOnMainThread`, `CrashTestWorker`) and list all
10 or 11 threads, and the six hang reports per run are the same (60 thread entries, 6 waits named).

**Left.** At the game's end, `exit()`'s static destructors free strings (the symbols, the user folder, win32.cpp's path
cache) that the detached watchdog read during an earlier report. That's a race only if a report is being written as the
game ends; it's noted on #4427.
