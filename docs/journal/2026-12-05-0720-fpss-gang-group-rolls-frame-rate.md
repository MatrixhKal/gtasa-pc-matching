# 2026-12-05: street gangs keep their members as long at every frame rate (GTA_FIXES, fpsS, #4956)

Part of #4427 and #4956, item O14 of fpsO's second static audit of src/Game (#5167's shape: a random chance drawn every
frame, here an AI decision). The reference for these fixes is 25 fps.

**Measured.** A scratch test block on `scene-hook.patch` (not committed) in the headless i386 Linux port (null
renderer, game data from a retail install). On Grove Street, Grove Street Families groups of 7 are placed 25-55 m from
CJ as the population places a street gang (`CPopulation::PlaceGangMembers`, a random group): 26 members in 4 groups.
For 60 s: the followers' decisions to leave their group (`CTaskComplexGangFollower`'s `m_leaveGroup` set; a scratch
counter), against the follower-seconds spent in a group of more than three, where the chance applies; and the members
the groups have at the end. Every frame is exactly 1000/R ms of game time (a scratch line in `CTimer::Update`);
uncapped is the port's own rate on the real clock (about 1,650 fps). "PC" is main's code, which is PC's here.

| rate | PC: leave decisions | PC: a follower leaves after | PC: members at 60 s | fix: leave decisions | fix: a follower leaves after | fix: members at 60 s |
| --- | --- | --- | --- | --- | --- | --- |
| 25 fps | 12 | 106 s | 24 | 14 | 90 s | 25 |
| 30 fps | 19 | 64 s | 25 | 21 | 57 s | 24 |
| 60 fps | 34 | 36 s | 25 | 15 | 82 s | 25 |
| 140 fps | 72 | 16 s | 25 | 15 | 80 s | 25 |
| 300 fps | 106 | 10 s | 14 | 11 | 111 s | 25 |
| uncapped | 301 | 3.5 s | 20 | 13 | 94 s | 23 |

The expected time at 25 fps is 2000 frames, 80 s. At high frame rates the groups churn: a member leaves every few
seconds, wanders off, and is mostly taken back in by a leader's recruiting scan (with a greeting), and at 300 fps and
uncapped the groups ended the minute 6-12 members short.

**Cause.** `CTaskComplexGangFollower::ControlSubTask` runs once a frame, and a follower of a random gang group of more
than three draws `GetRandomNumberInRange(0, 2000) == 500` each time to leave the group. The leader's
`CTaskComplexGangLeader::ScanForStuff` is the same shape: once its scan timer has run out it rolls 0-99 every frame,
under 5 to look for a car to lean on and 20 to look for a gang ped to recruit, until a scan finds something and sets the
timer again (60 s or 10 s), so the higher the frame rate the sooner a gang leans on a car or takes a member in.

**The change.** `GANG_ROLL_FRAME_MS` (40, PC's frame at its 25 fps): the follower's leave chance and the leader's scan
roll are drawn only on a frame where the game clock crosses a 40 ms boundary (#5151's and #5167's form), once every
40 ms at any rate. At 25 fps every frame crosses one, so nothing changes (the same numbers are drawn in the same order).

cl 13 compiles it (`build.py --nonmatching --fixes`). The matching builds don't define `GTA_FIXES`.
