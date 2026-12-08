# 2026-12-05: peds walking into a wall give up as late at every frame rate (GTA_FIXES, fpsR, #4956)

Part of #4427 and #4956, item O6 of fpsO's second static audit of src/Game (a frame counter used as a timer, the shape
of #5168 and #5169). It's the ped's own static counter, not fpsP's sleep counter (`m_nNoOfStaticFrames`, #5203). The
reference for these fixes is 25 fps.

**Measured.** A scratch test block on `scene-hook.patch` (not committed) in the headless i386 Linux port (null renderer,
game data from a retail install). Near CJ the nearest tall building wall is found (lines of sight 0.5 m and 3 m up in 36
directions), and a ped (male01, a mission character so the population doesn't take him) is made 3 m in front of it and
told to walk to the point 3 m behind it (`CTaskComplexGoToPointAndStandStill`, through a script-command event). He walks
into the wall, tries to walk round it (`CTaskComplexWalkRoundBuildingAttempt`) and, once his static counter passes
`ms_iStaticCounterStuckCount` (30), gives up and plays the hit-wall anim. Logged over 20 s: his first contact, the first
time the counter passed 30, and how many times it did. Every frame is exactly 1000/R ms of game time (a scratch line in
`CTimer::Update`); uncapped is the port's own rate on the real clock (about 1,200-2,200 fps). "PC" is main's code, which
is PC's here. At Ganton's gym (the wall 7 m from (2229, -1730)):

| rate | PC: contact to stuck | PC: times stuck in 20 s | fix: contact to stuck | fix: times stuck in 20 s |
| --- | --- | --- | --- | --- |
| 25 fps | 2.28 s | 2 | 2.28 s | 2 |
| 30 fps | 2.03 s | 2 | 2.23 s | 2 |
| 60 fps | 1.32 s | 2 | 2.00 s | 2 |
| 140 fps | 0.24 s | 3 | 2.00 s | 2 |
| 300 fps | 0.11 s | 16 | 3.17 s | 2 |
| uncapped | 0.03 s | 21 | 2.02 s | 2 |

At Grove Street (a house's wall south of (2495, -1680)) the ped's path round the wall varies from run to run, but the same
way: stuck 3.2 s after the contact at 25 fps, 1.2 s at 60 and 0.2 s at 300 (9 times in 20 s); fixed, 2.6 s at 140 and
300.

**Cause.** `CPedIntelligence::ProcessStaticCounter` runs once a frame. While a ped walks, runs or sprints on a go-to task
and keeps colliding within 0.25 m of where it first did, it adds 1 to `m_iStaticCounter`; a contact holds for
`ms_iNumCollisionFramesTolerance` (4) frames without another (`m_iNumFramesWithoutCollision`). Everything that reads the
counter takes it as a time: the routes (`CTaskComplexFollowPointRoute`), walking round a building or an object, avoiding
a ped or an entity, the wander (scratch head), following footsteps (hit head) and the gang followers (8) give up past it.
30 frames are 1.2 s at 25 fps and 0.1 s at 300, so a ped brushing a wall or a car at a high frame rate drops its route
almost at once, over and over.

**The change.** `STATIC_COUNTER_FRAME_MS` (40, PC's frame at its 25 fps): both counters go up by the number of 40 ms
boundaries the game clock crossed this frame, so the static counter counts 40 ms steps and a contact holds for 160 ms at
every rate. At 25 fps that's 1 a frame, as PC's. The counter's readers keep PC's thresholds.

cl 13 compiles it (`build.py --nonmatching --fixes`). The matching builds don't define `GTA_FIXES`.
