# 2026-12-05: (numH) TaskSeekEntity.cpp's, TaskPolice.cpp's and formation.cpp's numbers named (#4452)

Three more task files with no #4452 note yet: the seeks, the police tasks and the group formations.

## Done

- TaskPolice.cpp, existing names: AnimBlendAssociation.h's `ANIM_INSTANT_BLEND_DELTA` for the arrest's instant
  blend-out; TaskSeekEntity.h's `SEEK_ENTITY_MAX_SEEK_TIME`/`SEEK_ENTITY_PERIOD` for the arrest's and the car's seeks
  (the same 50000 and 1000 ms; the header's comment now says TaskPolice.cpp starts them too); copped.h's
  `NUM_COP_CRIMINALS` for the loops over the cop's criminals; TaskGoTo.h's `WANDER_NUM_DIRS` for the cop's wander.
- formation.h, invented: `FORMATION_BOX_NUM_CORNERS` (4) for FindCoverPointsBehindBox's corner arrays and loops.
- A note after the includes of each file for what stays bare.

## Decided

- Left bare (the notes say so; Android has them as literals): TaskSeekEntity.cpp's vehicle seek positions by
  `m_posId` (already explained by the comment there), the follow offsets' moving slots by index, the footsteps' route
  limit of 8 (CPointRoute's `MAX_NUM_ROUTE_ELEMENTS`, which is private to it), a 1 in 50 chance; TaskPolice.cpp's 0.6 s
  speech delay, the top speed's `* 60.0f`, an even chance as `& 3) < 2` and the move test's 50.0f; formation.cpp's
  gather `case`s (group sizes, each named by its radius), the nearest-distance searches' far-away starts and a box's
  corners by index (`(C + 2) & 3` the opposite one); the blend deltas and tuning floats.
- `#define`s and existing names only, no new includes. Same bytes.

`tools/bare-literals.py --per-file`: TaskPolice.cpp 17 → 8, formation.cpp 13 → 8; TaskSeekEntity.cpp 18 (a note only).
