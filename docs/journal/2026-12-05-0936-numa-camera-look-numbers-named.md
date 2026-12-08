# 2026-12-05: (numA) the camera's look controls' numbers named (#4452)

Camera.cpp still had the most counted literals after num4's #5003, which took its integers and left the floats to the
file's tuning comment (#4974-#4978). This takes the floats that carry one meaning across the look controls: the
first-person, sniper, aiming and follow cameras' stick, mouse and zoom code, and CamControl's zoom smoothing.

## Done

All invented (`// real name unknown`): Android writes each of them as a literal. `#define`s at the top of Camera.cpp,
under the file's tuning comment, ahead of their first use.

- `CAM_LOOK_RATE_FOV` (80): every look rate is scaled by `FOV / 80`, so a zoomed-in view turns slower; 28 uses,
  GTA_FIXES' SilentPatch mouse fix included (same value and meaning). The `FOV * 0.0125f` forms (1 / 80) stay written
  out, as PC's bytes need them, and the comment says so.
- `CAM_LOOK_STICK_X_SQ_SCALE` and `CAM_LOOK_STICK_Y_SQ_SCALE` (1 / 100² and 1 / 150²): the squared look stick's scale,
  three uses each.
- `CAM_ZOOM_RATE_SCALE` (10000) and `SNIPER_ZOOM_KEY_RATE` (255): the zoom keys' and mouse wheel's step is
  `(10000 + rate) / 10000` of the FOV, beside the existing `M16_1STPERSON_MOUSEWHEEL_ZOOM_RATE`.
- `SNIPER_MIN_FOV` (15) and `CAMERA_MIN_FOV` (3): the narrowest the sniper rifle and the photo camera zoom (the widest
  is the existing `DEFAULT_FOV`).
- `CAM_ZOOM_SMOOTH_RATE` (0.12): how fast CamControl's smoothed car and ped zoom distances follow their targets, twelve
  uses.

## Decided

- The look rates' fourteenths (`0.8f / 14.0f`, `5.0f / 70.0f`, and the folded 0.0571428575f, 0.0714285746f,
  0.042857144f) and the mouse multipliers (-3/4, -2.5/4, -3/3, -2.5/2.5, -2/2 by camera) differ per camera, so they
  stay numbers; the comment over the names says what the folded ones are.
- The sniper's motion blur colours stay as num4 left them; `15.0f - MIN(15.0f, FOV)` in the M16 camera's near clip is
  left too (it reads the same 15, but nothing says it's meant as the sniper's limit).
- `#define`s only, no new includes: the names cost no symbols, so the count windows don't move. Same bytes.

`tools/bare-literals.py --per-file`: Camera.cpp 1071 → 1002 counted literals.
