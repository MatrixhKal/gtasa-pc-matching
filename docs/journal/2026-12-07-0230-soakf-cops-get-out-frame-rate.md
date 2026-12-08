# 2026-12-07: police crews never get out by a stopped player at high frame rates (GTA_FIXES, soakF, #4956)

Part of #4956. soakF's soak looked for timers that stop because a frame's step rounds to 0 or 1. A search of the game's
per-frame `+=` of the time step into integer fields found `GetOutOfCarTimer`, a 16-bit count in `CVehicle`.

**Cause.** A police car ramming or blocking the player (`CCarAI::UpdateCarAI`'s `MISSION_RAMPLAYER_CLOSE` and
`MISSION_BLOCKPLAYER_CLOSE`, and `CCarCtrl`'s blocking car) adds the time step times 1000/60 to `GetOutOfCarTimer`
each frame the player's car is stopped, and sends its crew out to arrest him once the count passes 2500. The sum is
stored back into the 16-bit field, which drops its fraction every frame: 33 a frame at 25 fps, 27 at 30, 13 at 60,
5 at 144, 2 at 300 and 0 from about 834 fps, where a frame's share is under one. So the crew got out after 3.0 s at
25 fps and 3.1 s at 30, but 3.5 s at 144, 4.2 s at 300, and never at 1000 or 2000 fps.

**Measured.** soakF's measuring tree of main (not committed): headless **x86-64** Release (`-O3`, clang 23), null
renderer and audio, `setarch -R`, every frame exactly 1000/R ms of game time, fpsF's save. A director put the player
in a stopped car in Los Santos with a wanted level of 3 and held him still, with a new car 3 s after each arrest
(`copblock`, 600 s of game time). A runtime switch put the fix on and off in one binary; the probe logged each crew's
time from its timer's first step to getting out. Median time to get out (crews timed), PC / fix:

| | 25 fps | 30 | 60 | 144 | 300 | 1000 | 2000 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| crews that got out | 27 / 28 | 7 / 7 | 24 / 6 | 23 / 34 | 17 / 29 | **0** / 31 | **0** / 12 |
| median time to get out (s) | 3.0 / 3.0 | 3.1 / 3.1 | 3.2 / 3.0 | 3.5 / 3.0 | 4.2 / 3.0 | never / 3.0 | never / 3.0 |

(The 30 fps median over the 7 is 8.3 s with either build: the player's car was nudged and the count restarted.) A
per-call check of the fix's step against PC's over 10 and 20 game minutes at 25 and 30 fps (4,713-9,815 steps) found
none that differ.

**Fix** (`GTA_FIXES`, PC's code in `#else`; the ports' `ClFtol` form in `#elif defined(GTA_PORT)`).
`CarAIGetOutOfCarTimerAfterFrame` (carai.cpp) keeps PC's step for a frame of at least a 30 fps frame's time step
(`CARAI_OUT_OF_CAR_TIMER_PC_TIME_STEP`, 1.6). A shorter frame adds its share of the game clock's milliseconds times
5/6 (PC's 1000/60 a time step), shared out as the clock passes them, so the count keeps the clock's time at every
rate. The three sites call it. At 25 and 30 fps nothing changes.
