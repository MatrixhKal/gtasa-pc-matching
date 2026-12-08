# 2026-12-05: peds dodge an oncoming car and answer the horn as at 25 fps at every frame rate (GTA_FIXES, fpsR, #4956)

Part of #4427 and #4956, items O7 and O21 (its horn half) of fpsO's second static audit of src/Game (#5167's shape: a
random chance drawn every frame, here two AI decisions in the same response). The reference for these fixes is 25 fps.

**Measured.** Scratch test blocks on `scene-hook.patch` (not committed) in the headless i386 Linux port (null renderer,
game data from a retail install), at LS airport's south runway. Every frame is exactly 1000/R ms of game time (a scratch
line in `CTimer::Update`); uncapped is the port's own rate on the real clock. "PC" is main's code, which is PC's here.
Runs are seeded (the C library's random numbers), each seed another draw.

*An oncoming car (O7).* CJ drives a Landstalker east along the runway (the pad's throttle forced, the car held on its
line and at 80 km/h at most); 8 peds (male01, mission characters) stand on its line 60 m apart, their backs to it. For
each ped: whether it reacted (an evasive step or dive) before the car reached it, how long before, and whether it was
hit. 8 seeds, 64 peds at each rate:

| rate | PC: hit | PC: never reacted | PC: mean reaction before the car | fix: hit | fix: never reacted | fix: mean reaction |
| --- | --- | --- | --- | --- | --- | --- |
| 25 fps | 84% | 9% | 0.93 s | 78% | 14% | 0.88 s |
| 30 fps | 75% | 9% | 0.94 s | 72% | 5% | 0.89 s |
| 60 fps | 69% | 0% | 1.04 s | 84% | 6% | 0.83 s |
| 140 fps | 55% | 0% | 1.05 s | 67% | 11% | 0.86 s |
| 300 fps | 62% | 0% | 1.10 s | 70% | 8% | 0.85 s |
| uncapped | 47% | 0% | 1.14 s | 73% | 8% | 0.86 s |

(The 25 fps columns differ only by the draw: the runs aren't bit-for-bit repeatable.)

*The horn (O21).* CJ sits in the standing Landstalker; 8 random peds (male01) stand in a ring 4 m round it, facing it.
From 1 s the horn is held for 0.1 s or 0.4 s (the pad's horn forced). A ped reacted if within 3 s it turned to shake its
fist or fled (none did without the horn). 6 seeds (48 peds) for 0.1 s, 4 seeds (32) for 0.4 s:

| rate | PC: 0.1 s tap | PC: 0.4 s | fix: 0.1 s tap | fix: 0.4 s |
| --- | --- | --- | --- | --- |
| 25 fps | 21% | 59% | 29% | 69% |
| 30 fps | 25% | 69% | 15% | 59% |
| 60 fps | 35% | 84% | 35% | 75% |
| 140 fps | 75% | 100% | 38% | 59% |
| 300 fps | 94% | 100% | 27% | 72% |
| uncapped | 100% | 100% | 25% | 54% |

**Cause.** `CCarCtrl::ScanForPedDanger` runs once a frame for the player's car (and trains, aircraft, physics cars and
cars that don't stop for peds) and adds a potential-get-run-over event to every ped on its line within a second of it,
and to every ped within 7 m while the player sounds the horn. `CEventHandler::ComputeVehiclePotentialCollisionResponse`
answers it every frame:
- a ped that can't see the car (its back to it) gets out of the way only with a 1 in 10 chance (1 in 20 for a car under
  54 km/h), and with no response the event is forgotten, so the chance is drawn again next frame: 25 draws in the
  last second at 25 fps, 140 at 140 fps;
- for a standing player's car with the horn on, a random ped turns to shake its fist (or flees, 1 in 40) with a 1 in 10
  chance a frame.

**The change.** `VEHICLE_COLLISION_RESPONSE_ROLL_MS` (40, PC's frame at its 25 fps): both chances are taken only on a
frame where the game clock crosses a 40 ms boundary (#5151's and #5167's form); on the other frames a ped that can't see
the car doesn't react to it, and the horn draws nothing. At 25 fps every frame crosses one, so nothing changes. The
other half of O21 (the decision makers re-rolling repeated events) wasn't measured and is left as found.

cl 13 compiles it (`build.py --nonmatching --fixes`). The matching builds don't define `GTA_FIXES`.
