# 2026-12-06: a replay plays one recorded frame a frame at 30 fps, as PC's (GTA_FIXES, fpsAud4, #4956)

**Done.** Part of a 30 fps audit of every merged #4956 fix, after #5401. #5328 gave the instant replay a clock of its
own: each frame plays every recorded frame that clock has passed (`PlaybackShownTime < PlaybackClockTime`), so a
replay recorded above 30 fps plays at its recorded speed. PC plays one recorded frame a frame. At 25 and 30 fps, where
a replay's frames are the recording's, the two agree only if every frame is exactly as long as the recorded one. A frame
1 ms short leaves the next recorded frame a millisecond ahead of the clock, so that frame plays none and the next plays
two. #5328's own runs had exact 1000/R ms frames both times, which is why its table showed nothing.

Measured headless (x86-64 null-renderer port, scratch scene hook and probe, never committed). 6 s recorded, then
played; the counts are the playback frames (of 150) that played 0, 1 or 2 recorded frames. "Jitter" moves each frame's
start up to that many ms off its 1000/R ms schedule, as a frame limiter's spread does (it doesn't add up). "PC" is
#5328's and #5334's blocks off.

| build | 25 fps, jitter 1 ms | 30 fps, 1 ms | 30 fps, 2 ms | 30 fps, 4 ms |
| --- | --- | --- | --- | --- |
| main | 4 / 142 / 4 | **25 / 100 / 25** | **21 / 109 / 20** | **22 / 108 / 20** |
| this change | 0 / 150 / 0 | 0 / 150 / 0 | 0 / 150 / 0 | 2 / 148 / 0 |
| PC | 0 / 150 / 0 | 0 / 150 / 0 | 0 / 150 / 0 | 0 / 150 / 0 |

#5328's speed is kept: recorded frames played in 150 playback frames (1 ms jitter), recording rate -> playback rate:

| build | 144 -> 30 | 300 -> 30 | 30 -> 60 | 30 -> 144 |
| --- | --- | --- | --- | --- |
| main | 176 | 177 | 75 | 31 |
| this change | 175 | 177 | 75 | 31 |
| PC | 150 | 150 | 150 | 150 |

**Decided.** A recorded frame plays once the clock is more than half a recording step (`REPLAY_RECORD_INTERVAL / 2`,
13 ms) past the one on show. Where the playback's frames are the recording's, each frame then plays exactly one, as
PC's, unless a frame is off by more than 13 ms; the playback still keeps its recorded speed, since the margin is a band
around the clock, not a lag that grows. With exact frames nothing changes at any rate.

**Next.** The audit's other findings are on #4956.
