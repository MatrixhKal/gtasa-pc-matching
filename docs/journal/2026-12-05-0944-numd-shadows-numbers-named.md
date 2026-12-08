# 2026-12-05: (numD) the shadows' numbers named, second pass (#4452)

Shadows.h already names the arrays, the shadow textures, the vehicle shadows' distances and the oil's times (the
earlier passes), and num6's #5104 put an int note under num1's float note. This pass names the three things that note
pointed at or left as plain numbers.

## Done

- `STATUS_ABANDONED` (Entity.h's enum) for ShadowsForVehicle's status 4: a bike left lying on its side, whose shadow
  stretches with its tilt. Android writes the 4.
- Shadows.h, invented (Android has the literals): `SHADOW_CLIP_MAX_POINTS` (CastShadowEntityXY's two point lists and
  texture lists, the quad clipped against a triangle's edges), and `OIL_FIRE_SIZE`/`OIL_FIRE_BURN_TIME` (the fire
  UpdatePermanentShadows and the oil's ignition start, three calls).
- num6's int note loses the two items now named and gains the permanent shadows' last-quarter fade and the mission
  marker's 2048 ms pulse.

## Decided

- `OIL_FIRE_BURN_TIME` is kept apart from `OIL_DONE_BURNING_TIME`: both are 2000 ms, but one is the fire's burn time
  and the other how long burnt-out oil stays.
- `#define`s and an existing enum only, no new includes. Same bytes.

`tools/bare-literals.py --per-file`: Shadows.cpp 147 → 138 counted literals.
