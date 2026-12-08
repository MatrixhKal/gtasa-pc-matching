# 2026-12-05: the radar's runway light runs down the runway as fast at every frame rate (GTA_FIXES, fpsZ, #4956)

Part of #4427 and #4956, item X36 of fpsX's audit of the HUD code (the list is on #4956). The reference for these fixes
is 25 fps.

**The light.** In an aircraft near an airstrip the radar shows the runway with a light running along it.
`CRadar::DrawEntityBlip` moves it `RUNWAY_LIGHT_STEP` (100) along the runway in a call more than `RUNWAY_LIGHT_TIME`
(3) ms of the pause-mode clock after its last step, and in every call while it's off the radar's circle. `DrawBlips`
calls it twice a frame, so at 25 fps the light takes a step a frame on the radar and two off it.

**Measured.** The headless i386 null-renderer port with the scene hook and a scratch test block (not committed), frames
of exactly 1000/R ms of game time; uncapped on the real clock. CJ in a Dodo on LS airport's south runway, 270 m from the
airstrip's point, for 12 s; `offset_pos` logged at each call. Time for one run down the runway (from the far end round
to the far end):

| rate | PC | fix |
| --- | --- | --- |
| 25 fps | 0.520 s | 0.520 s |
| 30 fps | 0.433 s | 0.520 s |
| 60 fps | 0.217 s | 0.520 s |
| 140 fps | 0.093 s | 0.520 s |
| 300 fps | 0.055 s | 0.520 s |
| uncapped | 0.026 s | 0.520 s |

**The change.** Under `#if defined(GTA_FIXES)` the light moves only in a frame that starts a new `RUNWAY_LIGHT_FRAME_MS`
(40) of the game clock, one of PC's 25 fps frames, and in such a frame as PC's (both calls, the 3 ms test). At 25 fps
that's every frame, so nothing changes. A first form that took one step a 40 ms slot of the pause-mode clock dropped the
second call's step off the radar, which would have changed 25 fps; this one doesn't.
