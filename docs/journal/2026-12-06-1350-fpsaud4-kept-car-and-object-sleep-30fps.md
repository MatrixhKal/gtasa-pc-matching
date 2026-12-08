# 2026-12-06: a kept car out of range and an object stay asleep between the still test's counts (GTA_FIXES, fpsAud4, #4956)

**Done.** Part of a 30 fps audit of every merged #4956 fix, after #5401. #5203 counts `m_nNoOfStaticFrames` only on
frames that start a new 40 ms of the game clock. #5413 left a sleeping car, bike or derailed train one over the cap
(`STATIC_TEST_ASLEEP_FRAMES`), so the every-frame test `> PHYSICAL_MAX_STATIC_FRAMES` holds between counts. Two places
still put the count back at the cap:
- `CCarCtrl::PossiblyRemoveVehicle` sets it every frame for a kept car (one of the player's last two, `apCarsToKeep`)
  that is out of range: past 45 m off screen. It runs after `CWorld::Process`, so it undid #5413's 11 every frame. On
  each frame that starts no new 40 ms (one in six at 30 fps) the car was awake unless `bForceStatic` held it, and
  `bForceStatic` needs the rear right wheel's line to touch something. A car on its roof or side, or a fallen bike,
  ran its physics on those frames. A derailed train has no `bForceStatic` at all.
- `CObject::ProcessControl` (#5413 left it, since `SetIsStatic` lasts). But an animated object never goes static, so
  it takes the test every frame, and any object woken without moving (`SetIsStatic(false)`) re-tests from the cap.

Measured headless (x86-64 null-renderer port, scratch scene hook and probe, never committed; every frame exactly
1000/R ms). "main" is origin/main, "PC" is #5203's and #5413's blocks off.

An Infernus put on its roof 25 m behind the camera on the airport runway, registered as a kept car, left to settle
10 s; then the player is moved 62 m away (out of range). Frames in the next 20 s in which the car moved or turned at
all, and where it ended:

| build | 25 fps | 30 fps | 60 fps | 144 fps |
| --- | --- | --- | --- | --- |
| main | 13 of 600 | **163 of 900** | **1062 of 1800** | **3142 of 4200** |
| this change | 13 of 600 | 15 of 900 | 28 of 1800 | 59 of 4200 |
| PC | 13 of 600 | 15 of 900 | 57 of 1800 | 70 of 4200 |

The 13-15 frames are the car's last settling onto its roof, the same in every build at 25 and 30 fps. At 30 fps the
change's end position is PC's to 1 mm (z 13.124 against main's 13.101). Upright, the same car never moved in any build
(`bForceStatic` holds it).

A traffic cone dropped tilted on the runway, then woken without an impulse (`SetIsStatic(false)`) once a second, 20
times. Physics frames each wake ran before the cone was static again: main 0 / 0 / 1 / 3 at 25 / 30 / 60 / 144 fps;
this change and PC 0 at every rate. The first rest is the same in main and the change (2.40 s at 30 fps, up.z 0.878).

**Decided.** Both places leave `STATIC_TEST_ASLEEP_FRAMES` under `GTA_FIXES`, as #5413 does for the vehicles. A still
vehicle or object then sleeps on its next frame whether or not that frame counts, which is what PC's 10 -> 11 does;
one that moves still resets the count to 0. Nothing changes at 25 fps.

**Next.** No other writer leaves the count at the cap: every other write is 0 (a wake). Trailer.cpp's `!m_nNoOfStaticFrames`
(the support leg) only reads it.
