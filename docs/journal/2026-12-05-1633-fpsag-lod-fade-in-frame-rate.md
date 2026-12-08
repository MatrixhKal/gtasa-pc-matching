# 2026-12-05: buildings' detailed models fade in over their LODs in the same time at every frame rate (GTA_FIXES, fpsAG, #4956)

Part of #4956, from fpsAD's third static audit (D18 in its list on #4956). The reference for these fixes is 25 fps.

**How it was measured.** A measuring tree of main with the scene hook and a scratch test block (not committed):
headless i386 with the null renderer and null audio, address randomisation off, every frame exactly 1000/R ms of game
time ("uncapped" is the real clock, about 2,000 fps here). A runtime switch put the fix on and off in one binary. In
Grove Street at noon, 3 s after the scene is set, the test takes the first 8 map models in the renderer's visible list
(atomic, opaque, within 120 m of the camera) and sets their alpha to 0, as `CStreaming::ConvertBufferToObject` does when
a model streams in, then logs the game time each takes to reach 255 again.

| an HD model's fade-in over its LOD | 25 fps | 30 | 60 | 140 | 300 | uncapped |
| --- | --- | --- | --- | --- | --- | --- |
| PC | 0.640 s | 0.533 | 0.266 | 0.115 | 0.054 | 0.007 |
| fix | 0.640 s | 0.633 | 0.616 | 0.607 | 0.617 | 0.607 |

All 8 models give the same time in each run. #5193 fixed the fades of a ped's, vehicle's or object's clump alpha; this
is the other fade, the model's own alpha (`CBaseModelInfo::m_alpha`), which map models fade in with.

**Cause.** When a map model streams in, `ConvertBufferToObject` sets its alpha to 0 (255 for a scene load or a mission
model). `CEntity::PreRender`, once a frame for each model drawn, calls `IncreaseAlpha`, which adds
`MI_ALPHA_FADE_IN_STEP` (16) up to 255, and `CVisibilityPlugins::CalculateFadingAtomicAlpha` draws the model with it over
its LOD. So the fade is 16 frames long at every rate: 0.64 s at 25 fps, 0.05 s at 300, one frame uncapped, where the
detailed models pop in over the LODs.

**The change.** Under `GTA_FIXES` (Entity.cpp), the step is taken once for every 40 ms of the game clock the frame
starts, `CTimer::GetTimeInMilliseconds() / MI_ALPHA_FADE_IN_FRAME_MS -
CTimer::GetPreviousTimeInMilliseconds() / MI_ALPHA_FADE_IN_FRAME_MS` (40, PC's 25 fps frame, defined in
BaseModelInfo.h; #5193's form), with `IncreaseAlpha`'s arithmetic for all of them at once. At 25 fps every frame starts
exactly one, so nothing changes; a paused game doesn't fade, as no frame starts one.
