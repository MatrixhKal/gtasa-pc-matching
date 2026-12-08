# 2026-12-05: (numC) WaterLevel.cpp's numbers named (#4452)

num5's #5030 named `WATER_MAX_POLY_SIZE` and left the rest of WaterLevel.cpp with a comment. This names what has a
meaning beyond its one use, all in `WaterLevel.h` next to the earlier water names, each invented (real names unknown;
Android's WaterLevel.cpp has every one as a literal).

## Done

- The temporary buffers: `WATER_QUAD_VERTICES`/`WATER_QUAD_INDICES` (4 and 6), `WATER_TRI_VERTICES`/
  `WATER_TRI_INDICES` (3), for the counts added after each quad or triangle and the room tests before one.
- The layers' textures: `WATER_TEXTURE_SCALE` (0.08) and `WATER_SECOND_TEXTURE_SCALE` (0.04), used for the texture
  coordinates, the flow scroll and the wobble alike; the wobbles' periods `WATER_TEXTURE_WOBBLE_PERIOD` (4096 ms) and
  `WATER_SECOND_WOBBLE_PERIOD` (8192 ms), masked as `& (PERIOD - 1)`, with `_F` forms for the divisions.
- The waves: `WATER_BIG_WAVES_PERIOD`/`_LENGTH` (5000 ms, 64), `WATER_SMALL_WAVES1_PERIOD`/`_LENGTH_X`/`_LENGTH_Y`
  (3500 ms, 26, 52), `WATER_SMALL_WAVES2_PERIOD`/`_LENGTH` (3000 ms, 20); the light `WATER_SUN_DIR` (0.577, also the
  flat polygons' shading).
- The flow: `WATER_FLOW_FRAME_MASK`/`WATER_FLOW_FRAME` (one frame in 32, the 29th), `WATER_FLOW_CHANGE_RATE`.
- The sea bed's `WATER_SEABED_GREY` (80) and `WATER_SEABED_TEXTURE_SCALE` (8); ScanThroughBlocks' `WATER_FRUSTUM_POINTS`.
- The depth tests: `WATER_MAX_DEPTH_BELOW` (3), `WATER_LIMITED_DEPTH` (6), `WATER_MAX_HEIGHT_ABOVE` (20); the water fog's
  `WATER_FOG_LEAVE_FADE_WAIT` (40 steps).
- The wakes: the fade between `WATER_WAKE_FADE_START` and `WATER_WAKE_FADE_END` (50 and 80; the 30 is their
  difference), the fade-in over `WATER_WAKE_FADE_IN_POINTS`, `WATER_WAKE_NORMALISE_LENGTH_SQR` (9) and
  `WATER_WAKE_MAX_SEGMENT_LENGTH` (13), RenderWakeSegment's `WATER_WAKE_SLICES`, `WATER_WAKE_TEXTURE_SCALE` (0.25),
  `WATER_WAKE_WAVE_PERIOD` (4096 ms) and `WATER_WAKE_WAVE_LENGTH` (32).
- num5's int note now says what's left.

## Decided

- Left bare: the corner subscripts, water.dat's field counts, the random picks, the debug colours' channels, the fog's
  batch of 2046 and its 6 corners; the one-off floats (the wake widths, alphas and the `0.2f + 0.4f * WindClipped`
  heights, whose libGTASA columns the comment above them quotes), the triangle's centre third and 0.71 radius, the far
  sentinels. The `6.283f` and `6.2831855f` stay as written (not Maths.h's `TWOPI`, which is `PI * 2.0f`).
- `#define`s only, no new includes. Same bytes.

`tools/bare-literals.py --per-file`: WaterLevel.cpp 354 → 176.
