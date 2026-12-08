# 2026-12-05: the menu's helper text, stats scroll and user-track scan bar go as fast at every frame rate (GTA_FIXES, fpsZ, #4956)

Part of #4427 and #4956, items X34, X35 and X37 of fpsX's audit of the frontend code (the list is on #4956). The
reference for these fixes is 25 fps. The menu runs at the frame limit too, or uncapped with the limiter off.

**The three.**
- X34: a helper text (the defaults restored, the scan's result, the stats saved) fades from `HELPER_FADE_START` (300) by 2 in a
  frame more than `HELPER_FADE_TIME` (10) ms of the pause-mode clock after its last step (`DisplayHelperText`): every
  frame up to 100 fps, then every second, third or fourth.
- X35: the stats screen scrolls a step in a frame more than `STATS_SCROLL_TIME` (40) ms after its last step
  (`PrintStats`): every other frame at 25 fps, every third at 60, every sixth at 140.
- X37: the user-track scan screen's bar moves a pixel a frame while `FLASH_EVERY_N_FRAME(4)` is on (half the time).

**Measured.** The headless i386 null-renderer port with the scene hook and a scratch test block (not committed), frames
of exactly 1000/R ms; uncapped on the real clock. The pause menu opened; then the stats screen with `HELPER_SAVED_STATS`
set (its fade logged until it's reset), the stats screen alone (`StatScroll` logged at the normal speed), and the scan
screen (`DisplayWarningScreenForUserTrackScanning` set, the bar's `anim_x` logged):

| rate | PC: helper fade / stats steps a second / bar's crossing | fix |
| --- | --- | --- |
| 25 fps | 5.96 s / 12.5 / 8.2 s | 5.96 s / 12.5 / 8.2 s |
| 30 fps | 4.97 s / 15.0 / 6.7 s | 5.97 s / 12.6 / 8.0 s |
| 60 fps | 2.48 s / 20.1 / 3.3 s | 5.93 s / 12.8 / 7.9 s |
| 140 fps | 2.13 s / 23.5 / 1.4 s | 5.94 s / 12.6 / 7.9 s |
| 300 fps | 1.99 s / 23.1 / 0.66 s | 5.94 s / 12.6 / 7.9 s |
| uncapped | 1.64 s / 24.5 / 0.02 s | 5.93 s / 12.5 / 7.9 s |

**The change.** Under `#if defined(GTA_FIXES)` each takes its step once a frame that starts a new slot of the pause-mode
clock: `HELPER_FADE_FRAME_MS` (40) for the fade and `FLASH_FRAME_MS` (40, #5151's) for the bar, one of PC's 25 fps
frames, and `STATS_SCROLL_FRAME_MS` (80) for the stats, two of them, as PC's 25 fps scrolls every other frame. At 25 fps
nothing changes.

Not changed: the splash screens' fades (`CLoadingScreen::DoPCScreenChange` and the title fades, X38) count presents
(`DisplayPCScreen` in a loop), not game frames. No frame limit applies there, so their length goes with how fast the
machine presents (the monitor's refresh with vsync) on PC as it is, and the frame-rate setting doesn't change it.
