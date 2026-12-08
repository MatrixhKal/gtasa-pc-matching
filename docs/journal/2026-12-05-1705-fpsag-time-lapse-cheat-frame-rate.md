# 2026-12-05: the time-lapse cheat runs the clock as fast at every frame rate (GTA_FIXES, fpsAG, #4956)

Part of #4956, from fpsAD's third static audit (D27 in its list on #4956). The reference for these fixes is 25 fps.

**How it was measured.** A measuring tree of main with the scene hook and a scratch test block (not committed):
headless i386 with the null renderer and null audio, address randomisation off, every frame exactly 1000/R ms of game
time ("uncapped" is the real clock, about 1,700-2,300 fps here). A runtime switch put the fix on and off in one binary.
The time-lapse cheat (`FASTWEATHER_CHEAT`) is turned on in Grove Street and the game clock's minutes are counted over
10 s of game time:

| time-lapse cheat: a game day takes | 25 fps | 30 | 60 | 140 | 300 | uncapped |
| --- | --- | --- | --- | --- | --- | --- |
| PC | 57.6 s | 48.0 | 24.0 | 10.3 | 4.8 | 0.49 |
| fix | 57.6 s | 57.6 | 57.6 | 57.6 | 57.6 | 57.6 |

**Cause.** With the cheat on, `CClock::Update` moves the clock on a minute every frame, whatever the time. So the day
goes by 12 times as fast at 300 fps as at 25, and uncapped in half a second, too fast to see.

**The change.** Under `GTA_FIXES` (Clock.cpp) the cheat moves it on a minute for every 40 ms of the game clock the frame
starts, `CTimer::GetTimeInMilliseconds() / CLOCK_TIME_LAPSE_FRAME_MS != CTimer::GetPreviousTimeInMilliseconds() /
CLOCK_TIME_LAPSE_FRAME_MS` (40, PC's 25 fps frame, in Clock.h; #5193's form). At 25 fps every frame starts one, so
nothing changes.
