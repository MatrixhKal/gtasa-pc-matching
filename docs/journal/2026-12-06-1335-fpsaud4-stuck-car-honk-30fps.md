# 2026-12-06: a stuck car's one honk isn't lost on a frame that starts no new 40 ms (GTA_FIXES, fpsAud4, #4956)

**Done.** Part of a 30 fps audit of every merged #4956 fix, after #5401 showed that "25 fps identical to PC" misses
fixes that only count on frames that start a new 40 ms of the game clock: at 30 fps, PC's own limit, one frame in six
starts none. #5151 gated the whole of `CAutomobile::PlayCarHorn` and `CBike::PlayCarHorn` on such a frame, so that the
wait between honks (`m_NoHornCount`) counts 40 ms. Most callers (`PlayHornIfNecessary`) call every frame, and for them
that works. But `CCarCtrl`'s stuck test (carai.cpp, after a random car's temporary reverse) calls once, on the one frame
it fires. When that frame starts no new 40 ms, the call returned before deciding anything: no honk and no "blocked"
remark, which PC never skips at any frame rate.

Measured headless (x86-64 null-renderer port, scratch scene hook, never committed; every frame exactly 1000/R ms). A
scratch probe clears a car's `m_cHorn` and `m_NoHornCount` once a frame and calls `PlayCarHorn()` once, as the stuck
test does. "decided" means the call honked or chose to stay quiet and set the next wait (`m_NoHornCount`); "lost"
means it returned without doing anything.

| build | 25 fps | 30 fps | 60 fps | 144 fps |
| --- | --- | --- | --- | --- |
| main (#5151) | 3 lost of 900 calls | **155 of 900 (17%)** | **1235 of 2100 (59%)** | **4474 of 5400 (83%)** |
| this change | 3 of 900 | 5 of 900 | 18 of 2100 | 32 of 5400 |
| PC (`PlayCarHorn`'s gate off) | 3 of 900 | 5 of 900 | 18 of 2100 | 32 of 5400 |

(The few "lost" calls in every build are `IsAlarmActivated` and the like.) The wait between honks that #5151 fixed is
kept. With `PlayCarHorn()` called every frame, as `PlayHornIfNecessary` does for a car held up behind another, the
decisions in 120 s were 17 / 18 / 16 / 17 on main, 17 / 20 / 17 / 16 with this change, and 17 / 21 / 41 / 106 with
the gate off.

**Decided.** Only the count waits for a new 40 ms. A call with the wait at 0 decides, as PC's does. At 25 fps every
frame starts a new 40 ms, so nothing changes there. At 30 fps a one-off call is PC's. At high rates the honk can come
one frame (under 40 ms) sooner after its wait runs out. That is far less than the frame-to-frame spread of the wait
itself, 150-277 counts.

**Next.** The audit's other findings are on #4956.
