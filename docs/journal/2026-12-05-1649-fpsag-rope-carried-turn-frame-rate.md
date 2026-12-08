# 2026-12-05: a car on the magnet or a crane turns to hang along the rope as fast at every frame rate (GTA_FIXES, fpsAG, #4956)

Part of #4956, from fpsAD's third static audit (D21 in its list on #4956). The reference for these fixes is 25 fps.

**How it was measured.** A measuring tree of main with the scene hook and a scratch test block (not committed):
headless i386 with the null renderer and null audio, address randomisation off, every frame exactly 1000/R ms of game
time ("uncapped" is the real clock, about 2,000 fps here). A runtime switch put the fix on and off in one binary. As in
#5172's test, a Leviathan's magnet is held 25 m over the scene's Infernus in Grove Street and picks it up at 1 s; at 4 s,
the car hanging still, it is turned 60 degrees about its own forward axis (its turn speed zeroed), as when the magnet
takes a car off a slope or it is knocked. The time its up vector takes to come back within 10 and 5 degrees of the
rope's line:

| a carried car tilted 60 degrees: back within 10 deg (5 deg) | 25 fps | 30 | 60 | 140 | 300 | uncapped |
| --- | --- | --- | --- | --- | --- | --- |
| PC | 0.76 s (1.00) | 0.63 (0.83) | 0.32 (0.42) | 0.14 (0.18) | 0.06 (0.08) | 0.01 (0.02) |
| fix | 0.76 s (1.00) | 0.73 (1.00) | 0.73 (1.00) | 0.72 (0.99) | 0.72 (0.98) | 0.72 (0.98) |

At 3 s it hangs along the rope (under 0.05 degrees off) at every rate, with and without the fix, still carried.

**Cause.** `CRope::Update` turns the carried object towards hanging along the rope by blending its matrix 0.1 of the way
to `ForceUpVector(-Diff)`'s a frame, outside #5172's block. The rope's points fall and are damped by the time step, and the winch winds by it. So a carried car settles in about the same number of frames at every rate: 0.76 s at
25 fps, 0.06 s at 300, where it snaps round.

**The change.** Under `GTA_FIXES` (Ropes.cpp) the share it turns is `1 - Pow(ROPE_CARRIED_TURN_KEEP_PER_TIME_STEP, time
step)`: it keeps 0.9486833 (the root of 0.9) of the way a time step, 0.9 over PC's 25 fps frame (2.0 of time step;
#5137's rule for a factor a frame), defined in ropes.h beside #5172's constant. At 25 fps that is 0.1, so nothing
changes.
