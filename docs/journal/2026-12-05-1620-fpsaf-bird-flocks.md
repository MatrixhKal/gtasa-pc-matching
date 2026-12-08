# 2026-12-05: flocks of birds appear as often at every frame rate (GTA_FIXES, fpsAF, #4956)

Part of #4956, from fpsAD's third static audit (D17 in its list on #4956). The reference for these fixes is 25 fps.

**How it was measured.** A measuring tree of main with the scene hook and a scratch test block (not committed): headless
i386 with the null renderer and null audio, address randomisation off (`setarch -R`), every frame exactly 1000/R ms of
game time ("uncapped" is the real clock, about 1,500-3,000 fps here). A runtime switch put the fix on and off in one
binary, and the values were logged per frame against the game clock (no pixels needed). The test stands CJ in Los Santos
at 12:00 (clear weather) and counts, over 600 s of game time, the flocks made (`CBirds::NumberOfBirds` going up) and the
birds in the sky on average.

| birds over 600 s | 25 fps | 30 | 60 | 140 | 300 | uncapped |
| --- | --- | --- | --- | --- | --- | --- |
| flocks: PC | 22 | 23 | 45 | 95 | 169 | 218 |
| fix | 24 | 20 | 21 | 22 | 23 | 20 |
| birds in the sky, mean: PC | 1.48 | 1.18 | 2.31 | 3.52 | 5.04 | 5.90 |
| fix | 1.33 | 1.22 | 1.19 | 1.25 | 1.26 | 1.29 |

A flock is tried every 20.5 s at 25 fps in both; only about one try in four or five makes one (a full sky of 6, the spot
over water or too low, the vulture cap), so 600 s's counts scatter by a few either way. The fix's 25 fps count differs
from PC's because its tries fall on other frames (the game clock's 20,480 ms against frame 6 of every 512); the rate is
the same.

**Cause.** `CBirds::Update` tries a new flock when `(CTimer::m_FrameCounter & 511) == 6`, once every 512 frames: every
20.5 s at 25 fps, 8.5 s at 60, 3.7 s at 140, 1.7 s at 300. Birds only leave by flying out of their range, so at high
rates the sky was always near its 6.

**Fix.** The try is made on a frame that starts a new `BIRDS_CREATION_INTERVAL_MS` (20,480 ms, 512 of PC's 25 fps
frames, birds.h) of the game clock, as #5000's area weapons and #5137's rule do for something once a frame. So it's
every 20.5 s at every rate, 25 fps's.
