# 2026-12-05: SET_HEADING_FOR_ATTACHED_PLAYER turns the camera as fast at every frame rate (GTA_FIXES, fpsAE, #4956)

Part of #4956, from fpsAD's third static audit (D5 in its list on #4956). The reference for these fixes is 25 fps.

**How it was measured.** A measuring tree of main with the scene hook and a scratch test block (not committed):
headless i386 with the null renderer and null audio, address randomisation off, every frame exactly 1000/R ms of game
time ("uncapped" is the real clock, about 2,000 fps here). A runtime switch put the fix on and off in one binary. The
hook's fixed camera was left off for this test, so the game's own camera ran. The test makes a park bench by CJ and runs
the real handlers, as CASINO9 does, through a `CRunningScript` whose PC points at each command: ATTACH_CHAR_TO_OBJECT
(offset 0 0 0.5, direction 2, limit 85, the pistol: the camera goes to MODE_HELICANNON_1STPERSON, which
`Process_M16_1stPerson` runs), SET_HEADING_FOR_ATTACHED_PLAYER 30 30, then 1.5 s later SET_HEADING_FOR_ATTACHED_PLAYER
150 9 (CASINO9's turns are 60 and 120 degrees at 9), and IS_ATTACHED_PLAYER_HEADING_ACHIEVED once a frame until it
passes.

| 120 degree turn at 9 degrees a step | 25 fps | 30 | 60 | 140 | 300 | uncapped |
| --- | --- | --- | --- | --- | --- | --- |
| PC | 0.56 s | 0.47 | 0.23 | 0.10 | 0.047 | 0.006 |
| fix | 0.56 | 0.57 | 0.53 | 0.54 | 0.54 | 0.53 |

The last step snaps to the heading, as PC's does, so the fix can end up to a 25 fps frame early.

**Cause.** `Process_M16_1stPerson` (an attached player's first-person modes) and `Process_AimWeapon` (its aiming
mode) turn the camera's Beta toward the script's heading by `fCameraHeadingStepWhenPlayerIsAttached` once a frame,
and snap to it when it's nearer than a step, clearing the step so that IS_ATTACHED_PLAYER_HEADING_ACHIEVED passes.

**Users (main.scm disassembled; script.img not checked).** CASINO9 (seven turns at 9 degrees a step) and DRUGS4 (one
to 174 degrees at 8, then a wait for IS_ATTACHED_PLAYER_HEADING_ACHIEVED before the next stage). The other calls (RYDER3,
DRUGS1, DRUGS4's other two, SYN1, ZERO1, FINALEC, CASINO9's 30 30 and 270 270) have steps of 75 to 359 degrees, which
land in one or two 25 fps frames; with the fix they take the same 40 to 80 ms at every rate.

**Fix.** Under `GTA_FIXES` both sites use `ATTACHED_HEADING_STEP`, the script's step times the time step times
`ATTACHED_HEADING_STEP_PER_TIME_STEP` (0.5, Camera.cpp), as #5298 does for ROTATE_OBJECT. In PC's build the macro is
the script's step itself, so the code is unchanged. At 25 fps nothing changes.
