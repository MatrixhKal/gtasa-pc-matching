# 2026-12-07: an optional mouse smoothing, measured for the default settings (mouseC, #5525)

#5525's reporter: "The mouse *MUST* feel smooth on default settings." #5531 (the slider's finer places) only helps a
user who raises the mouse's DPI and lowers the sensitivity. At the default, each count is still PC's 0.31° (15 pixels
on a 4K screen). The coordinator asked for measured options for Almamu to choose from. mouseC.

**Done.** The harness from 2026-12-07-1851-mousec-mouse-sensitivity-steps.md (a synthetic mouse in the headless
x86-64 port's DirectInput mouse, CJ on foot, the heading logged each frame) gained a lag measure: how far, in time,
the heading is behind a smooth pan at each frame's mouse read. The lag is counted from the frame before the movement
starts, against a continuous count. A spread in `CPad::UpdateMouse` was tried: each read's movement is let out
evenly over W ms of real time (QueryPerformanceCounter) from the read before. It was measured with W = 0 (PC), 4, 8,
16 and 33 ms, at 60, 144 and 240 fps, with 125, 500 and 1000 Hz reports, at the default sensitivity. Then the same
spread, as a settings.ini/registry `MouseSmoothing` (0-50 ms, 0 PC's and the default), was checked at 144 fps.

**Learned.** Heading off a smooth 62.7°/s pan in 4K pixels (RMS / peak to peak), and the lag W adds over PC's, for
an 800 DPI, 1000 Hz mouse at the default sensitivity:

| W | 60 fps | 144 fps | 240 fps |
|---|---|---|---|
| 0 (PC) | 4.8 / 15 | 4.3 / 15 | 4.3 / 15 |
| 8 ms | 4.8 / 15, +0.3 ms | 3.6 / 13, +0.9 ms | 3.3 / 12.5, +2.0 ms |
| 16 ms | 4.5 / 15, +0.8 ms | 1.9 / 7.2, +4.9 ms | 1.7 / 7.5, +6.0 ms |
| 33 ms | 2.8 / 10, +9.0 ms | 1.2 / 7.2, +13.0 ms | - |

- A window does something only when it's longer than a frame. Below that, each frame still gets a whole read's
  counts. At 60 fps only 33 ms helped, for 9 ms of lag.
- At 125 Hz (400 counts a second, 144 fps), 14.5 / 58 px went to 10.5 / 42 with 16 ms and 6.0 / 24 with 33 ms. At
  240 fps, 8 ms gave 7.8 / 33 for +2 ms.
- A slow pan (50 counts a second) at 144 fps went from 4.3 / 15 to 1.9 / 7.6 with 16 ms (+4.9 ms).
- For comparison, #5531's quarter step with 4× the DPI gives 1.4 / 6 px with no added lag.
- Every count still arrives: 8500 sent, 8500.0002 summed from the frames' float movement.

**Decided.** Nothing for Almamu yet. The spread is a draft PR, outside Camera.cpp: `src/Game/Core/Pad.cpp`'s
`SmoothMouseMovement`, which the cameras, mouse steering and flying all read through `GetAmountMouseMoved`. It's off
by default (PC's). Whether to turn it on by default, and at what window, is Almamu's ruling on #5525.

**Later (2026-12-09).** The owner ruled on #5525 on 2026-12-08: a finer default step (option 2), no smoothing by
default. This spread stays opt-in, `MouseSmoothing=0` by default.
