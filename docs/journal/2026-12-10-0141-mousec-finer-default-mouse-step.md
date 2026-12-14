# 2026-12-10: a finer default mouse step, and the slider still reaches PC's (mouseC, #5525)

#5525: the mouse camera moves in steps. #5531 gave the Mouse Sensitivity slider 16 places 2^(1/3) apart. The
reporter said the mouse must feel smooth at the default settings. On 2026-12-08 the owner chose a finer default step
of about 0.08° a count. Camera.cpp's per-count formula stays, the slider must still reach PC's 0.31° and above, there's
no smoothing by default, and a gta_sa.set keeps its own speed. mouseC.

**Done.**
- `MOUSE_ACCEL_DEFAULT` (`Frontend.h`) goes from PC's 0.0025 to 0.000625, a quarter: 0.078° a count on foot, 3.75 px
  at 4K.
- #5531's slider already covers the ruling's range, so it isn't re-laid. Its places run from MAX_HORIZ_MOUSE_ACCEL / 32
  (0.02° a count) up to PC's highest (0.005, 0.63°). The new default is place 6 (7 bars), PC's default place 12 (13
  bars), six places (two halvings) apart.
- The comments at the slider and docs/linux-port.md's Mouse paragraph say so.
- Measured with the #5531 harness: the headless x86-64 port with a synthetic mouse in its DirectInput mouse, the
  scene hook and fpsF's save, CJ on foot. Each run moved the hand at a quarter of an inch a second, with 1000 Hz
  reports.
  - A user folder with no gta_sa.set got the new default.
  - A gta_sa.set holding PC's 0.0025 kept it: the speed was logged each frame.

**Learned.** How far the camera is from a smooth pan, in 4K pixels (RMS / peak to peak), for the same hand movement:

| mouse | turn per inch, PC's default → the new one | 60 fps | 144 fps | 240 fps |
|---|---|---|---|---|
| 800 DPI | 251° → 63° (1.4 → 5.7 in a turn) | 4.3 / 15 → 1.1 / 3.8 | 4.3 / 15 → 1.1 / 3.8 | 4.4 / 15 → 1.1 / 3.8 |
| 1600 DPI | 501° → 125° (0.7 → 2.9 in) | 4.3 / 15 → 1.2 / 3.8 | 4.4 / 17 → 1.1 / 4.2 | 4.2 / 15 → 1.0 / 3.8 |
| 3200 DPI | 1003° → 251° (0.36 → 1.4 in) | 4.7 / 20 → 1.5 / 5.0 | 5.4 / 23 → 1.4 / 5.9 | 4.8 / 15 → 1.2 / 5.0 |

- Every frame still turned by exactly its counts times the step.
- The default now turns a quarter as far for the same hand movement, so the steps are a quarter as large.
- How a gta_sa.set is told apart, from `CMenuManager::LoadSettings`:
  - With no file, the menu's constructor's `SetDefaultPreferences` gives the default.
  - A file with PC's header, version, three check bytes and saved values (#5527) keeps its own float.
  - A damaged file, and the controls screen's Restore Defaults, go through `SetDefaultPreferences` and so get the new
    default.

**Decided.**
- A player who wants the smoother default from an existing gta_sa.set has two ways: move the slider six places down
  from PC's default, or use Controller Setup's Restore Defaults (which also resets the key bindings and that screen's
  other options).
- #5535's smoothing stays opt-in.
- ZantetsukenGT's separate global/aiming/sniper sensitivities (#5525) are left for the owner.
