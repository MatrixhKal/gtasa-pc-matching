# 2026-12-05: (numA) the camera's shakes, fades and wide screen numbers named (#4452)

The third Camera.cpp pass, after #5242 (the look controls) and #5248 (the cinema cameras). It covers the shakes
(CamShake, CamShakeNoPos and CCamera::Process's shake), the screen and music fades, and the wide screen's bars.

## Done

All invented (`// real name unknown`): Android writes every one as a literal. They're `#define`s in one block ahead of
CamShakeNoPos, their first user.

- `CAM_SHAKE_DECAY_PER_MS` (0.001) and `CAM_SHAKE_MAX_FORCE` (2): what's left of a shake, which a new one has to beat.
- `CAM_SHAKE_SHOWN_DECAY_PER_MS` (0.00028): the slower run-down of the force CCamera::Process moves the camera by.
- `CAM_SHAKE_MAX_DIST` (100): a shake at a place fades out with distance up to this. DistanceFactor's double `0.01`
  is 1 / it and stays written out.
- `CAM_SHAKE_BLUR_ALPHA_MIN` and `CAM_SHAKE_BLUR_ALPHA_MAX` (25 and 150): the shake's motion blur alpha.
- `SCREEN_FADE_DARK` (255): m_fFloatingFade when fully faded out (DARK_SCREEN). It's used in ProcessFade and
  GetScreenFadeStatus.
- `MUSIC_FADE_TIME_SHARE`, `MUSIC_FADE_MIN_TIME` and `MUSIC_FADE_OUT_LEAD_TIME` (0.3, 0.3 and 0.1): Fade's music and
  sound fade.
- `WIDESCREEN_REDUCTION_PERCENT` (30), `WIDESCREEN_TOP_RAISE` and `WIDESCREEN_BOTTOM_RAISE` (22 and 14 HUD lines):
  the bars' share of the screen and GetScreenRect's raise of the picture between them.

## Decided

- `blur_delta * 255.0f` is the blur alpha's full scale, not the fade's, so it stays a number.
- These stay as num4 left them:
  - the 1st-person upside-down blur colours;
  - DrawBordersForWideScreen's 5-pixel overlap (its comment says what it is);
  - the shake's nibbles centred on 7.
- `CurrentShakeForce *= 0.1f`, CamShake's `0.35f` and the wide screen's `FOV * 0.3f` stay numbers: each is used once,
  and nothing shows the 0.3 is the 30 percent.
- `#define`s only, no new includes. Same bytes.

`tools/bare-literals.py --per-file`: Camera.cpp 1002 → 981 counted literals (main after #5242, without #5248).
