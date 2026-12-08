# 2026-12-07: the mouse's "steps" are PC's turn per count; no counts lost (mouseB, #5525)

#5525 (Linux x86-64, sdl2-compat over SDL 3 on Wayland, per #5338's log): "the mouse moves in distinct, discrete,
low-resolution steps, which makes aiming difficult", with a video. mouseB.

**Done.** The video (1280x720, 30 fps; aiming an SMG in a warehouse) was measured frame by frame: the background's
shift between frames, by a brute-force match. Then an x86-64 port (null renderer, SDL2 window on a private Xvfb, X11
backend) of main with the scene hook and a frame log (neither committed) loaded fpsF's save, CJ on foot with the mouse's
follow camera, and XTest gave it relative motion: 60 counts at 10 a second, -120 at 40, 60 at 10. Frame limits 30, 60,
140, 300 and uncapped. The heading (`Cams[ActiveCam].Beta`), the mouse's `m_AmountMoved` and the time step were logged
each frame. SDL's Wayland path was measured apart, with a small SDL2 program reading `SDL_GetRelativeMouseState` once a
frame as `PortWindowGetMouseState` does: sway 1.12 nested (wlroots' X11 backend, for a keyboard and focus), the pointer
locked (`zwp_locked_pointer_v1`), counts from a wlr virtual pointer as `zwp_relative_pointer_v1` motion, also in
fractions (0.25 and 0.3 an event).

**Learned.**

| frame limit | counts in (slow, medium, slow) | counts the game read | turn per count | slow phase's frames without a count |
|---|---|---|---|---|
| 30 | 60, -120, 60 | 60, -120, 60 | 0.0054688 rad | 67% |
| 60 | the same | the same | the same | 83% |
| 140 | the same | the same | the same | 93% |
| 300 | the same | the same | the same | 97% |
| uncapped (~1000 fps) | the same | the same | the same | 99% |

- Every count reaches the game at every rate, and each turns the camera by the same step: one count a frame or none
  in the slow phases, 100 ms apart at every limit (uncapped, a few frame stalls of the loaded machine put two counts
  in one frame). The step is PC's: 2.5 × FOV / 80 × `m_fMouseAccelHorzntl` (0.0055 rad, 0.31°, at FOV 70 and the
  default 0.0025), 1.6 times that vertically. A higher frame rate only puts more frames without a count between the
  steps; the steps and their timing are the same as at 30 fps.
- SDL on Wayland: every count of the locked pointer's relative motion came through at 30, 300 and uncapped, and the
  fractions summed exactly (240 × 0.25 = 60, 180 × 0.3 = 54): sdl2-compat sets SDL 3's `SDL_MOUSE_INTEGER_MODE`, which
  keeps a count's fraction until it makes a whole one, and its `SDL_GetRelativeMouseState` truncates only that whole
  sum. SDL 3 takes the compositor's unaccelerated motion (`dx_unaccel`), the mouse's own counts, as DirectInput gives
  them on Windows.
- The video's steps are single counts: the background moves 0 or about 4.6 pixels a frame across (multiples of it
  in faster moves) and about 7 up and down, the turn of one count at about the default sensitivity, with still frames
  between.

**Decided.** No code change: nothing in the port's input path loses or rounds counts, and the camera's turn per count
is PC's and frame-rate independent (`Camera.cpp`'s `Process_FollowPedWithMouse` and `Process_AimWeapon`). Spreading a
count's turn over frames would only add delay to the aim. The finer steps are the menu's Mouse Sensitivity (down to an
eighth of the default) with the mouse's DPI raised to match. docs/linux-port.md's Mouse paragraph says so.
