# 2026-12-07: the cinematic cameras' blocked-view counts at high frame rates (GTA_FIXES, cam1, #4956)

Second fix out of the user's camera audit (2026-12-07; the aim cameras' fix and the method are in
`2026-12-07-0034-cam1-aim-camera-frame-rate.md`, the full mode-by-rate table in the results comment on #4956).

**Found by reading.** fpsQ (#5209) made the cam man's blocked-view count (`Process_DW_CamManCam`'s `timeout`) go by the
time step and noted it alone. The other cinematic cameras have the same kind of counts, one a call:
- `Process_DW_HeliChaseCam`: `gFramesBeenOutOfSight` (the view of the car blocked for 60 more calls than clear: give
  the car up and look at where it was), `gLockDestTimeOut` (30 calls of that before the shot ends) and `gTimeSlowTime`
  (100 calls of slowed swing past a building before the shot ends);
- `Process_DW_BirdyCam`'s `timeout` (30), `Process_DW_PlaneSpotterCam`'s and `Process_DW_PlaneCam1/2/3`'s (100 each).

The cinematic camera calls each twice a frame (its test of the mode and the camera's own pass).

**Measured.** The measuring tree of the aim cameras' entry, with a "cine" scene: CJ in an Infernus on the autopilot
(`MISSION_CRUISE` at 15, joined to the road nodes at Grove Street), the cinematic camera forced
(`TheCamera.ForceCinemaCam(true)`, as the script command does), 180 s of game time a run, two runs a rate. The scratch
block printed, at each give-up, how long the view had been blocked since it was last clear. A runtime switch put the
fix on and off.

| rate | heli chase: blocked before it gives the car up, PC / fix | then the shot ends after, PC / fix | birdy: blocked before it gives up, PC / fix |
| --- | --- | --- | --- |
| 25 | 1,240 ms (4 times) / 1,230 (4) | 600 / 610 ms | 640 ms (1) / 613 (3) |
| 60 | **517** (7) / 1,205 (3) | **250** / 608 | **200** (2) / 608 (2) |
| 140 | **196** (2) / 1,125 (4) | **107** / 602 | **114** (7) / 548 (5) |
| 300 | **103** (6) / 1,201 (3) | **50** / 601 | **53** (7) / 602 (4) |
| uncapped (~4,000) | **17** (9) / 1,200 (3) | **8** / 600 | **10** (6) / 555 (6) |

(The fixed runs' birdy times under 600 ms are views that were clear for a moment in between: the count goes up while
clear.) So at high frame rates a pole, a tree or a corner of a building between the camera and the car for a tenth of
a second, or a few milliseconds uncapped, ended the heli chase's shot, and the birdy's (in the 360 s at each rate: the heli
gave the car up 4 times at 25 fps, 7 at 60, 7 at 300 and 9 uncapped; with the fix 3-4 at every rate). The shots are picked at random, so their counts and lengths are noisy
between runs; the blocked times above are not.

**Fix (GTA_FIXES).** Each count goes by the time step, `CINEY_CAM_COUNT_PER_TIME_STEP` (0.5) times the time step a
call: 1 a call at 25 fps, as #5209's cam man. The counts are floats under `GTA_FIXES` (the heli's two members of
`CHeliCamSettings` keep their size). The tests are written as #5209's (`count -= step; if (count < 0)`, and the clear
branch `if (count > default) count = default; else count += step`), which give PC's calls at a step of 1. At 25 fps
nothing changes.

**Not measured:** the plane spotter's and the three plane cameras' counts, the same code, only by reading (they need a
plane flown past terrain). The idle camera's `targetLOSCounter` (14 calls with the target out of sight before it looks
back at the player) is a count of frames too; it's left, as the idle camera only picks peds and cars that pass.
