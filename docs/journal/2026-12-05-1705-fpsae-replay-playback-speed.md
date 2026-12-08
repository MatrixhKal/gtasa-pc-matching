# 2026-12-05: the instant replay plays back at the speed it was recorded at, at every frame rate (GTA_FIXES, fpsAE, #4956)

Part of #4956, from fpsAD's third static audit (D6 in its list on #4956). The reference for these fixes is 25 fps.

**What the audit had and what's real.** The audit worked out 2x at 60 fps and 8-9x at 300 from the record gate and one
recorded frame played a frame. But a playback never runs faster than 30 fps: osw.cpp's main loop keeps it to
`RsGlobal.maxFPS` (30) with PC's limiter off, and `WaitForFrameLimit` does the same under `GTA_FIXES` (#4932). So the
real fault is the other way: a replay recorded above 60 fps plays slow.

**How it was measured.** A measuring tree of main with the scene hook and a scratch test block (not committed):
headless i386 with the null renderer and null audio, address randomisation off, every frame exactly 1000/R ms of game
time, except a playback's, which are 1000/30 ms above 30 fps as the frame limit makes them ("uncapped" is the real
clock, about 2,000 fps recording and the limit's 30 playing). A runtime switch put the fix on and off in one binary. The
test lets the replay record 6 s of game time, starts the playback as F1 does (`TriggerPlayback`), and compares the
recorded time the playback covers with the time it takes.

| playback speed | 20 fps | 25 | 30 | 60 | 140 | 300 | uncapped |
| --- | --- | --- | --- | --- | --- | --- | --- |
| PC | 1.00x | 1.00 | 1.00 | 1.00 | 0.86 | 0.90 | 0.81 |
| fix | 1.00 | 1.00 | 1.00 | 1.00 | 1.00 | 1.00 | 1.00 |

Without the playback's 30 fps limit (were it lifted), PC's would be the audit's 2x at 60 and 9x at 300; the fix's is
1.00x there too.

**Cause.** `CReplay::Update` records a frame when more than `REPLAY_RECORD_INTERVAL` (26 ms) has gone since the last,
so above about 38 fps it records every 26-33 ms, and plays back one recorded frame a frame. A recorded frame's timer
packet sets the game clock to the time it was recorded at. At 25 and 30 fps a frame is recorded every frame and played
every frame, 1x; at 60, every other frame (33.3 ms) played at 30 fps, 1x; at 140 every 28.6 ms, 0.86x; at 300 every
30 ms, 0.9x; uncapped every 27 ms, 0.81x.

**Fix.** Under `GTA_FIXES` the playback keeps a clock of its own: it starts at the first recorded frame's time, runs on
by each frame's time (the clock's step since the frame on show set it), and every recorded frame whose time it has
passed is played, so a frame shorter than the recording's plays none (the look-around camera still runs) and a longer
one plays more than one. `TriggerPlayback` restarts it. Recording is unchanged. Where the playback's frames are the
recording's, as at 25 fps, it plays one a frame and nothing changes.
