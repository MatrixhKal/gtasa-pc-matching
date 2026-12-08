# 2026-12-06: CJ vaults low fences at an angle (GTA_FIXES, fps11, #4956)

Part of #4427 and #4956 (row 47). The user's report (2026-12-05, high frame rates): "if I hit a fence on an angle CJ
doesn't vault but just gets on top". **This change is a deliberate change to PC's behaviour, made at the user's request
(ruling of 2026-12-07): it also changes 25 fps where PC itself stands on top.** It isn't a "same as 25 fps" fix.

**Measured.** A measuring tree of main with the scene hook and a scratch test block (not committed), on the headless
i386 null-renderer port with `GTASA_FIXES` on, from a copy of the user's save moved to the main map. Every frame was
exactly 1000/R ms of game time; "uncapped" ran on the real clock (about 2,000-4,000 fps). The pad was injected each
frame: the stick held so `CTaskSimplePlayerOnFoot::PlayerControlZelda` gives the approach angle, then jump tapped
(120 ms) at 0.4-1.8 m from the fence's line. Each run made 12 tries (4 jump distances at 3 points along the fence). The
block logged `CTaskSimpleJump`'s press, start, launch callback and edge probe, every `CTaskSimpleClimb` frame, and every
`TestForVault` call (result, the ped's matrix heading, the hold heading, and what the vault spheres hit). The "fix"
column was taken with a runtime switch in the measuring tree that does what this change does.

Climbs only ("none", where CJ jumped short or over, left out; "abort", a far edge given up, is the same before and
after):

| fence | angle | | 25 fps | 60 | 140 | 300 | uncapped |
| --- | --- | --- | --- | --- | --- | --- | --- |
| Grove's 1.55 m fences (wooden 1410 at 2491.9, -1688.1; chain-link 1418 at 2515.1, -1683.1; mesh 1468 at 2474.3, -1648.8) | 0/30/45/60 | PC | all vault | all vault | all vault | all vault | all vault |
| 1468 mesh fence, 1.05 m high (2520.6, -1652.6), from the NW | 45 | PC | 4 stand | 4 stand | 4 stand | 4 stand, 1 vault | 4 stand, 1 vault |
| | | fix | 4 vault | 4 vault | 4 vault | 5 vault | 5 vault |
| | 60 | PC | 5 vault | 4 stand, 1 vault | 4 stand | 4 stand | 4 stand |
| | | fix | 5 vault | 5 vault | 4 vault | 4 vault | 4 vault |
| same fence, from the SE | 45 | PC | 2 stand | 2 stand | 2 stand | - | - |
| | | fix | 2 vault | 2 vault | 2 vault | - | - |
| | 60 | PC | 4 vault | 2 vault | 2 stand | 2 stand | 2 stand |
| | | fix | 4 vault | 2 vault | 2 vault | 2 vault | 2 vault |
| 1410 wooden fence placed 1.1 m high on Grove's road (2490, -1662) | 0/30 | PC and fix | 9 vault | 9 vault | 9 vault | 9 vault | 9 vault |
| | 45 | PC | 9 stand | 9 stand | 9 stand | 9 stand | 9 stand |
| | | fix | 9 vault | 9 vault | 9 vault | 9 vault | 9 vault |
| | 60 | PC | 9 stand | 6 stand, 3 vault | 6 stand, 3 vault | 6 stand, 3 vault | 6 stand, 3 vault |
| | | fix | 9 vault | 9 vault | 9 vault | 9 vault | 9 vault |
| same, 1.3 m high | 0/30/45 | PC and fix | 9 vault | 9 vault | 9 vault | 9 vault | 9 vault |
| | 60 | PC | 9 stand | 6 stand, 3 vault | 6 stand, 3 vault | 6 stand, 3 vault | 6 stand, 3 vault |
| | | fix | 9 vault | 9 vault | 9 vault | 9 vault | 9 vault |

The mesh fence at 0 and 30 degrees gives the same climbs before and after. The 1.55 m fences never test on a climb's
first frame, so the change can't reach them.

**Cause.** Every one of PC's 171 stand-on-tops came from `TestForVault` on the climb's first frame.
`CTaskSimpleClimb::ProcessPed` runs the test the first time CJ is within 0.32 m (`CLIMB_TARGET_NEAR_DIST_SQR`) of the
at-edge position. `TestForVault` places him there along the hold heading, but `ScanToGrab` turns the vault col model by
his matrix, and `ProcessPed` turns the matrix to the hold heading only at its end. So when he is already that near on the
first frame, the test looks along his run heading. At 45-60 degrees the col model's low front sphere (1.1 m ahead, 0.2 m
below the edge) lands in the fence itself (piece 0 hit the fence's model). The test then finds no room, so CJ stands on
top. Every later-frame test (756) used the hold heading and passed.

Whether the first frame is near depends on the frame rate, in both directions. The jump's launch takes the 200 ms
launch anim plus three frames: **320 ms at 25 fps, 250 at 60, 221 at 140, 210 at 300 and 202 uncapped**. One of those
frames is the pad read, one is the jump task's first `ProcessPed`, and one is the frame before the anim's end is seen. So
at 25 fps CJ runs about 0.1 s (up to ~0.4 m) further before `TestForClimb` finds the edge. That shifts the edge along
the fence and with it the first frame's distance. On the real mesh fence at 60 degrees, 25 fps vaults and 60 fps and up
stand on top (the user's report). On the placed fence it's the other way round, and at 45 degrees every rate, 25 fps
included, stands on top. Making every rate decide as 25 fps does would mean holding every jump's launch to 25 fps's
timing.

**The change.** Under `#if defined(GTA_FIXES)` in `CTaskSimpleClimb::TestForVault`, the ped is turned to the hold
heading for the vault scan and his matrix is put back after it, so the test always checks the far side along the
edge's normal, as its `fHoldHeading` parameter says. PC's code is in `#else`. CJ now vaults at every angle and rate
where there is room. That includes the 45-60 degree approaches where PC stood on top at 25 fps (by request). The
head-on and 30 degree results are unchanged.

cl 13 compiles it (`build.py --nonmatching --fixes`). The matching builds don't define `GTA_FIXES`.
