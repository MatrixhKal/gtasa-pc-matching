# 2026-12-06: the camera stays pulled in after a collision at high frame rates (GTA_FIXES, fpsMis2, #4956)

Part of #4956, from fpsMis2's mission-level runs at 30, 240, 500, 1000 and 2000 fps, after #5401's reporter asked for
the game to behave with the limiter off. Earlier mission runs (fpsMis) stopped at 140 fps, where this doesn't show.

**How it was found.** A measuring tree of main with the scene hook, hookA's mission start and fpsMis's scratch logger
and autopilot (not committed): headless **x86-64** Release (`-O3`, clang 21 from the nix shell), null renderer and
audio, `setarch -R`, every frame exactly 1000/R ms of game time, fpsF's "Los Sepulcros" save (game clock 27.6 h).
In SMOKE3 ("Wrong Side of the Tracks") the runs at 30 and 240 fps agree, but from 500 fps Big Smoke never gets on
CJ's bike: the mission waits for `LOCATE_CHAR_ANY_MEANS_CHAR_3D` and `IS_CHAR_ON_SCREEN` on him before it makes him a
group member again, and he was 4 m from the bike but behind the camera. The camera was 0.7 m from the bike at
1000 fps, 1.6 m at 500, 3.4 m at 240 and 7.8 m at 30, and it stayed there.

**Cause.** `CCamera::CameraColDetAndReact` (every follow camera's collision: on foot, in cars, on bikes) pulls the
camera in at once when its cone cast hits something (`gCurDistForCam`, the share of the camera's distance it keeps).
It lets it back out only on frames where the camera's wanted position moved more than `gSpeedToConsiderZoomOut`
(0.01 m) since the last frame, by `speedZoomOut` a time step but at most `gMaxAmountToZoomOutCurDistTForCamCollision`
(0.05) a frame. Both are per frame. 0.01 m a frame is 0.25 m/s at 25 fps, 1.44 m/s at 144, 5 m/s at 500, 10 m/s at
1000 and 20 m/s at 2000. So at high frame rates, once a wall, a car or a ped had pulled the camera in, it stayed in
while CJ walked, ran or drove slowly, until the next change of camera (or something closer pulled it in further).

**Measured** (scratch block: CJ put on LS airport's runway or Grove Street, the camera directly behind; the collision's
pull-in set to 0.3 of the distance, then CJ walked (stick 40 of 128, 1.6-2.0 m/s), ran (5.4 m/s) or was driven in an
Infernus held at 6 m/s; and a real collision: CJ walking down Grove Street from his door, the camera caught on the
houses at about 3 s). The camera's distance from CJ (or the car) 2 s after the pull-in, and for the real collision its
mean from 3 s to 11 s, PC / fix:

| rate | walking | running | car at 6 m/s | Grove Street walk, 3-11 s |
| --- | --- | --- | --- | --- |
| 25 | 3.58 / 3.58 m | 3.58 / 3.58 | 7.87 / 7.87 | 3.42 / 3.42 |
| 30 | 3.58 / 3.58 | 3.58 / 3.58 | 7.87 / 7.87 | 3.43 / 3.43 |
| 144 | 3.58 / 3.58 | 3.58 / 3.58 | 7.87 / 7.87 | 3.44 / 3.44 |
| 500 | **1.24** / 3.58 | 3.58 / 3.58 | 7.88 / 7.87 | **1.25** / 3.44 |
| 1000 | **1.24** / 3.58 | **1.24** / 3.58 | **2.44** / 7.88 | **1.25** / 3.45 |
| 2000 | **1.24** / 3.58 | **1.24** / 3.58 | **2.44** / 7.88 | **1.25** / 3.44 |

Under PC's code the camera stayed at the pulled-in distance for the rest of each run (11 s). At 25 and 30 fps every
logged value is the same to the bit with and without the fix. At 144 fps under PC's code it backed out faster than at
30 (the 0.05 cap a frame: 0.987 of its distance 0.5 s after the pull-in, against 0.956 at 30 fps); with the fix it backs
out as at about 31 fps (0.972 at 144, 0.966 from 500 up). With the fix SMOKE3's events (Smoke rejoining, the "You left
Big Smoke behind" messages, the chase's start) come at 30 fps's times at every rate until the autopilot's teleports
make the runs diverge.

**Fix (GTA_FIXES).** Both values are a time step's share of PC's per-frame ones, `Min(1, timestep * 0.625)`: all of
them in a frame of 32 ms or more (1.6 of time step), so PC's 25 fps and 30 fps frames keep PC's values to the bit
(#4956's rule after fpsAud4: 25 and 30 fps identical to PC), and shorter frames take 31.25 fps's per second. The
zoom-out's own rate (`speedZoomOut` times the time step) was already per time step. PC's code stays in `#else`.

Kit (zsrv's scratch): `fpsMis2/kit` (`camtest.sh`, `camsum.py`, `matrix.sh`, `rates.py`) and the measuring tree's diff.
