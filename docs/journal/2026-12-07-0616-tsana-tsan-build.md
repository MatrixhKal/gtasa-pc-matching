# 2026-12-07: a ThreadSanitizer build of the Linux port and its suppressions (tsanA, #4427)

**Done.** `-DGTASA_PORT_TSAN=ON` builds the port with `-fsanitize=thread`. It is 64-bit only, not combined with
`GTASA_PORT_SANITIZE`, and documented in docs/linux-port.md#threadsanitizer. `port/linux/tests/tsan.supp` lists what
tsanA's runs looked at and found harmless.

**The runs** (x86-64 headless null renderer, clang 23 -O2 `-g`, OpenAL Soft's wave writer, a scratch measuring tree
with #5342's hook at a fixed 1000/30 ms step paced to real time):
- fixDiff's 68 missions from fpsF's save, up to 300 s each (a mission ends 6 s after it's passed or failed), with
  cutscenes skipped and again played;
- free roam: driving between hops across the map (`LoadScene` on every other hop, the async CD stream on the rest),
  radio retunes, a user-tracks folder of 10 generated files (some broken) with rescans, and save/load cycles;
- 143 runs and 10,609 reports in 71 buckets, every one from the audio threads. Nothing came from the CD stream, the
  render queue, saving or loading.

**Sorted:**
- **(b), fixed:** the smooth-fade thread's requests (#5474: one lock), the largest bucket (3,535 reports).
- **(a), suppressed:** the stream thread's status getters (`GetTrackLengthMs`, `GetPlayingTrackID`,
  `GetActiveTrackID`), `StopTrack`'s flag, the audio clock's start-up (`StaticInitialise` after the fade thread
  starts; `GetCurrentTimeInMilliseconds` gives 0 until then), `g_numSoundChannelsUsed` (nothing reads it), and the
  port's buffer volume/status words.
- **(c), suppressed:** OpenAL Soft's mixer thread. It is uninstrumented, so ThreadSanitizer can't see its atomics.
  audA's ASan runs freed 217,000 sources with no use after free.
- **Left visible:** the streaming channel's unlocked state, shared by the game's thread and the stream thread: the
  play time (`GetPlayTime` against `UpdatePlayTime`, which both threads run), `Play` against `PrepareStream`, and the
  frequency. #4427's results comment has the analysis.

With #5474's lock and the suppressions, a mission run's reports fell from 70-130 to 7-12.
