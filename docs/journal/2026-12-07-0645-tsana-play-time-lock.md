# 2026-12-07: the streaming channel's play time under one lock (tsanA, #4427)

**Done.** tsanA's ThreadSanitizer runs (#4427) found the streaming channel's play time to be the second cause in PC's
own code, after the smooth-fade thread (#5474). It made 5 buckets and 607 reports, in 86 of 143 runs.
- **Who reckons it.** `CAEStreamingChannel::UpdatePlayTime` runs on the stream thread each pass. `GetPlayTime` also
  runs on the game's thread every frame (`GetTrackPlayTime`: the radio, the cutscene and ambience tracks, and the
  dance and lowrider minigames' beats). A second after the last reckoning, `GetPlayTime` reckons again itself.
- **PC's stores.** PC's reckoning (0x4f18a0) stores `m_lPlayTime` three times: unreduced, a slot (2.2-3 s) ahead, at
  4f1961; reduced at 4f1981; then clamped at 4f19b3. It reduces the member as stored.
- **Two reckonings at once.** Each reduces the other's value. A play time reduced twice stays a slot behind until the
  next reckoning, a second later.
- **Other windows.** A reader could pair the new `m_lPlayTime` with the old `m_timeLastUpdate`. A reckoning during a
  refill could take the new `m_lStreamTime` with the old `m_lastWrittenSlot`.

**Measured.** A scratch probe thread (`tsplay.inc`, never committed) called `GetTrackPlayTime` every 20 µs beside the
game, in 600 s of radio in a car per run (x86-64 Release, the port's OpenAL). A jump is a step of one track's play time
more than 150 ms off the clock's.

| run | reckonings | at once | reduced twice | slot jumps back and returning +3 s | all jumps |
| --- | --- | --- | --- | --- | --- |
| PC's code, natural timing | 544 | 0 | 0 | 0 returning | 42 |
| with the lock, natural timing | 544 | 0 | 0 | 0 returning | 45 |
| PC's code, the reckoning widened by 5 ms after its first store | 278 | 50 | 42 | 38 returning | 98 |
| with the lock, widened | 142 | 0 | 0 | 0 returning | 16 |

- **Natural timing:** the window is under a microsecond and was never hit (also 0 in two earlier 600 s runs with
  retunes, 3.3 M readings). It is real all the same. On Windows the reckoning includes DirectSound's
  `GetCurrentPosition`, and 2.5 M readings a run is far fewer than a player's hours.
- **Not this race:** the remaining jumps happen with the lock too. Each track start reads 999 → 0 twice, then a slot
  (3,073 ms) back about 3 s in. That's PC's reckoning while the buffer starts, on one thread, and it's left for a
  separate look.

**Fixed** (plain code, `AEStreamingChannel.cpp`):
- One `CRITICAL_SECTION` (recursive, as `UpdatePlayTime` and `GetPlayTime` call each other) covers the reckoning, its
  two results, and the refill's two inputs.
- The stream time moves out of `FillBuffer` to its two callers. They store it together with the slot it was written
  from, under the lock, and never across a decode.
- **Lock order:** always `CAEStreamThread::m_mutex` before this lock (`PlayTrack` → `GetPlayTime`, `Service` →
  `PrepareStream`). Nothing under this lock takes another, except the port buffer's own `GetCurrentPosition` lock.
