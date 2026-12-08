# 2026-12-05: script searchlights sweep and home in as fast at every frame rate (GTA_FIXES, fpsAD, #4956)

Part of #4956, from fpsAD's third static audit (D1 in its list on #4956). The reference for these fixes is 25 fps.

**How it was measured.** A measuring tree of main with the scene hook and a scratch test block (not committed):
headless i386 with the null renderer and null audio, address randomisation off, every frame exactly 1000/R ms of game
time ("uncapped" is the real clock). A runtime switch put the fix on and off in one binary. The test makes a script
searchlight with `CTheScripts::AddScriptSearchLight` 20 m above Grove Street and then either sweeps it with
`MoveSearchLightBetweenTwoPoints` (MOVE_SEARCHLIGHT_BETWEEN_COORDS) between two points 28 m apart at 0.1, WUZI2's
speed, for 30 s, or points it with `MoveSearchLightToEntity` (POINT_SEARCHLIGHT_AT_CHAR) at CJ standing 20 m away, at
DRUGS4's 0.2 and MAF4's 0.125, timing until `IsEntityWithinSearchLight` (IS_CHAR_IN_SEARCHLIGHT) says he's in it.

| test | 25 fps | 30 | 60 | 140 | 300 | uncapped |
| --- | --- | --- | --- | --- | --- | --- |
| sweep at 0.1, 28 m: mean speed of the aim point, PC | 2.49 m/s | 2.99 | 5.98 | 13.95 | 29.89 | 219 |
| fix | 2.49 | 2.50 | 2.50 | 2.49 | 2.49 | 2.51 |
| ends reached in 30 s, PC | 2 | 3 | 6 | 14 | 32 | 234 |
| fix | 2 | 2 | 2 | 2 | 2 | 2 |
| pointed at CJ 20 m away at 0.2: he's in it after, PC | 3.60 s | 3.00 | 1.50 | 0.64 | 0.30 | 0.04 |
| fix | 3.60 | 3.60 | 3.58 | 3.57 | 3.47 | 3.46 |
| the same at 0.125, PC | 5.76 s | 4.80 | 2.40 | 1.03 | 0.48 | 0.06 |
| fix | 5.76 | 5.73 | 5.70 | 5.68 | 5.70 | 5.55 |

The fix's small spread on the chase is where the light's 3 m cone first takes CJ in, a frame earlier or later.

**Cause.** `CTheScripts::ProcessAllSearchLights` runs once a frame from `CTheScripts::Process` and moves each light's
aim point `MoveSpeed` metres toward its goal (one of two points, a point to stop at, or an entity), with no time step.
The speed is set once by the command, so it's game code, not the scripts' calls.

**Users (main.scm disassembled).** MOVE_SEARCHLIGHT_BETWEEN_COORDS: WUZI2 (4 lights, 0.08-0.1), DRUGS4 (0.5), MAF4
(0.3). POINT_SEARCHLIGHT_AT_CHAR: DRUGS4 (7 calls, 0.2 and 0.8, a vehicle's searchlight), MAF4 (0.125), TRUTH2 and HEIST9
(10, which lands in a frame either way). MAF4 also tests IS_CHAR_IN_SEARCHLIGHT, so its lights caught CJ sooner the
higher the frame rate.

**Fix.** Under `GTA_FIXES`, the step a frame is `MoveSpeed` times the time step times
`SCRIPT_SEARCHLIGHT_PER_TIME_STEP` (0.5, script.h), both for the move and for the arrival test, as SLIDE_OBJECT's
increments are. At 25 fps nothing changes: the 25 fps results are the same with and without it.
