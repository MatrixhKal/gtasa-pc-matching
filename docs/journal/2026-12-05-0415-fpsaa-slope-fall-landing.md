# 2026-12-05: a fall onto steep ground costs the same at every frame rate (GTA_FIXES, fpsAA, #4956)

Part of #4956: a leftover of fpsAud2's second audit. From 60 fps, half the 4 to 8 m drops onto a 50 degree slope cost
CJ nothing, where 25 fps costs 5 health. This was in PC's code and stayed after #5189 and #5229. The reference for these
fixes is 25 fps.

**How it was measured.** A measuring tree of main with the scene hook (scratch, not committed): headless i386 with the
null renderer and null audio, address randomisation off, every frame exactly 1000/R ms of game time. Two runs of one
build give identical logs. A runtime switch puts PC's code back for #5189 and #5229, so "PC" and "main" come from one
binary. CJ is let go 4, 6 and 8 m above the slopes near the Vinewood sign, then left for 4 s. That's 10 points 1 m
apart along the contour of ground with gradients 0.8, 1.2 and 1.5 (39, 50 and 56 degrees). A test block logs every
health drop, and every leg-line touchdown in `CPed::ProcessEntityCollision` with the fall and collapse anims' state.
Each table cell counts drops that cost 5 health, out of 30 (10 points from each of the three heights):

| rate | PC 0.8 | PC 1.2 | PC 1.5 | main 0.8 | main 1.2 | main 1.5 | fix 0.8 | fix 1.2 | fix 1.5 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 25 fps | 30 | 30 | 29 | 30 | 30 | 29 | 30 | 30 | 29 |
| 30 fps | 30 | 22 | 26 | 30 | 24 | 26 | 30 | 30 | 30 |
| 60 fps | 30 | 12 | 20 | 30 | 12 | 21 | 30 | 27 | 30 |
| 140 fps | 10 | 4 | 7 | 30 | 12 | 19 | 30 | 30 | 30 |
| 300 fps | 0 | 0 | 0 | 30 | 12 | 18 | 30 | 26 | 30 |

None of these drops cost 10, in any build.

**Cause.** A ped who touches down with the fall anim on takes 15 (5 health for CJ). That's the second landing check in
`CPed::ProcessEntityCollision`, with the collapse anim's first 35 ms counting too since #5189 and #5229. The check runs
when the ped's leg line, from his middle to 1 m below it, meets the ground. On steep ground his body's collision spheres
can meet the slope first, so he's held on it, his feet 0.1 to 0.3 m above the ground.

While he's held there, the collision takes part of his speed every frame. `ApplyCollisionAlt` removes his speed into
the slope, and the ped's `ApplyFriction` then removes his speed along it, but only across the ground, not down (its
force's z is zeroed). Measured, he loses 10 to 12% of his speed a frame at 25 and 60 fps, and 13 to 50% at 140 and
300. That's a share a frame, not a time step, so the higher the frame rate, the slower he slides down. Held on a 1.5
gradient, he ends up sinking at 0.29 m/s at 300 fps and 0.94 m/s at 140.

At 25 fps a frame's fall, about 0.6 m, takes the leg line to the ground in the frame his in-air task ends, with the fall
anim still on. From 60 fps the in-air task ends 0.3 m above the ground, while he's held, and the fall anim is gone a
frame later. His first touchdown then comes 0.08 s to over a second later, slowly. Sometimes it never comes:
`CPedStuckChecker::TestPedStuck` puts him down instead, without a landing check.

**The change.** Under `#if defined(GTA_FIXES)`, in `ProcessEntityCollision`, a ped who isn't standing, falls with the
fall anim on and is still slower than a landing that hurts by its speed gets a longer leg line. It reaches as far below
as a frame of 2.0 (`FALL_LEG_LINE_TIME_STEP`, PC's 25 fps frame) would carry him. He then touches down where a 25 fps
frame would put his feet, before the spheres can hold him.

The frame's own time step is `GetTimeStepNonClipped()`. `CPhysical::ProcessCollision` tests a fast ped in steps, and
sets `GetTimeStep()` to each step's part of the frame, so that value is below 2.0 at 25 fps too. A first try that used
it changed 25 fps.

At 25 fps nothing changes: the 25 fps runs (11 on the slopes, 6 on flat ground, 134 drops) gave identical logs line for
line with and without the change.

**Flat ground and higher falls.** On LS airport's flat runway, from 3.5, 4, 6, 8, 10 and 12 m: 3.5 m costs nothing and
4 to 8 m cost 5 at every rate, as on main. 10 and 12 m cost 17.8 and 23.3 at 25 fps, and 17.8-18.6 and 22.4-23.2 from
30 to 300 fps, the same as main: those landings hurt by their speed, and the longer line isn't used for them.

On the 1.2 gradient from 10 m, at the six points where 25 fps hurts only for the fall anim (5, 5, 5, 0, 5 and 5), main
gave 0 from 60 fps and the fix gives 5 at all six.

**Left as it was.**
- From 12 m on the same slope, three points hurt by their speed at 25 fps (23.3), and only 5 with the fix. Main gave 0
  there.
- In one drop of 40 from 12 m at 60 fps, CJ took 5 twice. He touched down again 0.3 s after the first landing, while the
  fall anim of the high-impact fall was still blending out. PC counts that as well whenever it happens.
- The slide itself, a share of the speed lost a frame, is in `CPhysical`'s collision response for every ped against
  anything, so it isn't changed here.

Gates: build.py `matches`; try-func --all 0 failed; `--nonmatching --fixes` and `--nonmatching --link-only` link;
check-relocation; count-windows --check; securom --check-tool.
