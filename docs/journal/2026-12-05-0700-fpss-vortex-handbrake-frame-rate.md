# 2026-12-05: the Vortex's handbrake turn follows the stick at every frame rate (GTA_FIXES, fpsS, #4956)

Part of #4427 and #4956, item O16 of fpsO's second static audit of src/Game (a multiplier applied once a frame against
a pull per time step). The reference for these fixes is 25 fps.

**Measured.** A scratch test block on `scene-hook.patch` (not committed) in the headless i386 Linux port (null
renderer, game data from a retail install). A Vortex with CJ warped in as its driver on LS airport's south runway, full
throttle and the handbrake held throughout; the stick full right for 3 s, then full left for 3 s, then centred for 3 s.
Logged: `m_fYawControl` at the end of each phase and the turn rate (degrees a second, negative to the right) over each
phase's last second. Every frame is exactly 1000/R ms of game time (a scratch line in `CTimer::Update`); uncapped is the
port's own rate on the real clock (about 3,100-3,300 fps). "PC" is main's code, which is PC's here.

| rate | PC: yaw right / left / centred | PC: turn right / left / centred | fix: yaw right / left / centred | fix: turn right / left / centred |
| --- | --- | --- | --- | --- |
| 25 fps | 1.5 / -1.5 / 0.0 | -153 / 117 / 10 | 1.5 / -1.5 / 0.0 | -153 / 117 / 10 |
| 30 fps | 1.5 / -1.5 / -1.5 | -149 / 118 / 243 | 1.5 / -1.5 / 0.0 | -149 / 118 / 10 |
| 60 fps | 1.5 / 1.5 / 1.5 | -153 / -248 / -248 | 1.5 / -1.5 / 0.0 | -154 / 118 / 11 |
| 140 fps | 1.5 / 1.5 / 1.5 | -156 / -247 / -248 | 1.5 / -1.5 / 0.0 | -156 / 119 / 12 |
| 300 fps | 1.5 / 1.5 / 1.5 | -158 / -247 / -247 | 1.5 / -1.5 / 0.0 | -157 / 118 / 13 |
| uncapped | 1.5 / 1.5 / 1.5 | -158 / -246 / -247 | 1.5 / -1.5 / 0.0 | -158 / 121 / 12 |

At 25 fps the handbrake turn follows the stick: full lock one way, then the other, then nearly straight. From 30 fps PC's
yaw sticks at full lock while the handbrake is held: at 30 fps it doesn't come back when the stick is centred, and from
60 fps not even with full opposite stick, so the Vortex spins on at about 247 degrees a second until the handbrake is let
go.

**Cause.** `CPlane::ProcessControlInputs` pulls the Vortex's `m_fYawControl` towards the stick by 0.2 a time step and
clamps it to [-1, 1]; then, with the handbrake on, it multiplies the steer angle and `m_fYawControl` by 1.5, and the
yaw keeps that 1.5 into the next frame. At 25 fps (a frame of 2.0 of time step) the pull takes 0.4 of the way to the
stick, so the yaw keeps 0.6 x 1.5 = 0.9 of itself a frame and follows the stick. At a shorter frame the pull takes less
and the 1.5 more than makes up for it: 0.83 x 1.5 = 1.25 a frame at 60 fps, 1.39 at 140, so the yaw grows to the clamp
whatever the stick says.

**The change.** With the handbrake on, the Vortex's yaw takes 25 fps's step once every 40 ms of the game clock (PC's
frame at its 25 fps, `VORTEX_HANDBRAKE_YAW_FRAME_MS`): the pull with a time step of 2.0
(`VORTEX_HANDBRAKE_YAW_TIME_STEP`), the clamp and the 1.5, on a frame where the clock crosses a 40 ms boundary (#5151's
and #5167's form). In between the yaw, with its 1.5, is kept as it is, and the steer angle is made from it (so it has
its 1.5 too). Without the handbrake nothing changes. At 25 fps every frame crosses a boundary and has a time step of
2.0, so nothing changes there either.

cl 13 compiles it (`build.py --nonmatching --fixes`). The matching builds don't define `GTA_FIXES`.
