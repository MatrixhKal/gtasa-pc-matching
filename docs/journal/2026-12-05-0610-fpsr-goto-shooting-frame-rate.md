# 2026-12-05: peds running while shooting fire as often at every frame rate (GTA_FIXES, fpsR, #4956)

Part of #4427 and #4956, item O10 of fpsO's second static audit of src/Game (#5167's shape: a random chance drawn every
frame). The reference for these fixes is 25 fps.

**Measured.** A scratch test block on `scene-hook.patch` (not committed) in the headless i386 Linux port (null renderer,
game data from a retail install). At LS airport's south runway a ped (male01, a mission character so the population
doesn't take him) with a pistol is told to run 300 m east while shooting at CJ (`CTaskComplexGoToPointShooting`, as
`TASK_GO_TO_COORD_WHILE_SHOOTING` makes it, through a script-command event); CJ is kept 10 m ahead of him and 4 m to the
side, his health kept up. Counted over 8 s from 1 s in: the fire commands the task gives and the rounds fired
(`CTaskSimpleUseGun::FireGun`, a scratch counter), six runs at each rate with the C library's random numbers seeded 1-6.
Every frame is exactly 1000/R ms of game time (a scratch line in `CTimer::Update`); uncapped is the port's own rate on the
real clock (about 3,400 fps). "PC" is main's code, which is PC's here.

| rate | PC: fire commands a second | PC: rounds a second | fix: fire commands a second | fix: rounds a second |
| --- | --- | --- | --- | --- |
| 25 fps | 0.46 | 0.35 | 0.40 | 0.33 |
| 30 fps | 0.50 | 0.48 | 0.52 | 0.50 |
| 60 fps | 0.79 | 0.69 | 0.31 | 0.29 |
| 140 fps | 2.10 | 1.29 | 0.31 | 0.29 |
| 300 fps | 4.73 | 1.71 | 0.29 | 0.27 |
| uncapped | 53.8 | 1.75 | 0.33 | 0.29 |

(The rounds stop short of the commands from 140 fps: a command that comes while the pistol's fire anim is still running
is taken as one with it. The ped doesn't reload under this task, so a 17-round clip lasts about 13 s at 140 fps and the
whole of a 40 s run at 25.)

**Cause.** `CTaskComplexGoToPointAiming::ControlSubTask` runs once a frame. For a gun aimed with the arm (weapon.dat's
`AIMWITHARM`, the pistol among them), the go-to-while-shooting form gives its gun task a fire command when
`(GetRandomNumber() & 63) == 0`, an aim command otherwise: a one in 64 chance every frame. The scripts' running shooters
(`TASK_GO_TO_COORD_WHILE_SHOOTING`) and armed fleeing peds running shooting to a car they'll
steal (`CTaskComplexFleeAnyMeans`) use it.

**The change.** `GOTO_SHOOTING_FIRE_CHANCE_STEP_MS` (40, PC's frame at its 25 fps): the chance is drawn only on a frame
where the game clock crosses a 40 ms boundary (#5151's and #5167's form), once every 40 ms at any rate. At 25 fps every
frame crosses one, so nothing changes (the same numbers are drawn in the same order).

cl 13 compiles it (`build.py --nonmatching --fixes`). The matching builds don't define `GTA_FIXES`.
