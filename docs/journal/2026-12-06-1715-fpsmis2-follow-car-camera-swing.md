# 2026-12-06: the car camera swings round behind the car at high frame rates (GTA_FIXES, fpsMis2, #4956)

Part of #4956, from fpsMis2's mission-level runs at 30, 240, 500, 1000 and 2000 fps (fpsF's save, game clock 27.6 h).
#5426 (jit1) fixed the follow cameras' least speeds and angles. This is a different term in the same function, and it
is still there with #5426.

**How it was found.** A measuring tree of main (with #5426) plus the scene hook, hookA's mission start and fpsMis's
scratch logger and autopilot (not committed): headless **x86-64** Release (`-O3`, clang 21 from the nix shell), null
renderer and audio, `setarch -R`, every frame exactly 1000/R ms of game time. In DRIV3 the autopilot puts CJ's car
behind the chase target, and the target sets off only once `IS_CAR_ON_SCREEN` sees it (or CJ comes within 100 m of a
spot). From the same spawn, at 30 fps the camera turned 6° round as CJ's car settled and the chase started; from
500 fps it didn't turn, and in 6 of 7 such runs the target sat still for the rest of the run. That led to the test
below. DRIV3 itself isn't settled by this fix: the turn there comes while the car drops onto its wheels after the
warp, and with the fix it still doesn't come at 240 or 500 fps. The target sits at the edge of the view, so whether
the chase starts is down to a few degrees; it started at 500 and not at 240 with the fix. That's left open.

**Measured** (scratch block: CJ put in an Infernus on LS airport's runway, the camera directly behind, then the car
turned 40° under the camera and held at a steady speed). The angle between the camera and the car, in degrees, 4 s
later, PC / fix:

| rate | 2 m/s | 6 m/s | 15 m/s |
| --- | --- | --- | --- |
| 25 | 19.3 / 19.3 | 5.1 / 5.1 | 0.3 / 0.3 |
| 30 | 19.0 / 19.0 | 5.0 / 5.0 | 0.3 / 0.3 |
| 144 | 30.2 / 18.6 | 17.9 / 4.9 | 6.3 / 0.3 |
| 500 | **40.0** / 18.9 | 31.2 / 4.4 | 22.0 / 0.3 |
| 1000 | **40.0** / 19.0 | 35.3 / 4.6 | 29.5 / 0.7 |
| 2000 | **40.0** / 16.2 | **40.0** / 4.6 | 31.5 / 2.6 |

At 25 and 30 fps every logged value is the same to the bit with and without the fix.

**Cause.** `CCam::Process_FollowCar_SA` (cars, bikes, boats and the rest of the follow-car cameras) swings the camera
round behind the car's movement: it works out the turn this frame's share of the swing would make (`fTargetDiff`, the
time step times `fDiffBetaSwing` times the car's sideways speed against the camera) and turns that into a speed a time
step, `fCamControlBetaSpeed = (fTargetBeta - Beta) / Max(1, timestep)`, which is eased and added to `Beta` times the
time step. With frames of 20 ms or more (50 fps or less) that's frame-rate independent. Shorter frames divide by 1
instead of the time step, so the speed is the time step's share of what it should be, and the swing a second falls
with the frame rate: about 0.35 of 25 fps's at 144 fps, a tenth at 500. At 2000 fps the speed falls under
`fCarBetaSpeedMin` (0.0001), so the camera doesn't swing at all, as at 500 fps when the car is slow.

**Fix (GTA_FIXES).** The division is by the time step itself, at least `TIMER_MIN_TIME_STEP` (0.01, the timer's own
least step outside a pause). With frames of 20 ms or more `Max(1, timestep)` was already the time step, so PC's 25 and
30 fps don't change (#4956's rule after fpsAud4). PC's code stays in `#else`.

**Left.** `Process_FollowPed_SA` and `Process_Cam_TwoPlayer` have the same line. On PC the on-foot camera is the mouse
camera, and neither the swing nor the force-behind button (`LeftShoulder1`) reached that code in the measuring runs, so
it wasn't changed. `CCam::Process`'s player position trend divides by `Max(1, timestep)` too.

Kit (zsrv's scratch): `fpsMis2/kit` (`camtest.sh` with `FM_YAW`, `matrix.sh`, `rates.py`) and the measuring tree's diff.
