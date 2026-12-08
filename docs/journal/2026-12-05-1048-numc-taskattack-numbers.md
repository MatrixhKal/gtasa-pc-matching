# 2026-12-05: (numC) TaskAttack.cpp's numbers named (#4452)

Earlier passes named the fight, gun and drive-by controls in TaskAttack.h and noted the floats as tuning. This names
the values that mean the same thing as names elsewhere, and the gun's IK blend time used seven times.

## Done

- Existing names: AnimBlendAssociation.h's `ANIM_INSTANT_BLEND_DELTA` (#5251) for the nine ±1000 blend deltas;
  Timer.h's `TIMER_STEPS_PER_SECOND` for SetMoveAnim's stance blend per step and the throw's button time in steps.
- `TaskAttack.h`, invented (Android has the literal): `USE_GUN_IK_BLEND_TIME` (250 ms), CTaskSimpleUseGun's
  look-at blend in (four LookAt calls) and arm-point blend out (three AbortPointArm calls), next to the other
  `USE_GUN_` names.
- The float note says what's named since. No GTA_FIXES block is touched.

## Decided

- Left bare: the 4/8/16 blend deltas (tuning, as in TaskJumpFall.cpp), the drive-by's PI / 12 and PI / 4 sectors,
  the gun flash's static 250 (a `.data` variable, not the IK time), the random chances, the blood chance, the
  unconscious timer's seconds to ms, the 1000 heading sentinels.
- `#define`s and existing names only, no new includes. Same bytes.

`tools/bare-literals.py --per-file`: TaskAttack.cpp 185 → 166.
