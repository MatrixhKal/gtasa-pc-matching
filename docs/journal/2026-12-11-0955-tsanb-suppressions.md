# 2026-12-11: tsanB's ThreadSanitizer suppressions (tsanB, #4427)

**Done.** tsanB's sweep (#4427) of the threads merged since tsanA added these entries to `port/linux/tests/tsan.supp`.
The races it found in the ports' own code were fixed: the hang watchdog's words (#5654), Discord's end (#5655), and the
render queue's flags (#5656). Each entry here was looked at:
- **(c) library internals:** libpulse's client threads under OpenAL Soft's pulse backend. Also mutexes ThreadSanitizer
  misreads in uninstrumented libraries: OpenAL Soft's own (an "unlock of an unlocked mutex" as `alcOpenDevice` and its
  system events run) and D-Bus's recursive ones (a "double lock" and a lock-order cycle, from OpenAL Soft's real-time
  priority request and SDL's start). These were in every run.
- **(a) the smooth-fade thread's stop flag:** PC's `m_bActive`, cleared by `CAEAudioHardware::Terminate`, which then
  waits for the thread. It's seen on every clean quit, which tsanA's runs didn't do.
- **(a) the reports' snapshot of the game:** `DescribeGameForHang` and `DescribeGameForCrash` read the clock, the
  player's place and the camera while the game's thread runs on. That's by design.
- **(a) `GTASA_PORT_RATE`'s render queue trace counters** (`TraceRate`): a count can be one off in a trace line.

**Learned.**
- **A Vulkan run needs focus.** The game pauses while its window has no focus, as PC's does, so the private KWin runs
  one game at a time.
- **OpenAL Soft's pulse backend name string** was reported twice in 7-minute device-flap runs, written on libpulse's
  thread and read under OpenAL Soft's calls. No entry can name it (its frames are libstdc++'s and ours), so it's left
  in the list on #4427.

**Next.** #4427's results comment has what's left: PC's audio hand-overs (tsanA's), `CAEStreamThread::Stop` deleting
the track loader before `WaitForExit`, and `exit()`'s destructors against the detached watchdog.
