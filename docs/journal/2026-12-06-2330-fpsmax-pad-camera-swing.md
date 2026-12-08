# 2026-12-06: the pad's on-foot camera swings round behind the player at high frame rates (GTA_FIXES, fpsMax, #4956)

Part of #4956. #5434 (fpsMis2) fixed the car camera's swing, which divides by `Max(1, timestep)`, and left
`Process_FollowPed_SA`'s same line: on PC the on-foot camera is the mouse camera, which doesn't swing. With a pad
(the menu's joypad controls, `CCamera::m_bUseMouse3rdPerson` off) it does, and so does the camera-behind button.

**Measured.** A measuring tree of main with the scene hook and a scratch test block (not committed): headless
**x86-64** Release (`-O3`), null renderer and audio, `setarch -R`, every frame exactly 1000/R ms of game time, fpsF's
save. A runtime switch put the fix on and off in one binary. CJ stood on LS airport's runway with the pad's camera
directly behind him. Two tests, PC / fix:
- **Swing:** the left stick held fully right, so CJ runs square to the camera, and the camera swings round after him
  (he runs in a circle, the camera following). The camera's turn in degrees a second, 1.5-5.5 s in.
- **Camera-behind button** (`LeftShoulder1`): CJ turned 120° from the camera, standing, the button held. Degrees left
  between the camera and CJ's back after 0.5, 1 and 2 s.

| rate | swing (°/s) | button: 0.5 s | button: 1 s | button: 2 s |
| --- | --- | --- | --- | --- |
| 25 | 125 / 125 | 73 / 73 | 22 / 22 | 0.5 / 0.5 |
| 30 | 125 / 125 | 75 / 75 | 20 / 20 | 0.5 / 0.5 |
| 60 | 105 / 126 | 80 / 72 | 33 / 20 | 2.2 / 0.5 |
| 144 | 44 / 126 | 104 / 73 | 84 / 20 | 44 / 0.5 |
| 500 | 13 / 126 | 115 / 73 | 110 / 21 | 98 / 0.5 |
| 1000 | 6 / 126 | 118 / 73 | 115 / 21 | 109 / 0.5 |
| 2000 | 3 / 126 | 119 / 73 | 117 / 21 | 115 / 0.5 |

At 25 and 30 fps every logged value is the same to the bit with and without the fix.

**Cause.** `CCam::Process_FollowPed_SA` works out the turn this frame's share of the swing would make (`fTargetDiff`:
the time step × `fDiffBetaSwing` × CJ's speed, or, with the camera-behind button, half the time step's share), then
makes it a speed a time step, `fCamControlBetaSpeed = (fTargetBeta - Beta) / Max(1, timestep)`. That speed is eased
and added to `Beta`, times the time step. With frames of 20 ms or more (50 fps or less) that's independent of the frame
rate. Shorter frames divide by 1, so the speed is only the time step's share of what it should be, as in #5434's car
camera.

**Fix (GTA_FIXES).** The division is by the time step itself, at least `TIMER_MIN_TIME_STEP` (0.01), as #5434's. With
frames of 20 ms or more `Max(1, timestep)` already was the time step, so PC's 25 and 30 fps don't change. PC's code
(and its `RV` note) stays in `#else`. The mouse camera is unchanged: it zeroes `BetaSpeed` and turns `Beta` by the
mouse's counts alone.

**Left.** `Process_Cam_TwoPlayer` has the same line, but PC's main.scm jumps over its `CREATE_PLAYER 1`, so the
two-player camera isn't reached on PC; it isn't changed.

Kit (zsrv's scratch): `fpsMax/kit` (`mxtest.sh`, `pedcam.py`, the measuring tree's diff with `mx.inc`).
