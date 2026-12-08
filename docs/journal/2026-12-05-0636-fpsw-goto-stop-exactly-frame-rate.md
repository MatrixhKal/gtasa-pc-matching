# 2026-12-05: peds told to stop exactly at a point stop there at every frame rate (GTA_FIXES, fpsW, #4956)

Part of #4427 and #4956: the residual fpsR left after #5212 (O5 of fpsO's second static audit): with the partner walk's
timeout fixed, two greeting peds still stopped 1.8 m apart at 300 fps and uncapped, not 1.0, and greeted 1.4 s later.

**Measured.** Scratch test blocks on `scene-hook.patch` (not committed) in the headless i386 Linux port (null renderer,
game data from a retail install), at LS airport's south runway. Every frame is exactly 1000/R ms of game time (a scratch
line in `CTimer::Update`); uncapped is the port's own rate on the real clock (about 3,500 fps). "PC" is main's code,
which is PC's here.

*A walk to a point.* A mission ped (male01) told to walk 8 m and stop exactly there, as `TASK_GO_STRAIGHT_TO_COORD`
does (`CTaskComplexGoToPointAndStandStill` with `bStopExactly`). Where it stands 3 s after the walk ends, from the point:

| rate | PC: walk | PC: run | fix: walk | fix: run |
| --- | --- | --- | --- | --- |
| 25 fps | 0.001 m | 0.057 m | 0.001 m | 0.057 m |
| 30 fps | 0.001 m | - | 0.001 m | - |
| 60 fps | 0.002 m | - | 0.002 m | - |
| 140 fps | 0.006 m | 0.055 m | 0.006 m | 0.055 m |
| 300 fps | 0.399 m | 0.055 m | 0.012 m | 0.055 m |
| uncapped | 0.405 m | 0.741 m | 0.007 m | 0.120 m |

*Two greeting peds* (fpsR's test: `TASK_GREET_PARTNER`'s pair of tasks, 8 m apart). How far apart they stop, and when
they greet:

| rate | PC: apart | PC: greet | fix: apart | fix: greet |
| --- | --- | --- | --- | --- |
| 25 fps | 1.00 m | 3.48 s | 1.00 m | 3.48 s |
| 30 fps | 1.00 m | 3.40 s | 1.00 m | 3.40 s |
| 60 fps | 1.00 m | 3.35 s | 1.00 m | 3.35 s |
| 140 fps | 1.00 m | 3.34 s | 1.00 m | 3.34 s |
| 300 fps | 1.80 m | 4.81 s | 1.00 m | 3.33 s |
| uncapped | 1.80 m | 4.78 s | 1.00 m | 3.37 s |

**Cause.** With `bStopExactly`, `CTaskComplexGoToPointAndStandStill` ends the walk 0.5 m from the point (1 m running) and
lets the ped glide the rest while its walk blends to the idle, at a rate worked out from the distance left and the ped's
extracted velocity. That velocity (`m_extractedVelocity.y`) is how far the walk animation moved the ped this frame, and
below `GOTO_STOP_MIN_EXTRACTED_SPEED` (0.01) the ped counts as stopped: its idle blends in at once (8.0) and it stops
where it is. A walk moves a ped 0.061 m a frame at 25 fps, 0.011 at 140 and 0.005 at 300, so from about 150 fps (a run
from about 400) every ped stopped 0.4 m short (0.7 m running). The partner tasks walk both peds to points 1 m apart with
it, and their fine tuning then closed the 0.8 m at 0.02 m a step. The blend rate itself is per time step already.

**The change.** `GOTO_STOP_MIN_EXTRACTED_SPEED_PER_TIME_STEP` (0.005): the floor is 0.005 a time step, PC's 0.01 a frame
at its 25 fps (#5137's rule for a threshold worth a frame). At 25 fps nothing changes. Besides the partner tasks (deals,
greets, chats, shoves) the stop is used by the scripts' `TASK_GO_STRAIGHT_TO_COORD`, a ped walking to pick something up
and a ped walking to lean on a wall.

cl 13 compiles it (`build.py --nonmatching --fixes`). The matching builds don't define `GTA_FIXES`.
