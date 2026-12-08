# 2026-12-05: car body sway and kerb flips at high frame rates, measured (fps8, #4956, no fix)

Part of #4427 and #4956. The user's two reports (2026-12-05), playing at high frame rates: "the car sway when moving,
some cars have it and on high fps it looks ridiculous", and "a car is easy to flip on certain places just by touching
a sidewalk". The reference for these fixes is 25 fps.

**How it was measured.** The headless i386 Linux port (null renderer, `GTASA_FIXES` on, origin/main 337f590a3) with
`port/linux/tools/scene-hook.patch` and a scratch test block (not committed; fps7's harness with fps2's pad writer).
Every frame is exactly 1000/R ms of game time; "uncapped" is the port's own rate (about 2,000-4,000 fps). The car is
made with the vehicle cheat, CJ warped in as its driver (`STATUS_PLAYER`), and its roll (`asin(right.z)`), pitch, turn
speed in its own axes and wheel ratios logged every frame. A scratch build also summed, per frame, the body's
collision impulses against buildings (`ApplyCollisionAlt`), the friction applied after them, the wheel spheres' soft
collisions (`ApplySoftCollision`, spring and damping parts) and the suspension's spring and damper impulses, with a
run switch for trial changes. Cars: Infernus, Voodoo, Savanna, Blade, Admiral and (kerbs) Sabre.

## 1. Body sway: not frame-rate dependent

| test (degrees of roll unless said) | 25 fps | 60 | 120 | 300 | uncapped |
| --- | --- | --- | --- | --- | --- |
| roll kick 1.5 rad/s at 15 m/s, swing over 3 s: Infernus | -5.7..3.1 | -6.9..2.7 | -6.0..2.5 | -5.9..2.5 | -5.8..2.5 |
| Voodoo | -9.1..5.5 | -9.2..5.8 | -9.3..5.8 | -11.5..7.2 | -9.5..5.9 |
| Savanna | -5.6..2.7 | -6.0..3.2 | -6.1..3.2 | -6.2..3.3 | -6.2..3.4 |
| Blade | -6.9..3.8 | -9.4..5.3 | -7.1..4.1 | -7.2..4.2 | -7.3..4.2 |
| Admiral | -9.6..4.6 | -8.7..3.6 | -8.4..3.6 | -8.3..3.5 | -8.3..3.5 |
| slalom at 20 m/s (stick ±128, 2 s period): Infernus | ±1.3 | ±1.2 | ±1.1 | ±1.1 | ±1.1 |
| Savanna | -5.2..3.0 | ±2.4 | ±2.5 | ±2.3 | ±2.5 |
| Admiral | -5.4..4.8 | ±4.1 | -4.5..3.9 | ±3.8 | ±3.7 |
| straight on the LV Strip, throttle 160/255, roll range: every car | ±0.3 | ±0.3 | ±0.3 | ±0.3 | ±0.3 |

The roll after a kick dies away the same at every rate (the springs and dampers in `ApplySpringCollisionAlt` and
`ApplySpringDampening` are per time step; `DAMPING_LIMIT_IN_FRAME` only clamps 25 fps's frame, which makes 25 fps
the *less* damped one for stiffly damped cars), and the turn speed's damping is per time step since #4965. A few
slalom and lane-change runs at the airport went over at some rates; each of those hit a runway light (a health drop
and a heading jump at the same x), so they are left out. Driving feel on the Strip is the same: speed after 6 s
31.84 / 31.68 / 31.65 / 31.79 / 31.82 m/s (Infernus), 26.85 / 26.83 / 26.89 / 26.89 / 26.84 (Savanna).

## 2. Kerb strikes

**A low kerb (0.15 m, the LV Strip's east kerb, x 2077.5).** Coasting at 10/20/30 m/s at 15/30/60 degrees to it,
225 runs: the peak roll and pitch are the same at every rate (Infernus at 20 m/s and 15 degrees: 5.9 / 5.5 / 5.6 /
5.5 / 5.4 degrees), no car tipped, and only the suspension lines touched the kerb.

**A high kerb (0.36 m, Idlewood, x 2221.25, y -1830 to -1780).** 162 strikes a rate: six cars, 20/25/30 m/s,
20/30/40 degrees, three start points; peak roll until the car's centre is 4 m past the kerb, a tip being over 45:

| rate | mean peak roll | 90th percentile | tips (of 162) | body impulse a run |
| --- | --- | --- | --- | --- |
| 25 fps | 10.7 | 15.7 | 1 | 240 |
| 60 | 12.7 | 19.2 | 5 | 278 |
| 120 | 14.0 | 18.9 | 8 | 295 |
| 300 | 15.7 | 24.5 | 10 | 326 |
| uncapped | 17.7 | 34.0 | 14 | 334 |

Per car (mean peak roll / tips): Sabre 11.5/0, 22.9/4, 24.4/5, 26.5/6, 23.8/5; Savanna 13.6/0, 13.8/0, 16.5/0,
19.7/1, 24.4/4; Admiral 7.7/0, 8.3/0, 7.1/0, 13.5/2, 19.5/4; Infernus, Voodoo and Blade change little.

So the report is real for high kerbs and low cars. **What grows is the body's hard collision with the kerb**, not a
per-frame impulse:

- frame by frame (Sabre, 25 m/s, 40 degrees), at 25 fps the front's first touch is a body contact on the kerb's top
  edge (normal z 0.90) that pitches the car up, so the car is 0.3 m higher when its rear reaches the kerb and the rear
  hits it with a normal z of 0.51 (impulse 265); at 60 fps the front wheel's suspension line climbs the kerb first
  (no body contact), the car rises more slowly and the rear corner meets the kerb's *face* (normal z 0.04, impulse
  398), a sideways blow below the centre of mass that rolls it;
- over the Sabre and Savanna runs the body impulse is 11,300 at 25 fps and 16,600-18,400 from 60 fps on, its
  impulse-weighted normal z 0.36 at 25 fps against 0.48 above;
- each body contact is evaluated where the car would be after the frame's move (or a collision sub-step, 0.2 m for
  the player at 25 fps), and on a hit the car is put back where the frame began (`CPhysical::ProcessCollision`). The
  length of that move decides which part of the car meets which face of the kerb first.

Changes tried under the run switch, each across the high-kerb ensemble at 120 fps and uncapped (and 25/300 fps for
the last), none of which changed the outcome beyond the run-to-run spread (uncapped runs follow the real clock, so they differ from run to run):

| trial | 120 fps tips | uncapped tips |
| --- | --- | --- |
| PC's code (Sabre, Savanna, Admiral; 81 runs a rate) | 5 | 13 |
| wheel spheres' soft-collision damping (`SOFTCOL_CARLINE_SPEED_MULT`, 0.4 of the approach speed a frame) per time step, and the body's fixed friction limit (`GetAdhesiveLimit`, a frame's) times the time step / 2 | 5 | 9 |
| the wheel spheres' soft spring scaled by 2 / time step (its depth is one frame's travel); Sabre and Savanna, 54 runs a rate, PC 0 / 5 / 7 at 25 / 120 / 300 fps | 6 (300 fps: 7, 25 fps: 0) | - |

The soft-collision terms barely act at all from 60 fps on (the Savanna's runs have no wheel-sphere contact).

**No fix.** The difference comes from how far the car moves between two collision tests, not from a constant applied
once a frame, so there is no time-step scaling that gives 25 fps's kerbs at other rates. Getting 25 fps's behaviour
would mean testing collisions on 25 fps's steps (a fixed physics step), which changes far more than kerbs; left for
the maintainer to decide. Nothing here is main.scm's, so there's nothing for #5055.
