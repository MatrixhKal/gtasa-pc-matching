# 2026-12-05: the heat haze rises as fast at every frame rate (GTA_FIXES, fpsAF, #4956)

Part of #4956, from fpsAD's third static audit (D16 in its list on #4956). The reference for these fixes is 25 fps.

**How it was measured.** A measuring tree of main with the scene hook and a scratch test block (not committed): headless
i386 with the null renderer and null audio, address randomisation off (`setarch -R`), every frame exactly 1000/R ms of
game time ("uncapped" is the real clock, about 1,500-3,000 fps here). A runtime switch put the fix on and off in one
binary, and the values were logged per frame against the game clock (no pixels needed). The heat haze was forced on (the
hook's `GTASA_SCENE_FX=heathaze`; type 0, speeds 12-18 pixels a 25 fps frame), and `HeatHazeFX` logged the pixels its
180 particles rose, summed, over the last 5 s of each run.

| heat haze rise, all particles | 25 fps | 30 | 60 | 140 | 300 | uncapped |
| --- | --- | --- | --- | --- | --- | --- |
| PC, pixels/s | 60,222 | 56,551 | 54,000 | 50,400 | 43,800 | 0 |
| (share of 25 fps's) | 100% | 94% | 90% | 84% | 73% | 0% |
| fix, pixels/s | 60,222 | 60,544 | 61,369 | 62,532 | 62,731 | 62,912 |
| (share of 25 fps's) | 100% | 101% | 102% | 104% | 104% | 104% |

The fix's few percent above 25 fps's come from where a particle wraps back to the bottom (PC drops the overshoot past
the top, which at 25 fps is up to a whole step). At 25 fps it's PC's to the pixel.

**Cause.** `CPostEffects::HeatHazeFX` moves each particle `(Int32)(hpS * time step * 0.5)` pixels a frame: `hpS` a 25
fps frame's rise, times the frame's share of one, cut to whole pixels. The cut loses up to a pixel a frame, so the
higher the rate, the bigger the share lost, and once every particle's share is under a pixel (12 * 0.5 * time step < 1:
about 425 fps for the slowest at type 0's 12) the haze stands still on screen.

**Fix.** Each particle keeps its fraction of a pixel (`hpYFraction`, beside `hpY`) and carries it to the next frame, so
it rises the same distance over the same time at every rate. At 25 fps the rise is a whole number of pixels, the
fraction stays 0 and nothing changes.
