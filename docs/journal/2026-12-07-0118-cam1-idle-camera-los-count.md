# 2026-12-07: the idle camera gives up a hidden target at once at high frame rates (GTA_FIXES, cam1, #4956)

Third fix out of the user's camera audit (the method is in `2026-12-07-0034-cam1-aim-camera-frame-rate.md`, the audit's
table in its results comment on #4956, which listed this as a candidate). The user approved fixing it (2026-12-07).

**Cause.** `CIdleCam::IsTargetValid` counts the calls that find the idle camera's target (a ped or car it turned to)
out of sight, in `targetLOSCounter`. Over 10 the camera zooms back out (`ProcessFOVZoom`); at 14
(`targetLOSFramestoReject`) it stops following the target and holds its last look (`ProcessSlerp`); over 14 the target
is no longer valid and `ProcessTargetSelection` turns back to CJ. The count only goes up, so short blocks add up
until the next target. `IsTargetValid` is called two or three times a frame, so the times shrink with the frame rate.
The idle camera's other counts are already in game time: the idle ticker is milliseconds, and the target, zoom and
slerp times are the clock's milliseconds (#4956's earlier fixes). `lastFrameProcessed` only spots the first frame.

**Measured.** The measuring tree of the aim cameras' entry, with a scratch hook in `CIdleCam` (logging, and the idle
camera's start cut from 90 s to 3 s): CJ standing on LS airport's south runway, a ped (model 7) held 20 m in front of
him, and the idle camera set on the ped once it has started. At 10 s of game time the ped is moved 30 m down under the
runway, out of sight, and held there. The times are from the first call that finds it hidden, two runs a rate, PC / fix:

| rate | zoom back out (over 10) | stop following (14) | turn back to CJ |
| --- | --- | --- | --- |
| 25 | 200 / 200 ms | 280 / 280 ms | 280 / 280 ms |
| 60 | **84** / 200 | **117** / 284 | **117** / 284 |
| 140 | **36** / 200 | **50** / 279 | **50** / 279 |
| 225 | **23** / 200 | **31** / 281 | **31** / 281 |
| ~215, uneven frames | **25** / 200 | **35** / 280 | **35** / 280 |
| ~280, uneven frames | **19** / 200 | **28** / 281 | **28** / 281 |
| 300 | **17** / 200 | **23** / 280 | **23** / 280 |
| uncapped (~4,000) | **1** / 200 | **1** / 280 | **1** / 280 |

So at high frame rates the idle camera dropped a ped the moment a lamp post or a parked car passed in front of it.

**Fix (GTA_FIXES).** The count goes by the time step, `IDLE_CAM_LOS_COUNT_PER_TIME_STEP` (0.5) times the time step a
call, 1 a call at 25 fps, the form of #5451's cinematic camera counts. `targetLOSCounter` is a float under `GTA_FIXES`
(same size). Its tests against 10 and 14 stay, and the reject test is on the count before the call's step, as PC's
post-increment. At 25 fps nothing changes.
