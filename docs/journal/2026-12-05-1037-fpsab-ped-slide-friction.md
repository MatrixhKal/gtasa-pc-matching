# 2026-12-05: a ped slides down ground too steep to stand on as fast at every frame rate (GTA_FIXES, fpsAB, #4956)

Part of #4956: the general case behind #5240. fpsAA found that when a falling ped's body rests on steep ground, the
collision takes a share of his speed every frame, not every time step. #5240 fixed only the landing check that this
upset. This entry is about the slide itself. The reference for these fixes is 25 fps.

**How it was measured.** A measuring tree of main with the scene hook (scratch, not committed): headless i386 with the
null renderer and null audio, address randomisation off, every frame exactly 1000/R ms of game time ("uncapped" is the
real clock, about 2,000-5,000 fps here). A runtime switch put the fix on and off in one binary. CJ was let go 1.5 m above
6 points 1.5 m apart on faces of Mount Chiliad, then left for 6 s. The speed is his mean speed from 2 to 5 s, the
distance his path in the 6 s.

| face | rate | PC speed | PC path | fix speed | fix path |
| --- | --- | --- | --- | --- | --- |
| gradient 3.0 (72 degrees) | 25 fps | 7.29 m/s | 43.6 m | 7.29 m/s | 43.6 m |
| | 30 fps | 6.12 | 37.7 | 7.27 | 43.6 |
| | 60 fps | 3.41 | 21.7 | 7.29 | 43.6 |
| | 140 fps | 1.92 | 11.9 | 7.33 | 44.2 |
| | 300 fps | 1.01 | 6.6 | 7.59 | 45.5 |
| | uncapped | 0.16 | 1.9 | 6.33 | 37.2 |
| gradient 2.5 (68 degrees) | 25 fps | 5.25 | 27.0 | 5.25 | 27.0 |
| | 30 fps | 4.33 | 25.5 | 5.25 | 27.0 |
| | 60 fps | 2.18 | 13.6 | 5.25 | 27.3 |
| | 140 fps | 0.00 (stands) | 3.2 | 5.31 | 27.3 |
| | 300 fps | 0.13 | 2.7 | 5.48 | 27.3 |
| | uncapped | 0.26 | 2.9 | 4.23 | 26.4 |

On the gradient 2.0 face (63 degrees) CJ stands at every rate, with or without the change. A ped who dies on the
72 degree face (TASK_DIE, 6 points, 8 s) slides while the death anim plays at a median 7.6 / 6.2 / 3.0 / 1.3 / 0.6 m/s
at 25 / 30 / 60 / 140 / 300 fps on PC, and at 7.6 / 7.1 / 7.1 / 7.1 / 7.3 m/s with the fix.

**Cause.** A ped whose leg line doesn't reach the ground isn't standing, and only his body's collision spheres touch it.
For a ped against a building or anything of infinite mass, `CPhysical::ApplyCollisionAlt` takes away his speed into the
surface, and the ped's branch of `CPhysical::ApplyFriction` then takes away his speed along it, but only across the
ground: the force's z is zeroed. Its cap (the surface's adhesion times 150 times the normal impulse) is far above that
speed, so all of it goes, once a frame. Each frame he starts again from the vertical speed that's left, plus that frame's
gravity, so he slides at a speed set by how much he falls in one frame: on a face of slope angle a it settles at
`gravity x time step x tan(a)^2`. At 25 fps that's 7.2 m/s on the 72 degree face. At 300 fps it's a twelfth of it, and on
the 68 degree face CJ's leg line catches the ground again before he gets going, so he stands where 25 fps lets him slide.

**The change.** Under `#if defined(GTA_FIXES)`, in that ped branch, the share of the speed taken is
`PED_FRICTION_SHARE_PER_TIME_STEP` (0.5) times the frame's time step, at most all of it. A 25 fps frame, 2.0 of time step,
takes all of it, as PC does. The steady slide is then `2 x gravity x sin(a) / cos(a)^2` at every rate, PC's 25 fps
value. The time step is `GetTimeStepNonClipped()`, as in #5240: `CPhysical::ProcessCollision` tests a fast ped in steps
and sets `GetTimeStep()` to each step's part of the frame, and the friction is taken once a frame (the first contact sets
`SetHasContacted`). The cap is left as PC's: making it per time step too changed nothing at 25 to 300 fps.

At 25 fps nothing changes: 11 runs of fpsAA's slope falls (110 drops), 3 Chiliad runs, 4 dead and knocked-down ped
runs and 2 wall runs gave identical test logs (positions every 0.1 s) with and without the change.

**Where else it shows, and where it doesn't.**
- Standing and walking peds don't show it: their leg line holds them, and `CPed::UpdatePosition` sets a walking ped's
  speed every frame. On PC's code CJ stands still on a 50 degree slope at 25 and 300 fps, and walks down, across and up
  it as far at both. Walking into a wall at 20 and 45 degrees, he goes as far along it at 25, 60, 140 and 300 fps (within
  2%), with or without the change.
- Put down 0.02 m above a 50 degree slope while not standing (the test's first placement), CJ is held on his spheres
  until his leg line finds the ground: 0.16 / 0.62 / 1.11 / 2.20 s at 25 / 60 / 140 / 300 fps on PC, unable to walk
  meanwhile, and 0.16 / 0.52 / 0.71 / 0.90 s with the change. At 25 fps the first frame's step takes the leg line to
  the ground, which no slide speed gives at 300 fps.
- A ped knocked down (TASK_FALL_AND_GET_UP) on a 63 degree face stays where he falls at every rate: a fallen ped stands
  on his leg line too.
- Falls onto steep ground (#5240's measurement, drops that cost 5 out of 30 at gradients 0.8 / 1.2 / 1.5): main
  30/27/30 at 60 fps and 30/26/30 at 300; with the change 30/30/30 at both. 25 fps is identical. Two exceptions: at
  30 fps two drops on the 1.2 gradient slid a frame longer on the spheres and touched down with the fall anim gone
  (28/30), and at 140 fps one point on the 1.5 gradient slid off a ledge after landing and fell again (5 more health, at
  each of the 3 heights). #5240 is still
  needed: with this change and #5240 off, the 1.2 gradient gives 12/30 from 60 fps.

**Left as it was.**
- From 12 m on the 1.2 gradient, three points hurt by their speed at 25 fps (23.3) and cost 5 from 30 fps, with or
  without the change. At 25 fps the frame's 0.7 m of fall takes CJ from above the slope to his leg line on the ground in
  one step. From 30 fps a frame first stops with his spheres on the slope, and `ApplyCollisionAlt` takes his speed into it
  before the leg line reaches the ground. At 25 fps three other points of the same drop do the same thing and cost 5.
- Cars: a car scraping along a wall loses speed faster at high rates (coasting from 15 m/s, 7.8 m/s after 2 s at 25 fps,
  5.8 at 300). That's the vehicle branch of the same functions, not changed here.

Gates: build.py `matches`; try-func --all 0 failed; `--nonmatching --fixes` and `--nonmatching --link-only` link;
check-relocation; count-windows --check; securom --check-tool.
