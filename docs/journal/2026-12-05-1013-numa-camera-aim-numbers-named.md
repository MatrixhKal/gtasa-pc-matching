# 2026-12-05: (numA) the aiming and two-player cameras' numbers named, and Camera.cpp's int note (#4452)

The fourth Camera.cpp pass, after #5242 (the look controls), #5248 (the cinema cameras) and #5252 (shakes, fades and
the wide screen).

## Done

- AIMWEAPON_SETTINGS's columns, named as Process_AimWeapon reads them. They're invented (`// real name unknown`):
  Android indexes the table with literals. Its rows already have the DWARF's AIMWEAPON_ONFOOT ... AIMWEAPON_MELEE.
  - `AIMWEAPON_SET_DIST`: the camera's distance;
  - `AIMWEAPON_SET_DIST_LEVEL_ADD`: added to it times the cosine of the pitch;
  - `AIMWEAPON_SET_ALPHA_UP_MULT`: the pitch's multiplier in that cosine when looking up;
  - `AIMWEAPON_SET_ALPHA`: the starting pitch and a target's offset;
  - `AIMWEAPON_SET_TARGET_Z`: the look-at height;
  - `AIMWEAPON_SET_ALPHA_UP_MAX` and `AIMWEAPON_SET_ALPHA_DOWN_MAX`: the pitch limits;
  - `AIMWEAPON_NUM_SETTINGS` (7): the table's width.
- The two-player camera's search for a clear view, invented after the existing TWOPLAYER_* tweaks:
  - `TWOPLAYER_CAM_NUM_TRIES` (21, three uses), which num4's comment explained;
  - `TWOPLAYER_CAM_TRY_STEP` (0.15 rad, six uses);
  - `TWOPLAYER_CAM_TURN_MIN` (0.01, six uses).
- An int note under num1's float note at the top of Camera.cpp, as num6 added to 13 other files. It lists the ints left
  as Android's literals: the fade thresholds, motion blur colours, each cinema shot's time, the transitions, the hand
  shakers' twitch rates, the attach look directions, the arrest list's places, VecTrunc's 4, the sound distances' 12th
  frame, the focus help's 60 s and 6 prints, and the big message's 5 s. It also says many counted floats are the first
  values of named statics, which are named in place.

## Decided

- AIMWEAPON_SETTINGS's row count stays 4: the rows' enum is the DWARF's and has no count. One more enumerator would
  also be one more symbol in this count-fragile unit.
- `#define`s only, no new includes. Same bytes.

`tools/bare-literals.py --per-file`: Camera.cpp 958 → 936 counted literals (main after #5248, without #5252, which
touches other lines).
