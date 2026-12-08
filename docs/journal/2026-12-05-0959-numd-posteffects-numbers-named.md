# 2026-12-05: (numD) the post effects' numbers named, second pass (#4452)

num4's #5017 named the filters' screen quad, FX_SPEED_VARS' bands and Grain's screen width, and commented the
members' initial values, the grain raster, the heat haze types and the written-out quads. This pass adds the int note
num6 found missing and names the grain raster's pixel format.

## Done

- PostEffects.h, invented: `GRAIN_RASTER_DEPTH` (32, the grain raster's rwRASTERFORMAT8888) and `GRAIN_PIXEL_BYTES`
  (4, the step of both loops that fill it).
- DrawQuad's strip draws `PE_QUAD_NUM_VERTICES` (#5017's name for the filters' screen quad) where it had a 4.
- An int note under num1's float note.

## Decided

- Left as num4 left them: the members' starting values (named in place), the heat haze types' settings, colours and
  the temp buffers' quads, all in the note now.
- `#define`s only, no new includes. Same bytes.

`tools/bare-literals.py --per-file`: PostEffects.cpp 246 → 240 counted literals.
