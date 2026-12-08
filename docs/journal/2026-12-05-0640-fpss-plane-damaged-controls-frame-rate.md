# 2026-12-05: a damaged plane answers the stick as much at every frame rate (GTA_FIXES, fpsS, #4956)

Part of #4427 and #4956, item O9 of fpsO's second static audit of src/Game (a damping applied once a frame, fpsJ's shape,
missed by the first audit). The reference for these fixes is 25 fps.

**Measured.** A scratch test block on `scene-hook.patch` (not committed) in the headless i386 Linux port (null
renderer, game data from a retail install). A Dodo with CJ warped in as its driver is put 300 m above LS airport's
south runway at 40 m/s, full throttle, one part damaged (the left aileron, bashed or missing), and the stick is held
full left from 0.5 s. Logged: the mean `m_fRollControl` from 1.5 s to 5 s (full stick is 1), and the time from the
stick to a 90 degree bank. Every frame is exactly 1000/R ms of game time (a scratch line in `CTimer::Update`); uncapped
is the port's own rate on the real clock (about 3,300-3,600 fps). "PC" is main's code, which is PC's here. The runs
aren't bit-for-bit repeatable (the damage's random wobble), so 25 fps gives 0.61-0.64 run to run.

| rate | PC, bashed: control | 90 degrees | fix, bashed: control | 90 degrees | PC, missing: control | 90 degrees | fix, missing: control | 90 degrees |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 25 fps | 0.62 | 1.78 s | 0.64 | 1.74 s | 0.34 | 2.58 s | 0.39 | 2.10 s |
| 30 fps | 0.56 | 1.83 s | 0.63 | 1.77 s | 0.34 | 2.87 s | 0.43 | 2.60 s |
| 60 fps | 0.39 | 2.23 s | 0.64 | 1.68 s | 0.20 | not in 4.5 s | 0.38 | 2.13 s |
| 140 fps | 0.22 | not in 4.5 s | 0.64 | 1.64 s | 0.10 | not in 4.5 s | 0.42 | 2.06 s |
| 300 fps | 0.12 | not in 4.5 s | 0.64 | 1.66 s | 0.05 | not in 4.5 s | 0.43 | 2.13 s |
| uncapped | 0.01 | not in 4.5 s | 0.64 | 1.65 s | 0.00 | not in 4.5 s | 0.44 | 2.05 s |

With no damage the control is 1.00 at every rate and the bank takes 1.36-1.50 s. PC's damaged plane answers less of
the stick the higher the frame rate, and uncapped hardly at all: from 140 fps a plane with one bashed aileron doesn't
bank to 90 degrees in 4.5 s. A damaged rudder (yaw) and elevators (pitch) go through the same lines.

**Cause.** `CPlane::ProcessFlyingCarStuff` runs once a frame. For each bashed (level 1) or missing (level 2) rudder,
elevator or aileron it multiplies the player's control by `1 - 0.2 * level` (0.8 or 0.6), a damping a frame, while
`CPlane::ProcessControlInputs` pulls the control towards the stick by 0.2 a time step. The control settles where the
two balance: 62% of the stick for a bashed part at 25 fps (0.32 / 0.52), 22% at 140, 12% at 300; 37%, 10% and 5% for a
missing one.

**The change.** The damping is per time step, `Pow(root, timeStep)` with the 25 fps frame's share's square root
(#5137's form): `PLANE_BASHED_CONTROL_KEEP_PER_TIME_STEP` 0.8944272f (sqrt(0.8)) and
`PLANE_MISSING_CONTROL_KEEP_PER_TIME_STEP` 0.7745967f (sqrt(0.6)). At 25 fps a frame is 2.0 of time step, so the
damping is PC's 0.8 and 0.6: 0.7745967f squares to 0.6f exactly; no float squares to 0.8f, and the nearest root,
0.8944272f, gives the float one below it (#5188's check). At other rates the control settles at 25 fps's share.

cl 13 compiles it (`build.py --nonmatching --fixes`). The matching builds don't define `GTA_FIXES`.
