# 2026-12-05: partner tasks' peds meet up at every frame rate (GTA_FIXES, fpsR, #4956)

Part of #4427 and #4956, item O5 of fpsO's second static audit of src/Game (a small frame counter used as a timer, the
shape of #5168 and #5169). The reference for these fixes is 25 fps.

**Measured.** A scratch test block on `scene-hook.patch` (not committed) in the headless i386 Linux port (null renderer,
game data from a retail install). At LS airport's south runway two peds (male01, mission characters so the population
doesn't take them) are made D m apart, 10 m from CJ, and given the pair of `CTaskComplexPartnerGreet` tasks that
`TASK_GREET_PARTNER` gives (meet 0.5, subtype 0), through script-command events. Logged: the partner state of each, and
when one reaches the greet itself (`PS_DOING_PARTNER_SEQ`). Every frame is exactly 1000/R ms of game time (a scratch line
in `CTimer::Update`); uncapped is the port's own rate on the real clock (about 3,500 fps). "PC" is main's code, which is
PC's here. Seconds from the tasks' start to the greet, or "gives up" (the go-to was dropped and the task ended):

| rate | PC: 3 m | 5 m | 8 m | 12 m | 16 m | fix: 3 m | 5 m | 8 m | 12 m | 16 m |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 25 fps | 1.92 | 2.48 | 3.48 | 4.80 | 6.12 | 1.92 | 2.48 | 3.48 | 4.80 | 6.12 |
| 30 fps | 1.87 | 2.43 | 3.40 | 4.73 | gives up | 1.87 | 2.43 | 3.40 | 4.73 | 6.03 |
| 60 fps | 1.80 | 2.37 | gives up | gives up | gives up | 1.80 | 2.37 | 3.35 | 4.67 | 5.97 |
| 140 fps | 3.22 | gives up | gives up | gives up | gives up | 3.22 | 2.36 | 3.34 | 4.66 | 5.98 |
| 300 fps | gives up | gives up | gives up | gives up | gives up | 3.26 | 3.83 | 4.81 | 6.11 | 7.41 |
| uncapped | gives up | gives up | gives up | gives up | gives up | 3.26 | 3.84 | 4.89 | 6.22 | 7.42 |

At 300 fps and uncapped the fixed greets come about 1.4 s later than at 25 fps: the peds stop about 1.8 m apart there, not
1.0, and the fine tuning closes the gap 0.02 m at a time. That's a different and smaller difference (where a walk to a
point stops), left as found here.

**Cause.** `CTaskComplexPartner::ControlSubTask` runs once a frame. While the ped walks to the meeting point
(`CTaskComplexGoToPointAndStandStill`) it adds 1 to `m_timeout`, and past `PARTNER_GOTO_TIMEOUT` (150) it aborts the walk
and the partner task ends. 150 frames are 6 s at 25 fps, 2.5 s at 60, 1.07 s at 140 and 0.5 s at 300. The partner tasks
are the drug deals, gang and recruit greets, ped chats and shoves, and the scripts' `TASK_GREET_PARTNER` and
`TASK_CHAT_WITH_CHAR`: at high frame rates the two peds turn to walk to each other and give up after a step or two.

**The change.** `PARTNER_GOTO_TIMEOUT_STEP_MS` (40, PC's frame at its 25 fps): `m_timeout` goes up by the number of
40 ms boundaries the game clock crossed this frame, so the walk is given up after 6 s at every rate. At 25 fps that's
1 a frame, as PC's.

cl 13 compiles it (`build.py --nonmatching --fixes`). The matching builds don't define `GTA_FIXES`.
