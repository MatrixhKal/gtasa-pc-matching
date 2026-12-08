# 2026-12-05: (numC) Ped.cpp's numbers named (#4452)

num5's #5031 and num1's note left Ped.cpp's tuning and one-off ints with comments. This names the values that recur
or encode something; the footprints are named in the TaskJumpFall.cpp PR (#5251), which touches DoFootLanded, so this
one leaves those lines alone.

## Done

- `Ped.h`, invented (Android has the literals), next to `NUM_WEAPON_SLOTS`: `PED_FADE_OUT_STEP` (8) and
  `PED_FADE_IN_STEP` (16), in both arms of #4956's GTA_FIXES fade block (same values, same meaning; its behaviour is
  unchanged); `PED_BLEED_DRAW_DIST_SQR` (2500: 50 units); `PED_DRUGGED_CHAT_PERIOD` (16384, both arms of its GTA_FIXES
  block alike); `PED_CAR_BOX_CLEARANCE` (0.355, PositionPedOutOfCollision's four tests);
  `PED_FIRELA_LADDER_MIN_DEPTH` (900) and `PED_FIRELA_LADDER_Z_SHIFT` (1000), PositionAttachedPed's way of marking a
  ped on the FIRELA's ladder through its offset.
- Existing: HierarchyIds.h's `PED_HEAD` for the two `m_nLimbRemoveIndex == 2` tests (the index is a ped frame, as
  RemoveBodyPart stores it).
- num1's note says what's named.

## Decided

- Left bare: the random chances and spreads, the per-type money, accuracy and shoot rates, the alphas and shadow
  colours, the footstep volumes in dB, the gang members' random weapons, the rain's 900 height (not World.h's 950),
  RandomSeed's 32767.0f range (MSVC's `RAND_MAX` needs stdlib.h, which isn't included).
- `#define`s and existing names only, no new includes. Same bytes.

`tools/bare-literals.py --per-file`: Ped.cpp 308 → 295 (on main after #5251, which named the footprints).
