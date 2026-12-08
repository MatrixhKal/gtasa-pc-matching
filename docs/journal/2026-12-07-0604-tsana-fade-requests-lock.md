# 2026-12-07: the smooth-fade thread's requests under one lock (tsanA, #4427)

**Done.** tsanA ran ThreadSanitizer across missions. The build was an x86-64 headless port with `-fsanitize=thread`
(clang 23, -O2), the fixes on, and OpenAL Soft writing a wave file. It ran fixDiff's 68 missions × 300 s from fpsF's
save with #5342's hook at a fixed 1000/30 ms step, paced at 30 frames a wall second, with cutscenes both skipped and
played. It also ran free roam with radio retunes in moving cars, user tracks, save/load cycles and map-wide hops for
the CD stream. Every report came from the audio threads. The largest PC cause was the smooth-fade thread
(`CAESmoothFadeThread`), which shares its 64 request slots with the game's thread and the stream thread, unlocked:
- **A retarget loses its stop.** `RequestFade` on a buffer that is already fading (an ACTIVE slot with the same
  source) rewrites that slot in place. If the fade thread is ending the slot at that moment, the thread has already
  read the old `shouldStop`, sets the old volume and frees the slot, so the new stop is lost. If the rewrite's
  `ACTIVE` lands after the thread's `IDLE`, the slot stays ACTIVE with a NULL source for good.
- **A cancel comes too late.** `CancelFade` (and `SetBufferVolume`'s cancel) can land while the thread ends a stopping
  request. The thread's `Stop` then comes after the caller's own `Stop` and `Play`, which is how
  `CAEStreamingChannel::Play` restarts a stopping stream, so the new track is stopped.
- **A volume is overwritten.** A step's `SetVolume` can land after `SetBufferVolume`'s.
- **A slot is taken twice.** The game's thread and the stream thread (the streaming channel's `Stop`/`PrepareStream`
  on its own thread) can both take the same free slot. One request overwrites the other and its `AddRef` leaks.

**Measured.** A scratch stress (`tsfade.inc`, never committed) worked on one looping buffer on the game's thread:
- mode 1: a 3 ms fade up, then, at a random moment within ±1.5 ms of its end, a 35 ms fade down and stop;
- mode 2: a 3 ms fade down and stop, then, around its end, `CancelFade`, `Stop`, full volume and `Play`.

| run | PC's code | with the lock |
| --- | --- | --- |
| mode 1, natural timing | 0 lost stops of 3,000 (1,018 retargets) | 0 of 3,000 |
| mode 2, natural timing | 0 new plays stopped of 3,000 | 0 of 3,000 |
| mode 1, the fade thread's ending widened by 2 ms (after it reads `shouldStop`) | 509 lost stops of 1,000 | 0 of 1,000 |
| mode 2, widened by 2 ms (before it reads `shouldStop`) | 510 new plays stopped of 1,000 | 0 of 1,000 |

The window is the fade thread's few microseconds of ending a request, so it is rare in play. It is real all the same,
and Windows' 15.6 ms `Sleep(1)` leaves `m_currentTime` stale by that much, which `RequestFade`'s retarget test reads.

**Fixed** (plain code, `AESmoothFadeThread.cpp`). One `CRITICAL_SECTION`, set up in the constructor (as
`SetBufferVolume` is called before `Initialise`), is held for the fade thread's pass over the slots and around
`RequestFade`'s slot search and write, `SetBufferVolume` and `CancelFade`. It is held for microseconds; the
DirectSound calls under it never call back into the fade code. armA's arm64 fences (#5435) stay. They are no longer
needed with the lock, but are harmless.

**Next.** tsanA's other buckets, among them the streaming channel's play time read on the game's thread while the
stream thread updates it, are in the #4427 results comment.
