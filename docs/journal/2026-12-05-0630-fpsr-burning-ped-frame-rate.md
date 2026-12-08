# 2026-12-05: a knocked-down burning ped burns as fast at every frame rate (GTA_FIXES, fpsR, #4956)

Part of #4427 and #4956, item O11 of fpsO's second static audit of src/Game (#5168's shape: damage dealt every frame
while a condition holds). The reference for these fixes is 25 fps.

**Measured.** A scratch test block on `scene-hook.patch` (not committed) in the headless i386 Linux port (null renderer,
game data from a retail install). At LS airport's south runway a ped (male01, a mission character so the population
doesn't take him) is given 1000 health, knocked down (`CTaskComplexFallAndGetUp`, `ANIM_STD_KO_FRONT`, 2 s down, through
a script-command event) and a frame later set alight (`CFireManager::StartFire` on him). Logged: his health when the fall
and the get-up are over (from then on `CTaskComplexOnFire` burns him by the time step), and when he died if he did. Two
runs at each rate, with the C library's random numbers seeded 1 and 2 (the first damage comes about 0.5 s in with seed 1
and 2 s in with seed 2). Every frame is exactly 1000/R ms of game time (a scratch line in `CTimer::Update`); uncapped is
the port's own rate on the real clock (about 3,400 fps). "PC" is main's code, which is PC's here.

| rate | PC: lost while down, seed 1 | seed 2 | fix: lost while down, seed 1 | seed 2 |
| --- | --- | --- | --- | --- |
| 25 fps | 282 | 56 | 282 | 56 |
| 30 fps | 331 | 61 | 276 | 50 |
| 60 fps | 661 | 122 | 276 | 50 |
| 140 fps | dead at 1.9 s | 275 | 275 | 50 |
| 300 fps | dead at 1.2 s | 589 | 275 | 50 |
| uncapped | dead at 0.6 s | dead at 2.3 s | 275 | 50 |

A ped with ordinary health (100) dies while down at any rate. The difference is for the peds the scripts give more health
(bosses, bodyguards, mission targets) knocked down while burning (a Molotov, the flamethrower's fire, an exploding car):
from 140 fps they burn to death on the ground.

**Cause.** `CEventScanner::ScanForEvents` runs once a frame for each ped. A burning ped normally gets an on-fire event, and
`CTaskComplexOnFire` takes its health by the time step. But if the ped's simplest task won't abort (a fall, a get-up), the
event isn't added and `GenerateDamageEvent` deals 5 instead, every frame: 125 a second at 25 fps, 700 at 140,
1,500 at 300.

**The change.** `ON_FIRE_DAMAGE_FRAME_MS` (40, PC's frame at its 25 fps): the 5 is dealt once for every 40 ms boundary the
game clock crossed this frame (fpsO's drowning fix's form, #5202), and nothing on a frame that crossed none. At 25 fps
that's 5 a frame, as PC's.

cl 13 compiles it (`build.py --nonmatching --fixes`). The matching builds don't define `GTA_FIXES`.
