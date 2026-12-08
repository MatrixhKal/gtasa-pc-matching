# 2026-12-05: ROTATE_OBJECT turns objects as fast at every frame rate (GTA_FIXES, fpsAD, #4956)

Part of #4956, from fpsAD's third static audit (D2 in its list on #4956). SLIDE_OBJECT was fixed by #5208 (item 44,
Robbing Uncle Sam's door); ROTATE_OBJECT, next to it in script4.cpp, has the same shape and wasn't. The reference for
these fixes is 25 fps.

**How it was measured.** A measuring tree of main with the scene hook and a scratch test block (not committed):
headless i386 with the null renderer and null audio, address randomisation off, every frame exactly 1000/R ms of game
time ("uncapped" is the real clock). A runtime switch put the fix on and off in one binary. The test makes a park bench
beside CJ and runs the real ROTATE_OBJECT handler on it once a frame, as a mission's `WAIT 0` loop does, through a
`CRunningScript` whose PC points at the command (no collision test), until the compare flag says it has arrived.

| turn (step a call) | 25 fps | 30 | 60 | 140 | 300 | uncapped |
| --- | --- | --- | --- | --- | --- | --- |
| 0 to 90 degrees at 2 (WUZI5, HEIST9): PC | 1.80 s | 1.50 | 0.75 | 0.32 | 0.15 | 0.02 |
| fix | 1.80 | 1.83 | 1.82 | 1.81 | 1.80 | 1.80 |
| 0 to 180 at 3 (HEIST9): PC | 2.44 | 2.03 | 1.02 | 0.44 | 0.20 | 0.03 |
| fix | 2.44 | 2.43 | 2.42 | 2.41 | 2.40 | 2.40 |
| 0 to 180 at 10 (TRUTH1): PC | 0.76 | 0.63 | 0.32 | 0.14 | 0.06 | 0.01 |
| fix | 0.76 | 0.73 | 0.73 | 0.72 | 0.72 | 0.72 |

The fix's last step snaps to the target, as PC's does, so the end can come up to a 25 fps frame early.

**Cause.** The handler turns the object `RotationStep` degrees toward the target once a call, and returns "arrived" in
the compare flag, so missions call it from their per-frame loops until it does.

**Users (main.scm disassembled; script.img not checked).** Steps under 90 degrees: WUZI5 (2 degrees, two objects and
a third global one), HEIST9 (2 and 3; the 3 degree one in a `WAIT 0` loop of its own) and TRUTH1 (10, six objects). The
rest (MAIN, INITIAL, RIOT2) use 90 or 360, which land in one call at any rate.

**Fix.** Under `GTA_FIXES`, the step is multiplied by the time step times `SCRIPT_ROTATE_PER_TIME_STEP` (0.5,
script.h), as SLIDE_OBJECT's increments are. At 25 fps nothing changes.
