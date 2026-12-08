# 2026-12-05: (numH) TaskCollisionResponse.cpp's, TaskCar.cpp's and TaskCarUtils.cpp's numbers named (#4452)

Three task files with no #4452 note yet. num1's notes didn't cover them; this names what has a meaning and adds a note
for the rest.

## Done

- `PedGeometryAnalyser.h`, invented: `ENTITY_SIDE_FRONT`/`_LEFT`/`_BACK`/`_RIGHT` (0 to 3), the sides
  ComputeEntityDirs gives a direction for, which ComputeEntityHitSide and ComputePedHitSide return. TaskCollisionResponse.cpp
  uses them for the high impact falls' animations, ComputeMoveDir's switch, the run-over that turns a side hit into a
  front one, and the dive off an attached vehicle (its dirs' and box planes' subscripts). Those arrays take
  TaskCollisionResponse.h's `WALK_ROUND_NUM_BOX_SIDES`, the walk-round routes' count of the same box sides.
- `AnimBlendAssociation.h`'s `ANIM_INSTANT_BLEND_DELTA` (numC's, from TaskJumpFall.cpp) for the 1000.0f blends: two in
  TaskCollisionResponse.cpp, the two instant deaths' `m_fDieAnimBlendDelta` in TaskCar.cpp, and twelve in
  TaskCarUtils.cpp (`-ANIM_INSTANT_BLEND_DELTA` for the blend-outs).
- TaskCarUtils.cpp: `ANIM_VEH_VAN` for the vanilla branch's `AnimGroup == 101` (the GTA_FIXES branch's comment already
  says 101 is ANIM_VEH_VAN's own number; that branch is untouched).

## Decided

- Left bare, each file's note says so: the 4.0f, 8.0f and 16.0f blend deltas (tuning, as numC left them), the look
  at's 350 ms blend, random rolls, a beat's length from beats a minute, the pad jolt's scale, the walk-round's side
  steps, the near-zero move test, angle tolerances as fractions of PI, the quick drag-out's written-out animation
  offset, the 600 ms line-up blend and the tuning floats.
- `#define`s and existing names only, no new includes. Same bytes.

`tools/bare-literals.py --per-file`: TaskCollisionResponse.cpp 26 → 14, TaskCar.cpp 26 → 24, TaskCarUtils.cpp 20 → 7.
