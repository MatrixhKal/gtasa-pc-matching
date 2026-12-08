# 2026-12-05: holding Group-Forward disbands the group at every frame rate (GTA_FIXES, fpsT, #4956)

Part of #4427 and #4956, item O17 of fpsO's second static audit of src/Game (a time summed from the frames' milliseconds
and compared with `==`). The reference for these fixes is 25 fps.

**Measured.** A scratch test block on `scene-hook.patch` (not committed) in the headless i386 Linux port (null
renderer, game data from a retail install), at LS airport's south runway. A random ped is made CJ's follower
(`CPedGroupMembership::AddFollower`), Group-Forward (`CPad::GetGroupControlForward`, scratch forcing) is held for 2 s and
let go for 0.5-0.6 s, and a trial counts as disbanded if the follower has left the group at the end of the hold; the
follower is put back for the next trial. Every frame is exactly 1000/R ms of game time (a scratch line in
`CTimer::Update`), with "jitter" each frame's start moved by up to +-0.3 ms (not adding up, as the frame limiter's
pacing does) and "uneven" by up to +-3 or +-5 ms; uncapped is the port's own rate on the real clock (about 3,500 fps).
"PC" is main's code, which is PC's here, with `GTA_FIXES`' clock (#4943: each frame's whole milliseconds, the fraction
carried).

| frames | PC: disbanded | fix: disbanded |
| --- | --- | --- |
| 25 fps | 20 of 20 | 20 of 20 |
| 30 fps | 20 of 20 | 20 of 20 |
| 60 fps | 20 of 20 | 20 of 20 |
| 140 fps | 20 of 20 | 20 of 20 |
| 300 fps | 20 of 20 | 20 of 20 |
| 59.94 fps | 0 of 20 | 20 of 20 |
| 144 fps | 0 of 20; 0 of 40 with jitter | 20 of 20; 40 of 40 |
| 25 fps, jitter | 20 of 20 | 20 of 20 |
| 60 fps, jitter | 15 of 20 | 20 of 20 |
| 140 fps, jitter | 17 of 20 | 20 of 20 |
| 300 fps, jitter | 15 of 20 | 20 of 20 |
| 45 fps, uneven (+-5 ms) | 4 of 40 | 40 of 40 |
| 100 fps, uneven (+-3 ms) | 4 of 40 | 40 of 40 |
| uncapped | 20 of 20 | 20 of 20 |

**Cause.** `CPlayerPed::ProcessGroupBehaviour` adds each frame's milliseconds to `m_DPadUpPressedInMilliseconds` while
Group-Forward is held and disbands the group only when the sum is `== PLAYER_GROUP_DISBAND_HOLD_TIME` (1200). Letting go
sends the group on only below 1200, so a hold that steps over 1200 does nothing at all. The sum lands on 1200 when 1200
ms is a whole number of frames and the clock doesn't wobble: 25 fps (30 frames of 40 ms), and the other exact rates
whose 1.2 s is whole frames. At 144 fps (frames of 6.9 ms) and 59.94 it never does, and with real frames, which are
never exactly even, it mostly doesn't. Uncapped at thousands of fps the frames are 0 or 1 ms and it always lands. The
hold on Group-Back already uses `>=`. With PC's own clock (no `GTA_FIXES`) each frame's milliseconds are cut to whole
ones instead, so exactly 30 fps adds 33 a frame and never lands on 1200 either.

**The change.** The group is disbanded on the frame the held time reaches 1200 ms or passes it, once (the time before
the frame's milliseconds are added is below 1200). At 25 fps that's the same frame as PC's (the 30th), so nothing
changes.

cl 13 compiles it (`build.py --nonmatching --fixes`). The matching builds don't define `GTA_FIXES`.
