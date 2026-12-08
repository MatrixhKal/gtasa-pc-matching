# 2026-12-05: coronas fade in and out in the same time at every frame rate (GTA_FIXES, fpsQ, #4956)

Part of #4427 and #4956. Found while measuring the blinking lights (#5207): above about 750 fps the coronas never
appeared. The reference for these fixes is 25 fps.

**Cause.** `CRegisteredCorona::Update` (Coronas.cpp) moves `FadedIntensity`, a byte, towards the registered
`Intensity` by `FadeSpeed` (`CORONA_DEFAULT_FADE_SPEED`, 15; 30 for two callers) times the time step each frame, and
the float result is truncated into the byte. Each frame loses the fraction: a fade-in gains 30 a frame at 25 fps, 12
of 12.5 at 60, 2 of 2.5 at 300 and 0 of 0.75 at 1000 fps, so from a time step under 1/15 (about 750 fps) a new corona
stays at 0 and is removed and made again each frame: no corona shows at all (the 2dfx lights, the streetlights, the
blinking beacons). A fade-out goes the other way: the truncation takes at least 1 off a frame, so it speeds up.

**Measured.** The headless i386 null-renderer port with the scene hook and a scratch test block (not committed): the
Alhambra club's interior (area 17) at 23:00, its first light's corona set back to 0 at 2 s (a new corona's start), the
time its `FadedIntensity` takes to 255; at 3 s the building hidden (its lights no longer registered), the time to 0.
Frames of exactly 1000/R ms of game time; uncapped on the real clock.

| rate | PC: fade-in | PC: fade-out | fix: fade-in | fix: fade-out |
| --- | --- | --- | --- | --- |
| 25 fps | 0.360 s | 0.360 s | 0.360 s | 0.360 s |
| 30 fps | 0.367 s | 0.367 s | 0.367 s | 0.367 s |
| 60 fps | 0.367 s | 0.333 s | 0.350 s | 0.350 s |
| 140 fps | 0.364 s | 0.307 s | 0.343 s | 0.343 s |
| 300 fps | 0.426 s | 0.283 s | 0.340 s | 0.340 s |
| 600 fps | 0.425 s | 0.213 s | 0.340 s | 0.340 s |
| 1000 fps | never (stays 0) | - | 0.340 s | 0.340 s |
| uncapped (~3,800 fps) | never (stays 0) | - | 0.340 s | 0.340 s |

**The change.** Under `#if defined(GTA_FIXES)`, PC's code in `#else`: the step is the frame's change in the truncated
total of `FadeSpeed` times the game clock's time steps (its milliseconds over `CORONA_FADE_MS_PER_TIME_STEP`, 20),
`floor(now * FadeSpeed / 20) - floor(previous * FadeSpeed / 20)`, so a frame's fraction carries to the next. At 25 fps
a frame is 40 ms and the step is 30, PC's 2.0 time steps times 15, so nothing changes there; at every other rate a
fade takes 0.34-0.37 s. The sun corona's `LightsMult` (a float) is unchanged.

**Gates.** build.py matches; try-func 0 failed; `--nonmatching --fixes` and `--nonmatching --link-only` built;
check-relocation as main; count windows intact; securom --check-tool byte for byte.
