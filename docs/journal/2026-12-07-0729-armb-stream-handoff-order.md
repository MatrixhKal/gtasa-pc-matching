# 2026-12-07: the audio stream's track hand-over ordered on arm64, and the play time at a track start (armB, #4427)

**Done.** tsanA (#4427) left two audio leads.

The first was the stream thread's hand-over of a new track, which only a plain store orders. Every hand-over between
the stream thread and the game's thread in the streaming path, with what it publishes and what announces it:

| hand-over | published | announced by | ordered by |
| --- | --- | --- | --- |
| `PlayTrack` (game) → `CAEStreamThread::Service` | the track ids, the start offset, the flags, the user-track flags | `m_bNeedService` | `m_mutex` on both sides (the unlocked first test of the flag only skips a pass) |
| `StopTrack` (game) → `Service` | nothing | `m_bShouldStop` | a single word |
| `PrepareStream`/`SetReady` (stream) → `Play` (game) | the decoder in `m_pCurrentStream` (its vptr, `m_bInitialised`, its rate through libvorbis's `vorbis_info`), the filled buffer, the loop flag | `m_trackStatus = STREAM_STATUS_READY`, read by `GetTrackPlayTime` | **a plain store only** |
| `Play` (game) → `CAEStreamingChannel::Service` (stream) | the loop flag and the rate, the same values the stream thread set | `STREAM_STATUS_STARTING` and the buffer's play state | the port buffer's lock and OpenAL's, and equal values |
| the play time (both threads) | `m_lPlayTime`, `m_timeLastUpdate`, `m_lStreamTime`, `m_lastWrittenSlot` | | `PlayTimeLock` (#5476) |
| the stream thread's cached ids, length and play time → the game's getters | single words, no data behind them | | (a) in tsanA's table |
| a refill (stream) → OpenAL's mixer | the slot's bytes, written through `Lock`'s pointer (`Unlock` does nothing in the port) | the cursor reaching the slot, 2-4 s later | the stream thread's next `GetCurrentPosition` (the buffer's lock), 5 ms later |
| the user tracks' scan thread → the game's thread → the stream thread | `sa-ufiles.dat` and `sa-utrax.dat`, then the track table | `m_nScanState`; the table crosses in `PlayTrack`'s request | the files go through the kernel; the table goes under `m_mutex` |
| the stream thread's start-up | the channel, the track loader's tables | `ResumeThread` | the port thread's lock and condition |

Only the READY hand-over relies on plain-store order. Its order in PC's `PrepareStream`:
1. the decoder is stored and the buffer filled;
2. READY;
3. the rate is set and the cursor goes back to the start (`SetCurrentPosition(0)`).

`SetReady` stores READY for a decoder a stream switch in `FillBuffer` put there.

**Fixed** (`AEStreamingChannel.cpp`, plain code):
- a release fence (`__atomic_thread_fence`, as #5435's) before each READY store;
- an acquire fence at the top of `Play`;
- PrepareStream's READY is now stored last, after the cursor's reset. With PC's order, a `Play` that came between them
  started the buffer at the last track's place. That window is open on x86 too: it's PC's own race.

On aarch64 the fences are `dmb ish` before the store and `dmb ishld` in `Play`; PC's `PrepareStream` has a plain
`str` of -2 with no barrier, before the two calls. On x86-64 they keep the compiler's order and emit nothing.

**Evidence, and what it's worth.**
- **Reading:** ARMv8 allows a store to become visible before an earlier one, and a load to be satisfied before an
  earlier one, without a barrier. PC's code had none on either side.
- **Stress harness** (`fm/armB/litmus/handoff.cpp`, scratch): the hand-over as two threads.
  - It ran 50 M hand-overs and 20 M message-passing pairs per build, x86-64 natively and aarch64 under qemu-aarch64
    11.1. Every run gave 0 stale decoders, 0 stale buffers and 0 reordered pairs, both with PC's order and the fix.
  - The pairs did interleave: all three allowed outcomes were seen.
  - The harness's first draft found a compiler reordering instead: with no barrier, clang sank the buffer's plain
    stores past the relaxed flag (99,999 of 100,000 stale). In the game, the calls between the fill and READY stop
    that.
  - What it's worth: none, for arm64's hardware. qemu-user's TCG runs the guest's loads and stores in an x86 host's
    order, and no arm64 machine is reachable here (no nix remote builder). The fix rests on the reading.
- **The widened window** (x86-64, the port's OpenAL, scratch): 100 ms of sleep between PC's READY and the cursor's
  reset, 240 s of radio with a car hop every 20 s.
  - PC's order: Play met the last track's cursor in 8 of 9 starts, 42,240 to 732,164 bytes into the 786,432-byte
    buffer.
  - The fix: 0 of 9, every one at 0. All 9 played (the wave file's size matched PC's order's run).
  - Natural timing: the window is a few microseconds against the game's 33 ms frames.

**Learned: the play time at a track start** (lead 2). It's PC's own reckoning (`UpdatePlayTime`/`GetPlayTime`), not a
race and not the port. Traced with a logger on every reckoning, prepare, refill and game-thread read (radio roam, x86-64,
the port's OpenAL, 600 + 200 s, 22 starts):
- **"999 → 0 twice"** is a switch inside the first fill. The first fill is two slots (6,144 ms at 32 kHz, 8,192 at 24
  kHz). When the first item (an ident, a DJ line) ends inside it, `FillBuffer` moves `m_pCurrentStream` to the next
  track. `m_lStreamTime` is then that track's: 2,635-2,803 ms, in 4 of the 22 starts. Two things follow:
  - The stream thread already reports the next track's id while the first item is still playing.
  - Its play time reckons as `streamTime - slot + cursor`, which is negative, so it's clamped to 0. Then it reads a
    slot ahead (e.g. 520, 1,520, ...). It drops back by a slot (4,096 ms at 24 kHz) once the sum passes a slot, which
    is when the next track is really heard (5.4-5.6 s in).
  - The same happens at every refill that crosses a track end: 11 in 600 s.
- **A start within a second of the last track's reckoning** reads the last stopped status plus the time since that
  reckoning: 427 ms for 567 ms on a station started 148 s in, then 148,770. `GetPlayTime` extrapolates from
  `m_timeLastUpdate`, which the new track hasn't set.
- **Android's** play time is OpenAL's queue position each call, with neither the slots nor the extrapolation, so it
  has neither effect.
- **Who reads it:**
  - `CAERadioTrackManager::StopRadio` keeps the station's place for when it's tuned back. A retune inside these
    windows keeps the next track, or a place up to a slot (or the whole start offset) off. The station is played on
    "as if" from there, so nothing a player can tell was measured.
  - The beat minigames read it through `GetBeatInfo`. A beat track has no next track, so the first effect can't
    happen. The second needs the beat track's `Play` within a second of a playing track's last reckoning. low1's
    LOWGAME runs (#5448) were within 6-21 ms of the cursor from the first frame.
  - Cutscenes read only the status values.

**Decided.** Lead 2 is left as PC's: no player-visible effect was measured. A fix would read the cursor at the first
`GetPlayTime` after `Play` (resetting `m_timeLastUpdate`) and count the next track's time from its own start in the
buffer. If a beat minigame is ever seen starting with early arrows for under a second, the extrapolation is the place
to look.
