# 2026-12-06: a car put to sleep stays asleep between the still test's counts (GTA_FIXES, ryderA, #5401)

**Done.** #5401 (Linux x86-64 playtest, 30 fps): in Robbing Uncle Sam, Ryder's van flies off when the last crate's
cutscene ends. Reproduced headless with the x86-64 null-renderer port and #5342's mission hook (RYDER2 started from
fpsF's save, the mission driven to its last crate by a scratch director that is never committed: the player in the
forklift 6.5 m behind the van, the sixth crate on the van's locate point). Every frame exactly 1000/R ms of game time.
"before" is origin/main, "after" is the change below, "PC" is `-DGTASA_FIXES=OFF`. The van's travel from the end of the
cutscene's frozen step (35@ 4) to 15 s after the last crate:

| build | 25 fps | 30 fps | 60 fps | 144 fps |
| --- | --- | --- | --- | --- |
| before (clang 23 -O3, GTA_FIXES) | 0.00 m, upright | 10.50 m, on its roof (up.z -0.80), hp 1760 | 12.70 m, up.z -0.32, hp 1873 | 23.53 m |
| after (clang 23 -O3, GTA_FIXES) | 0.00 m, upright | 0.00 m, upright | 0.00 m, upright | 0.00 m, upright |
| after (clang 21, GTA_FIXES) | 0.00 m | 0.00 m | 0.00 m | 0.00 m |
| PC (clang 23, no GTA_FIXES) | 0.00 m | 0.00 m | 0.00 m | 0.00 m |

**Learned.** While the player sits in the forklift, the mission turns the van's collision off and freezes it, with an
object standing in for it (FAKE_MULE_COL, 3081). The last crate's cutscene unfreezes it (FREEZE_CAR_POSITION 95@ 0) with
the stand-in still there. The van has no driver and is still, so `CAutomobile::ProcessControl`'s still test keeps it
asleep (`bSkipPhysics`). #5203's fix of that test (#4956) counts `m_nNoOfStaticFrames` only on a frame that starts a new
40 ms of the game clock, but the sleep test is still `> PHYSICAL_MAX_STATIC_FRAMES` and a sleeping car's count is left
at the cap. So on every frame that doesn't count (one in six at 30 fps, most from 60 fps) the car was awake for that
frame. On such a frame 3 frames after the unfreeze, `ProcessControlCollisionCheck` ran the van's wheel lines inside the
stand-in: wheel 0's contact normal was the stand-in's wall (-0.07, -1, 0), and `ProcessSuspension`'s
`ApplySpringCollisionAlt` put 0.147 into the van's move speed (a hardware watchpoint on `m_vecMoveSpeed`). From there it
climbed onto the forklift and rolled. At 25 fps every frame counts, which is why the fix's own measurements didn't show
it. PC and Android count every frame. The mission script isn't at fault: on PC the van stays asleep through it.

**Decided.** Adjust #5203's fix, not the mission (#5055 is for data causes only): under `GTA_FIXES`, a car, bike or
derailed train put to sleep leaves its count at `STATIC_TEST_ASLEEP_FRAMES`, one over the cap, so it stays asleep
through the frames that don't count. The next counting frame takes it to 12 and back to 11. Anything that moves it still
resets the count to 0. At 25 fps it behaves as before. `CObject::ProcessControl` is untouched: an object goes static
(`SetIsStatic`), which lasts.

**Next.** `CCarCtrl`'s removal pass sets an interesting car's count to the cap (`PHYSICAL_MAX_STATIC_FRAMES`). Under the
fix, such a car is awake on the frames that don't count until its next counting frame. That is harmless, and it is left
as it is.
