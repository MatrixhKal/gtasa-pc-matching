# 2026-12-07: the Mouse Sensitivity slider reaches finer steps for a high-DPI mouse (mouseC, #5525)

#5525: the mouse "moves in steps". mouseB measured that every count reaches the camera and turns it by PC's fixed step
(2026-12-07-1736-mouseb-mouse-steps.md). The reporter then said the steps feel uncomfortable on a 4K screen, and
Almamu asked for the mouse not to feel "jumpy" any more. mouseC.

**Done.** Moved smoothly with realistic rates. An x86-64 headless null-renderer port of main, with the scene hook and
a measuring patch (neither committed), loaded fpsF's save with CJ on foot (follow camera, mode 4). The patch made a
synthetic mouse in the port's DirectInput mouse (`dinput_port.cpp`): reports every 1/R s, each carrying the counts a
sensor moved at a steady speed has added since the last one (floor(cps × t)). The counts were 200, 400 and 800 a
second (800, 1600 and 3200 DPI at a quarter of an inch a second), at R = 125, 500 and 1000 Hz. Frame limits were 60,
144, 240 and uncapped (144 and 240 added to the scratch build's list). Each frame logged the counts it read, the
heading (`Cams[ActiveCam].Beta`) and the poll's time. Each frame's turn was compared with an ideal smooth one: the same
speed with infinitely fine counts, at the same poll times. Pixels are at the centre of a 3840-wide screen with FOV 70
across (1080p's are half). With the fix, the sensitivity was set through the menu's own `CheckSliderMovement`.

**Learned.**

- In every logged frame of every run, the turn was exactly the frame's counts × 2.5 × FOV / 80 ×
  `m_fMouseAccelHorzntl`. Nothing in the path clamps, rounds or smooths: no CPad averaging, no per-frame cap, a float
  heading. The roughness is the count's own step, 0.31° (15 px at 4K) at the default 0.0025, plus the mouse's report
  rate.
- The heading's deviation from a smooth pan, in 4K pixels (RMS / peak to peak), for the same 62.7°/s pan:

| mouse | sensitivity | step a count | 60 fps | 144 fps | 240 fps | uncapped |
|---|---|---|---|---|---|---|
| 800 DPI, 1000 Hz | 0.0025 (default) | 0.31° | 4.2 / 15.0 | 4.3 / 15.0 | 4.3 / 15.0 | 4.3 / 15.1 |
| 1600 DPI, 1000 Hz | 0.00125 (3 places down) | 0.16° | 2.4 / 7.5 | 2.2 / 8.3 | 2.0 / 5.1 | - |
| 3200 DPI, 1000 Hz | 0.000625 (6 places down) | 0.078° | 1.65 / 5.0 | 1.4 / 5.8 | 1.2 / 5.0 | 1.4 / 6.3 |
| 12800 DPI, 1000 Hz | 0.00015625 (12 places down) | 0.020° | - | 0.9 / 3.8 | - | - |
| 800 DPI, 125 Hz | 0.0025 | 0.31° | 8.1 / 30 | 8.2 / 36 | 8.0 / 35 | 8.1 / 36 |
| 3200 DPI, 125 Hz | 0.000625 | 0.078° | 6.9 / 26 | 7.0 / 26 | 7.0 / 25 | 7.0 / 27 |

  The frame rate changes nothing. At 1000 and 500 Hz the deviation is about one count's step, so a smaller step is
  smoother in proportion. At 125 Hz the reports come in bunches against the frames: at 144 fps, 13% of frames get
  none, and at 240 fps, 48% do. That costs about 7 px RMS whatever the step. Only smoothing could hide it, and
  smoothing would delay the aim, so it's left alone.
- PC's slider couldn't make a smaller step at the same turn per inch. It went down in 15 equal steps of 0.000333 to
  0.0003125, an eighth of the default, so it had no half (0.00125) or quarter (0.000625) of the default.

**Decided.** The slider's 16 places are now 2^(1/3) apart (`Frontend.cpp`'s `CheckSliderMovement` and
`MouseAccelSliderPosition`, `Frontend.h`), from PC's highest (0.005) down to a sixteenth of the default (0.00015625).
Three places down halve the speed, so a mouse at 2, 4, 8 or 16 times the DPI keeps the default's turn per inch in
finer steps. The default (0.0025, now 13 bars on the slider, PC's 8), PC's highest, the camera code and gta_sa.set
(still 2900 bytes, the speed as PC's float) are unchanged. A speed between two places (PC's own steps) stays as it is
until the slider is moved, then goes to the next place. `Camera.cpp` is untouched. docs/linux-port.md's Mouse
paragraph has the new range. Mouse steering and flying aren't scaled by this slider (PC's), so a higher DPI makes them
quicker.
