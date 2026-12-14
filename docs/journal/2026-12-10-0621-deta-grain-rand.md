# 2026-12-10: the film grain no longer reseeds the game's random numbers from the clock (detA, #4427)

**Done.** MANSIO2 played differently run to run with one binary, even with the streamer made synchronous (#4427, detA's
scene hook switch). detA's `rand()` log put the first difference at `CPostEffects::Grain`: it reseeds `rand()` with
`time(NULL)` plus the game clock, then with `CTimer::GetCurrentTimeInMilleseconds()` (real time), then every 100
pixels with `time(NULL) + grainSeed + game time`, and fills the grain raster from `rand()`. That is the game's own
generator, so after any frame with grain (rain, night and infrared vision, a script's grain: MANSIO2 turns it on) every
random number the game took followed the wall clock.

The grain has its own generator now, MSVC's (`seed * 214013 + 2531011`, bits 16-30), seeded as PC seeded `srand`. The
noise is PC's number for number, and the game's `rand()` is left alone.

**Learned.**
- Other render code takes `rand()` too, but repeatably: `CGrassRenderer::FlushTriPlantBuffer` and `ProcObjectMan_c`
  store a number and reseed with it after their own seeded run, and `CPostEffects::Initialise` fills the grain raster
  once at start-up. They follow what's drawn, not the clock.
- `LoadSplashes` seeds `rand()` from `QueryPerformanceCounter` for the loading screens; the world's own seeds
  (`CEntity::CreateEffects`, the procedural objects) replace it before play.

**Checked.** MANSIO2 and 11 other missions from fpsF's save through the scene hook, 75 s at exact 30 fps, with the
scene hook's repeatable switch, two batches minutes apart: with the fix all 12 match frame for frame (DES3 apart from
one mission variable); without it MANSIO2's `rand()` state differs from its 175th frame, at the grain's `srand`. All
119 missions with this fix, the particle fix and the switch: 118 match across runs and builds.
