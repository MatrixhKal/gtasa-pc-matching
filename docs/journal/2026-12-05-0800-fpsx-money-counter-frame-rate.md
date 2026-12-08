# 2026-12-05: the HUD's money counter rolls at the same speed at every frame rate (GTA_FIXES, fpsX, #4956)

Part of #4427 and #4956, from fpsX's audit of the audio and HUD code (the list is on #4956). The reference for these
fixes is 25 fps.

**The counter.** `CPlayerInfo::Process` moves `DisplayScore`, the money the HUD shows, towards `Score` once a frame by
a step picked from the gap: 12345 over $100,000, 1234 over $10,000, 123 over $1,000, 42 over $50, else 1. With no time
step, so the roll is a number of frames.

**Measured.** The headless i386 null-renderer port with the scene hook and a scratch test block (not committed), frames
of exactly 1000/R ms of game time; uncapped on the real clock. The money changed by +$100, +$1,000, +$5,000, -$5,000 and
+$250,000, a few seconds apart; the time until `DisplayScore` equals `Score`:

| rate | PC: +100 / +1,000 / +5,000 / -5,000 / +250,000 | fix |
| --- | --- | --- |
| 25 fps | 0.72 / 2.28 / 2.88 / 2.88 / 7.40 s | 0.72 / 2.28 / 2.88 / 2.88 / 7.40 s |
| 30 fps | 0.60 / 1.90 / 2.40 / 2.40 / 6.17 s | 0.70 / 2.27 / 2.87 / 2.87 / 7.37 s |
| 60 fps | 0.30 / 0.95 / 1.20 / 1.20 / 3.08 s | 0.70 / 2.27 / 2.87 / 2.87 / 7.38 s |
| 140 fps | 0.13 / 0.41 / 0.51 / 0.51 / 1.32 s | 0.69 / 2.24 / 2.84 / 2.84 / 7.37 s |
| 300 fps | 0.06 / 0.19 / 0.24 / 0.24 / 0.62 s | 0.71 / 2.27 / 2.87 / 2.87 / 7.39 s |
| uncapped | 0.005 / 0.017 / 0.022 / 0.021 / 0.061 s | 0.69 / 2.25 / 2.85 / 2.85 / 7.37 s |

**The change.** Under `#if defined(GTA_FIXES)` the step is taken only in a frame that starts a new
`DISPLAY_SCORE_STEP_MS` (40) of the game clock, one of PC's 25 fps frames (as #5168's upside-down check). At 25 fps
that's every frame, so nothing changes. Below 25 fps it stays a step a frame, as PC's.
