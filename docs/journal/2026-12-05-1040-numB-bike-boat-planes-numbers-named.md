# 2026-12-05: (numB) the bike's, boat's and planes' numbers named (#4452)

Extends num5's #5031 (Bike.cpp's int note, its BIKE_PROCCONT_* names) and num6's #5104 (boat.cpp's int note). The floats
of all three files stay tuning, under their notes from #4975. One PR for the three, as each has only a few left with a
meaning.

## Done

- Bike.cpp: VehicleModelInfo.h's `VEHICLE_ATOMIC_PIPE_NO_EXTRA_PASSES` for BlowUpCar's `0x4000` (the car's, boat's,
  plane's and heli's already use it).
- Boat.h, invented and marked `real name unknown` (Android has the literals): `KEEP_WATER_OUT_NUM_VERTICES` and
  `KEEP_WATER_OUT_NUM_INDICES` (Render's quad that keeps the water out of the hull: its arrays, transforms and draws),
  `WAKE_SKIP_COUNTER_UNSET` (IsVertexAffectedByWake's and CheckForSkippingCalculations' 8).
- Planes.cpp, existing names: the wheel enum for the gear's wheel tests and statuses and the hovercraft skirt's
  suspension heights and lines; `MAX_WHEELS` for the Harrier's contact wheels; Automobile.h's `WHEELMATRIX_NO_TILT`
  and `WHEELMATRIX_NO_STEER` for PreRender's wheel options; Wanted.h's `WANTED_LEVEL3`/`WANTED_LEVEL4` for the police
  planes' wanted levels.

## Decided

- Comments: Bike's comedy controls' cycles, the pad shake cut-out and the five collision tries (as the car's); the boat
  gun's clip, the boat's talk timer and the wake test's skip counts; the planes' firing rate in 16ths; each Render's
  removal range.
- Left bare: Bike.cpp's wheel line subscripts (#5031 explained them by Bike.h's layout); the Vortex's bouncing panel
  node (21 is CAR_MISC_B and PLANE_GEAR_L alike, so which one is meant isn't known); the generated planes' random `case`s;
  the boat's debug handling field `case`; CRGBA components; the boat's flying component's 20 s life (#5244's
  `FLYING_COMPONENT_LIFE_FEW` is the car's life with few temporary objects; the boat's doesn't count them).
- `#define`s and existing names only, no new includes. Same bytes.

`tools/bare-literals.py --per-file`: Bike.cpp 265 → 264, boat.cpp 226 → 217, Planes.cpp 171 → 159.
