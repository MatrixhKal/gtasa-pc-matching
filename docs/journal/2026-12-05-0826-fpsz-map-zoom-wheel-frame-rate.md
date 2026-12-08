# 2026-12-05: the map menu's zoom and scroll go as fast and keep every mouse-wheel notch at every frame rate (GTA_FIXES, fpsZ, #4956)

Part of #4427 and #4956, item X33 of fpsX's audit of the frontend code (the list is on #4956). The reference for these
fixes is 25 fps.

**The gate.** `CMenuManager::AdditionalOptionInput`'s map screen zooms (by 7, and 21 more for a wheel's notch) and
scrolls (the cursor or the map, by a fixed amount) only in a frame more than `MAP_PRESS_TIME` (20) ms of the pause-mode
clock after `LastMapPress`, which is then set to now. At 25 fps that's every frame; at 60 every other one, at 140 every
third, at 300 one in 6 or 7. So a held key or shoulder button zooms and scrolls up to 1.9 times as fast as at 25 fps,
and a mouse wheel's notch, which `CPad::UpdateMouse` reports in one frame only, does nothing when it lands on a frame
where the gate is shut.

**Measured.** The headless i386 null-renderer port with the scene hook and a scratch test block (not committed), frames
of exactly 1000/R ms; uncapped on the real clock. The pause menu opened, then the map at its closest zoom. Wheel notches
were fed through `CPad::UpdateMouse` (forward, zooming out) for 3 s at gaps of 100-200 ms (a slow turn), and for 1 s at
gaps of 40-80 ms (a fast one), from a fixed pseudo-random sequence so they don't lock to a frame rate's pattern; then
Page Up held 2 s, then the right arrow held 2 s.

| rate | PC: notches kept, slow / fast | fix | PC: Page Up / right arrow, steps a second | fix |
| --- | --- | --- | --- | --- |
| 25 fps | 18 of 18 / 13 of 13 | all | 25.0 / 25.0 | 25.0 / 25.0 |
| 30 fps | 19 of 19 / 14 of 14 | all | 30.0 / 30.0 | 25.0 / 25.0 |
| 60 fps | 10 of 20 / 6 of 16 | all | 30.0 / 30.0 | 25.0 / 25.0 |
| 140 fps | 6 of 20 / 5 of 17 | all | 47.0 / 47.0 | 25.0 / 25.0 |
| 300 fps | 5 of 20 / 1 of 18 | all | 43.0 / 43.0 | 25.0 / 25.0 |
| uncapped | 0 of 20 / 0 of 18 | all | 47.5 / 47.5 | 25.0 / 25.0 |

**The change.** Under `#if defined(GTA_FIXES)` the gate (`MAP_PRESS_DUE`, Frontend.h) is a frame that starts a new
`MAP_PRESS_FRAME_MS` (40) of the pause-mode clock, one of PC's 25 fps frames, and a wheel's notch zooms in its own frame
whether the gate is open or not. At 25 fps every frame starts a new 40 ms and the gate was always open, so nothing
changes. PC's sites spell the gate through the same macro, whose `#else` is PC's expression.
