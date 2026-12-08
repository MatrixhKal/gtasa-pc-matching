# 2026-12-07: a replay with no frame of the player no longer starts (edgeA, #4427)

Part of #4427. repA (its results comment on #4427) found that `CReplay::TriggerPlayback` on buffers with no player
packet leaves `CWorld::Players[0].pPed` NULL (`CreatePlayerPed` finds no player), and `CCamera::Restore` crashes on it,
on every build. repA saw it only from a harness, and F1 normally records a frame first. edgeA looked for a real path.

**Done.** I used a scratch x86-64 port (null renderer, on a private Xvfb) with a trace that logs, every frame, whether
an F1 there would find no player frame. I loaded fpsF's "Los Sepulcros" save and drove F1, F2, F3 and Esc from a test
pad FIFO:

| case | main | this change |
|---|---|---|
| F3 on a `replay.rep` whose one buffer is all zeros | SIGSEGV in `CCamera::Restore` <- `TriggerPlayback` <- `PlayReplayFromHD` | nothing plays; the game records on |
| F3 on a `replay.rep` of 8 such buffers | SIGSEGV, as above | nothing plays |
| F1 right after `CReplay::Init` (harness, 3 presses each, at 300 fps and uncapped) | SIGSEGV on the first | no playback, 6 of 6; the game goes on |
| F2, F3 (plays the file), F3, F1, F1 (a normal round, 60 fps and uncapped) | plays both | plays both, the same |

**Learned.**
- **The file path is real.** `PlayReplayFromHD` (#5517) keeps a buffer that walks to its end packet. A buffer that
  starts with one (the byte 0) is whole, so a file of zeros after the header passes. So does a file that F2 saved
  from emptied buffers. Its playback has no player, and F3 crashes the game each time, for as long as the file stays.
- **The in-memory path** depends on timing. `CReplay::Init` empties the buffers in play when the script runs
  `BUILD_PLAYER_MODEL` (script10.cpp). The next frame is recorded only once more than `REPLAY_RECORD_INTERVAL` (26 ms)
  has gone since the last one (`LastRecordTime`, which `Init` doesn't reset). Measured after an `Init`: no player frame
  for 3-26 ms of game time (1-118 frames uncapped, 1-7 at 300 fps). At 30 fps each frame is recorded, so F1 never
  falls in it. Above 38 fps, F1 or F2 can.
- **Not paths:**
  - The pause menu: `CGame::Process` skips `CReplay::Update` while the timer is paused, so the buffers keep their
    frames.
  - A bust, a death or a cutscene: `Update` empties the buffers each frame while controls are off. The first frame
    with them back is recorded before the F keys are read, because `LastRecordTime` is old by then.
  - The end of a file's playback: its `Init` is followed by a fade, and the F keys aren't read until it ends.
  - A load: also covered by its fade.

**Decided.** `TriggerPlayback` returns before it changes anything when the buffers hold no frame of the player.
`HasPlayerFrame` walks them in the playback's order, as `CreatePlayerPed` does: the first new ped packet must be the
player's, with an update of that ped after it. `PlayReplayFromHD` asks the same before it starts, and with no such frame
it starts the recording again, as it does for a file with no whole buffer. `CCamera` is unchanged.

**Next.** Nothing.
