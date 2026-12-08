# 2026-12-05: (numC) carctrl.cpp's numbers named (#4452)

num5's #5029 put a note for carctrl.cpp's ints next to num1's float note. carctrl.h already names most of the file's
creation, cruise and racing values, so this takes what's left with a meaning of its own.

## Done

- `carctrl.h`, invented (Android has the literals): `CAR_NO_GROUND_Z` (1.0e9: ClosestZ before either vertical line
  finds ground, eight uses in three functions); `CAR_GEN_DIAGONAL_DIR` (0.707: a unit direction at 45 degrees, for
  the top-down camera and the emergency cars, where RequiredDotProduct is -1 so any would do; beside
  `CAR_GEN_WIDE_DOT`, which is the same number as a dot product); `CAR_POOL_CHECK_FRAME_MASK`/`_FRAME` (one frame in 8)
  and `CARS_TO_KEEP_PRUNE_FRAME_MASK`/`_FRAME` (one frame in 64), after garages.h's frame staggers.
- Existing: Timer.h's `TIMER_STEPS_PER_SECOND` for the speeds taken a second ahead (the braking and warn-peds
  distances, the planes' and helis' look-ahead, the aim at the player's and a target's future position); Maths.h's
  `DEGTORAD` for DealWithBend_Racing's four turn angles (it expands to the `n * PI / 180.0f` the comment there asks
  for).
- The comments quoting `ClosestZ = 1.0e9f` and `DirX = DirY = 0.707f` use the names; num5's note says what's named.

## Decided

- Left bare: the random chances, the four-frame switch in GenerateOneRandomCar, the plane terrain angles' table, the
  heli throttle jitter, the gas pedal's 0.25/0.125 per speed difference and the rest of the steering tuning, the
  `1000.0f / ActualSpeed` link times.
- `#define`s and existing names only, no new includes. Same bytes.

`tools/bare-literals.py --per-file`: carctrl.cpp 338 → 311.
