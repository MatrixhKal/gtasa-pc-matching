# 2026-12-06: an AI plane's roll steering at high frame rates (GTA_FIXES, fpsMax, #4956)

Part of #4956, after #5434 fixed the car camera's `Max(1, timestep)` division. fpsMax measured the game's other
divisions of that form; this is the one in the AI planes' steering.

**Measured.** A measuring tree of main with the scene hook and a scratch test block (not committed): headless
**x86-64** Release (`-O3`), null renderer and audio, `setarch -R`, every frame exactly 1000/R ms of game time, fpsF's
save. A runtime switch put the fix on and off in one binary. An AI plane flew level over LS airport (a Rustler at
40 m/s and 250 m, an RC Baron at 25 m/s and 80 m) and was then told to fly to a point 90° to its left
(`TellPlaneToGoToCoors`, as `PLANE_GOTO_COORDS`). The largest bank in the turn, the furthest it swung back past level
afterwards, and the bank's total travel over 12 s, in degrees, PC / fix:

| rate | Rustler: peak bank | Rustler: total travel | RC Baron: peak bank | RC Baron: past level | RC Baron: total travel |
| --- | --- | --- | --- | --- | --- |
| 25 | 44.5 / 44.5 | 89 / 89 | 35.9 / 35.9 | 0 / 0 | 72 / 72 |
| 30 | 44.5 / 44.5 | 89 / 89 | 35.9 / 35.9 | 0 / 0 | 72 / 72 |
| 60 | 45.8 / 44.7 | 92 / 89 | 35.9 / 35.8 | 0 / 0 | 72 / 72 |
| 144 | 52.1 / 44.7 | 109 / 90 | 37.9 / 35.8 | 0.7 / 0 | 78 / 72 |
| 500 | 56.7 / 44.8 | 126 / 90 | 41.6 / 35.8 | 2.6 / 0 | 98 / 72 |
| 1000 | 57.6 / 44.8 | 132 / 90 | 42.5 / 35.8 | 3.2 / 0 | 107 / 72 |
| 2000 | 58.1 / 44.8 | 136 / 90 | 43.0 / 35.8 | 3.5 / 0 | 112 / 72 |

At 25 and 30 fps the RC Baron's logs are the same to the bit with and without the fix. The Rustler's runs at 25 and 30
differ only in when the turn starts (the plane's once-a-second terrain check falls on its random seed's moment, and those
runs were made side by side); the peak and travel are the same.

**Cause.** `CCarCtrl::FlyAIPlaneInCertainDirection` steers the roll toward the bank it wants against a predicted roll:
`CurrentRoll + (CurrentRoll - m_fPreviousRoll) * (Tweak / Max(1, timestep))`, with `Tweak` 30. `CurrentRoll -
m_fPreviousRoll` is the change since the last frame, so dividing by the time step makes it a rate, and the prediction
looks 30 time steps (0.6 s) ahead. That's the steering's damping. With frames of 20 ms or more (50 fps or less) it's
independent of the frame rate. Shorter frames divide by 1, so the prediction looks only 30 frames ahead, a tenth of
0.6 s at 500 fps. The damping fades with the frame rate, so the plane banks further and swings back past level.

**Not the RC Barons' speed.** fpsMis found ZERO1's RC Barons fly a few percent slower from 140 fps and tried this line;
it changed their speed by 1% or less. Here, too, the speeds 12 s into the turn are the same with and without the fix
(Rustler 64.0-65.0 m/s, RC Baron 21.6-22.1 m/s at every rate).

**Fix (GTA_FIXES).** The division is by the time step itself, at least `TIMER_MIN_TIME_STEP` (0.01), as #5434's. With
frames of 20 ms or more `Max(1, timestep)` already was the time step, so PC's 25 and 30 fps don't change. PC's code
stays in `#else`.

Kit (zsrv's scratch): `fpsMax/kit` (`mxtest.sh`, `plane.py`, the measuring tree's diff with `mx.inc`).
