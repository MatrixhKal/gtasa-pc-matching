# 2026-12-05: the mouse turns a car or quad in the air as far at every frame rate (GTA_FIXES, fpsAG, #4956)

Part of #4956, from fpsAD's third static audit (D19 in its list on #4956). The reference for these fixes is 25 fps.

**How it was measured.** A measuring tree of main with the scene hook and a scratch test block (not committed):
headless i386 with the null renderer and null audio, address randomisation off, every frame exactly 1000/R ms of game
time ("uncapped" is the real clock, about 1,400-1,900 fps here). A runtime switch put the fix on and off in one binary.
CJ is put in the scene's Infernus or a Quadbike, which is lifted 150 m up and let fall, still; mouse steering is on
(`CVehicle::m_bEnableMouseSteering`, which `GTA_FIXES` asks for since the SilentPatch fix). From 0.2 to 0.6 s the
mouse's movement is 400 counts to the right in all, spread evenly over the frames' time (the test sets
`NewMouseControllerState.m_AmountMoved` in `CPad::UpdatePads`), as a hand moving the mouse the same distance in the same
time. The vehicle rolls; the roll at 1.2 s:

| roll after 400 counts (deg) | 25 fps | 30 | 60 | 140 | 300 | uncapped |
| --- | --- | --- | --- | --- | --- | --- |
| Quadbike: PC | 23.0 | 19.7 | 9.6 | 4.1 | 1.9 | 0.2 |
| fix | 23.0 | 23.7 | 23.1 | 22.8 | 22.6 | 22.6 |
| Infernus: PC | 23.6 | 20.4 | 9.9 | 4.2 | 1.9 | 0.2 |
| fix | 23.6 | 24.4 | 23.8 | 23.5 | 23.3 | 23.2 |

The roll rate at 0.6 s, when the movement ends, follows the same shares (quad 31.1 deg/s at 25 fps, 5.5 at 140, 2.6 at
300, 0.3 uncapped; 30.6-31.1 with the fix).

**Cause.** In the air, `CAutomobile::ProcessControl` and `CQuadBike::ProcessControl` take the frame's mouse movement times
`CAR_INAIR_MOUSE_MULT` (0.02) or `QUAD_INAIR_MOUSE_MULT` (0.01) as the stick, and apply a torque of the stick times the
time step. A movement of the hand gives fewer counts a frame the more frames it is spread over, and each frame's torque
is also smaller by the time step, so the turn it gives falls with the frame rate: 18% of 25 fps' at 140 fps, 8% at 300.
The pad's stick has no such loss (its position, not its movement, is the input).

**The change.** Under `GTA_FIXES` the frame's mouse movement is taken as a 25 fps frame's: times
`CAR_INAIR_MOUSE_TIME_STEP` / `QUAD_INAIR_MOUSE_TIME_STEP` (2.0, PC's 25 fps time step) over the time step (at least
0.01, as the swimming fix does), before the same clamp to 1.5. At 25 fps the factor is 1, so nothing changes; the 1.5
clamp is then the same mouse speed at every rate.
