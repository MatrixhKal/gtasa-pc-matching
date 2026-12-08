# 2026-12-05: (numC) TaskJumpFall.cpp's numbers named (#4452)

num4's #5013 explained the climb probe's sphere layout and the fall directions in comments; num1's note covers the
file's tuning floats. This names what has a meaning of its own.

## Done

- `AnimBlendAssociation.h`, invented: `ANIM_INSTANT_BLEND_DELTA` (1000: a blend delta that blends an animation fully in
  or out on the next update), next to `ANIM_FINISHED_BLEND_OUT_DELTA`. TaskJumpFall.cpp's 20 instant blends use it
  (`-ANIM_INSTANT_BLEND_DELTA` for the blend-outs). The other files' 1000.0f blends are left for their own passes.
- `Ped.h`, invented: the footprints, `PED_FOOTPRINT_DROP` (0.1), `PED_FOOTPRINT_FORWARD` (0.2),
  `PED_FOOTPRINT_HALF_LENGTH` (0.26), `PED_BLOODY_FOOTPRINT_HALF_WIDTH` (0.14), `PED_BLOODY_FOOTPRINT_LIFETIME`
  (3000 ms) and `PED_BLOODY_FOOTPRINT_STEP` (20 off m_nTimeOfDeath's count, TaskBasic.h's `BLOODY_FOOTPRINTS_COUNT`).
  CTaskSimpleJump::Launch leaves one under each foot (so `PED_BLOODY_FOOTPRINT_STEP * 2`, where it was 40). The same
  prints in CPed::DoFootLanded use the names too, with the sand prints' flipped length.
- Existing: Timer.h's `TIMER_STEPS_PER_SECOND` for the fall scream's speed per second, TaskPlayer.h's
  `PLAYER_STICK_PER_MOVE_BLEND` for the jet pack's stick.

## Decided

- Left bare: the climb probe's 51 spheres and the piece numbers ScanToGrabSectorList tests (num4: the subscript is
  the piece), the climb, stand-up, vault and edge models' bounds, the fall directions, the 4.0f and 8.0f blends
  (tuning, as everywhere), the shadows' colours and z distance.
- `#define`s and existing names only, no new includes. The #4956 GTA_FIXES blocks are untouched. Same bytes.

`tools/bare-literals.py --per-file`: TaskJumpFall.cpp 339 → 301, Ped.cpp 318 → 308.
