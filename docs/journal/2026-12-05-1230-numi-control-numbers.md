# 2026-12-05: (numI) the small control files' numbers named (#4452)

Six Control files with no #4452 note yet: pedpath.cpp, gangwars.cpp, phones.cpp, darkel.cpp, pickups.h and replay.h.
shopping.h, also on the list, has no counted literal left since numG's #5270, so it needs nothing.

## Done

- pedpath.cpp: CalcPedRoute's diagonal neighbours (39 and 41 cells away in the 40 x 40 grid) are
  `PEDPATH_GRID_SIZE - 1` and `PEDPATH_GRID_SIZE + 1`, next to the `PEDPATH_GRID_SIZE` steps an earlier pass named.
- pickups.h, invented (Android has the literal): `PICKUP_COORS_SCALE` (8.0f), CPickup's Int16 eighths of a unit (as
  numG's `PF_COORS_SCALE` is the path nodes').
- phones.cpp: PhonePutDownCB's -1000.0f blend delta is AnimBlendAssociation.h's `-ANIM_INSTANT_BLEND_DELTA`.
- Notes in all six files; pickups.h's TextIndex width and replay.h's sizes (clothes.h's `CLOTHES_MAX_MODELS` and
  `CLOTHES_MAX_TEXTURES`, DamageMgr.h's `MAX_WHEELS`, not included there) are pointed at by comment.

## Learned

- darkel.cpp doesn't reach AnimBlendAssociation.h (its build failed on `ANIM_INSTANT_BLEND_DELTA`), so its two
  `RemoveWeaponAnims(..., -1000.0f)` stay literals and the note names the define instead.

## Decided

- Left bare: gangwars.cpp's zone and blip colours (CRGBA components, as the earlier passes left colours), the attack
  wave's ferocities 0-5 and the defenders' four weapons; phones.cpp's 8.0f/4.0f blend deltas (numC left them as
  tuning) and the six message slots by index; darkel.cpp's ms conversions and full alpha; replay.h's paddings.
- `#define`s and existing names only, no new includes. Same bytes.

`tools/bare-literals.py --per-file`: pedpath.cpp 12 → 0, pickups.h 10 → 1, phones.cpp 11 → 10; gangwars.cpp 12,
darkel.cpp 11 and replay.h 11 keep their counts (notes).
