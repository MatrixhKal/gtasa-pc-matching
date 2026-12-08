# 2026-12-05: (numH) the water creatures', quad bike's, vehicle anim groups' and skidmarks' numbers named (#4452)

WaterCreatures.cpp, QuadBike.cpp, VehicleAnimGroupData.cpp and skidmarks.cpp, with no #4452 note yet (earlier passes
named their timers, chances and sizes; this one extends them).

## Done

- VehicleAnimGroupData.h: CVehicleAnimGroup::GetGroup's compressed indices are libGTASA's DWARF's eVehicleAnimTypes
  (AnimManagerData.h), `ANIM_VEH_TYPE_ALIGN` (0) to `ANIM_VEH_TYPE_OPEN_OUTSIDE_LOCKED` (17), as `#define`s with the
  DWARF's spelling (its `ANIM_VEH_TYPE_TYPE_GETIN_*` included). Real names, so no `real name unknown`.
- WaterCreatures.h, invented beside the burst times already there: `WATER_CREATURE_SCARED_BURST_MIN_MULT`/`_MAX_MULT`
  (35, 50), `WATER_CREATURE_RANDOM_BURST_MIN_MULT`/`_MAX_MULT` (5, 15) and `WATER_CREATURE_RANDOM_BURST_CHANCE` (8 out
  of 1000).
- skidmarks.h, invented: `SKIDMARK_INDICES_PER_POINT` (6, the index list's size and stride and Render's count) and
  `SKIDMARK_BLOODY_POINTS` (8).
- QuadBike.cpp: a note only (tuning).

## Decided

- Left bare, each file's note says so: tuning floats, the vertex pairs (Point * 2), the colours' 255 and 128, the
  lighting's 0.6 and 0.4, the 1000 ms back that stores a new skidmark's next point at once, the water creatures'
  depths, chances and catch-up, and the quad's mouse steering numbers (PC's own).
- `#define`s and existing names only, no new includes. Same bytes.

`tools/bare-literals.py --per-file`: VehicleAnimGroupData.cpp 15 → 0 (so no note), WaterCreatures.cpp 19 → 14,
skidmarks.cpp 19 → 10, QuadBike.cpp 15 (its note only).
