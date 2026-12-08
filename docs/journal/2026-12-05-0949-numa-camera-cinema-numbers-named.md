# 2026-12-05: (numA) the cinema cameras' numbers named (#4452)

The cinema cameras' shot limits, after #5242 took the look controls. IsItTimeForNewcam ends a shot and
TryToStartNewCamMode sets one up. Both test the same distances for each fixed shot, and Android names them only for the
heli shots.

## Done

- Existing names (Android's): IsItTimeForNewcam's MOVIECAM15 to 19 tests now use `HELI_CAM_MAX_DIST_AWAY_*` and
  `HELI_CAM_DIST_TOO_CLOSE_*` (44/3, 50/3, 50/2, 57/1, 36/2), which TryToStartNewCamMode already reads for the same
  shots. Android writes literals there; the values and their meaning are the same.
- Invented after them (`// real name unknown`), for the fixed shots MOVIECAM1, 2, 3 and 5:
  - `MOVIECAMn_DIST_AWAY`: how far ahead along the player's speed the camera is put;
  - `MOVIECAMn_MAX_DIST_AWAY` and `MOVIECAMn_DIST_TOO_CLOSE`: how far (or how close) the player may get before the
    shot ends. MOVIECAM1's and 2's are tested in both functions.
- Also invented:
  - `MOVIECAM_GROUND_PROBE_HEIGHT` (5): the ground and roof searches over and under a fixed shot's place;
  - `MOVIECAM_NEAR_CLIP` (0.15): the near clip five of the shots set;
  - `LAMPPOST_MIN_UP_Z` (0.9): the up.z over which a found object counts as a standing lamp post, in the arrest, cam
    man and birdy cameras' searches;
  - `NUM_BIRDY_CAM_SCAN_RESULTS` (128): the birdy cam's four search lists. FindObjectsInRange gets `- 1`, which folds to
    the same 127;
  - `HAND_SHAKER_TUNED_FRAME_MS` (33.333333): the 30 fps frame the hand shakers' twitch rates are given for, in both
    GTA_FIXES branches (same value and meaning).

## Decided

- The shots' side offsets and heights over the ground stay as numbers: there's one per shot, with no meaning beyond
  that shot. The same goes for each shot's minimum time (`TimeWhenStarted + 5000` and so on), which num4 also left.
- MOVIECAM2's `Diff.Magnitude() < 2.0f` near-clip block isn't the too-close test, though it reads the same 2, so it
  keeps the number.
- `camId -= 20u` keeps its unsigned literal. `- MOVIECAM20` would need a cast to keep the unsigned subtraction the
  comment describes.
- HELI_CAM_* are Android's `static const int`. Comparing a float with one folds to the same constant, so the bytes
  don't change.
- `#define`s only, no new includes. Same bytes.

`tools/bare-literals.py --per-file`: Camera.cpp 1002 → 958 counted literals (main after #5242).
