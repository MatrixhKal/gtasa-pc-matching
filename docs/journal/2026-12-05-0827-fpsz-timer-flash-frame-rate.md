# 2026-12-05: a new mission timer or counter flashes as long at every frame rate (GTA_FIXES, fpsZ, #4956)

Part of #4427 and #4956, item X31 of fpsX's audit of the HUD code (the list is on #4956). The reference for these fixes
is 25 fps.

**The flash.** When a mission timer first shows (and a counter set to flash when first shown), `CHud::DrawMissionTimers`
sets `TimerFlashTimer` (`CounterFlashTimer[i]`) to 1 and adds 1 a frame; past `HUD_COUNTER_FLASH_FRAMES` (50) it's 0.
While it isn't 0, the timer is drawn only while `FLASH_EVERY_N_FRAME(4)` is on, which #5151 made 160 ms on, 160 off at
every rate. So the flash is 49 frames long: 2 s at 25 fps, and too short to blink at high rates.

**Measured.** The headless i386 null-renderer port with the scene hook and a scratch test block (not committed), frames
of exactly 1000/R ms of game time; uncapped on the real clock. A countdown clock added with `COnscreenTimer::AddClock`,
the HUD drawn; each frame's `TimerFlashTimer` and whether the timer was drawn logged:

| rate | PC: flash, times it went off, time hidden | fix |
| --- | --- | --- |
| 25 fps | 1.96 s, 6, 0.96 s | 1.96 s, 6, 0.96 s |
| 30 fps | 1.63 s, 5, 0.80 s | 1.97 s, 6, 0.97 s |
| 60 fps | 0.82 s, 2, 0.38 s | 1.97 s, 6, 0.98 s |
| 140 fps | 0.35 s, 1, 0.19 s | 1.96 s, 6, 0.96 s |
| 300 fps | 0.16 s, 0, 0.04 s | 1.97 s, 6, 1.00 s |
| uncapped | 0.015 s, 0, 0.01 s | 1.97 s, 6, 1.00 s |

**The change.** Under `#if defined(GTA_FIXES)` the count goes on only in a frame that starts a new `FLASH_FRAME_MS` (40,
dma.h, #5151's 25 fps frame) of the game clock, as #5225's money counter does. At 25 fps that's every frame, so nothing
changes. The counters' flash is the same code and has the same change.
