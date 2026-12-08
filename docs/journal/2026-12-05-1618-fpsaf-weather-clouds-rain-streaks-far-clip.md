# 2026-12-05: low clouds, San Fierro's fog, rain streaks and the far clip's ramp move as fast at every frame rate (GTA_FIXES, fpsAF, #4956)

Part of #4956, from fpsAD's third static audit (D13, D14 and D15 in its list on #4956): three small weather effects
stepped once a frame, together as they're all in the weather's per-frame code and two of them feed the rain streaks. The
reference for these fixes is 25 fps.

**How it was measured.** A measuring tree of main with the scene hook and a scratch test block (not committed): headless
i386 with the null renderer and null audio, address randomisation off (`setarch -R`), every frame exactly 1000/R ms of
game time ("uncapped" is the real clock, about 1,500-3,000 fps here). A runtime switch put the fix on and off in one
binary, and the values were logged per frame against the game clock (no pixels needed).

| effect | 25 fps | 30 | 60 | 140 | 300 | uncapped |
| --- | --- | --- | --- | --- | --- | --- |
| low volumetric clouds' drift, m/s at a wind of 1 (camera at 400 m, RAINY_SF): PC | 2.48 | 2.98 | 5.90 | 13.75 | 29.5 | 207 |
| fix | 2.48 | 2.48 | 2.46 | 2.46 | 2.46 | 2.46 |
| San Fierro's moving fog (FOGGY_SF, downtown SF), m/s per unit of a patch's share of the wind: PC | 2.12 | 2.55 | 5.09 | 11.9 | 25.5 | 215 |
| fix | 2.12 | 2.12 | 2.12 | 2.12 | 2.12 | 2.12 |
| a rain streak's life (RAINY_SF, mean of 1,300+), ms: PC | 132 | 113 | 56 | 24 | 11 | 2.1 |
| fix | 132 | 133 | 130 | 130 | 123 | 94 |
| `m_FogReduction` 0 to 64 (camera turned to look straight down), s: PC | 2.60 | 2.17 | 1.08 | 0.47 | 0.22 | 0.03 |
| fix | 2.60 | 2.60 | 2.58 | 2.54 | 2.55 | 2.55 |

The way back (64 to 0, camera level again) times the same as the way up in every run. At 25 fps every fix's numbers are
PC's to the last digit. The uncapped streak's life is shorter because the camera's 8 m sphere test runs every frame and
the real clock's frames aren't even; it still falls at 25 fps's speed.

**Causes.**

- **Clouds and fog** (`CClouds::VolumetricCloudsRender`, `CClouds::MovingFog_Update`): each cloud moves `WindDir *
  m_fVolumetricCloudWindMoveFactor` (0.1) and each fog patch `windVector * fSpeedFactor` once a frame, so they drift
  with the frame rate. The low clouds are what a plane flies through above 220 m.
- **Rain streaks** (`CWeather::RenderRainStreaks`): once a frame, `CurrentRainParticleStrength` steps 1 toward its
  target, and each of the streaks drops a random 0.01-0.1 m, which on its integer coordinates is a whole metre, and
  loses 2-5 of its alpha. So at high rates they fell at hundreds of m/s and died in a few milliseconds.
- **The far-clip ramp** (`CTimeCycle::CalcColoursForPoint`): `m_FogReduction` steps 1 a frame over 0-64 while the camera
  looks straight down or is in a no-rain cull zone (a tunnel) or a cutscene runs, and back otherwise. It opens the far
  clip up to 650 m (`m_FogReduction * 10.16`) and scales the rain streaks' strength down, so in rain or fog the view
  popped open and the streaks cut out on entering a tunnel at high rates, where at 25 fps they eased over 2.6 s.

**Fix.**

- Clouds and fog: the per-frame move is times `CLOUD_DRIFT_PER_TIME_STEP (0.5) * CTimer::GetTimeStep()` (clouds.h), as
  #5137's rule for an amount a frame.
- Rain streaks: the strength's step and each streak's fall and fade are taken `RAIN_FRAMES_PER_TIME_STEP` (0.5,
  AddRain's, #4799) times a time step, the fraction carried to the next frame: once a frame at 25 fps, 0, 1 or more
  times a frame at other rates. The streaks are still drawn every frame. (#4799 left the streaks as they were because it
  was after their number, which is fixed; this is their motion.)
- Far clip: `m_FogReduction` steps `FOG_REDUCTION_FRAMES_PER_TIME_STEP` (0.5) times a time step, the fraction carried.

At 25 fps nothing changes. The sandstorm's haze particle a frame (D12) is a particle emitter's rate, so it's left to
fps6's claim.
