# 2026-12-07: the camera snaps forward onto a moving player at 200-300 fps (GTA_FIXES, jit2, #4956)

The user's report (row 45 of #4956: on the 64-bit Linux port, uncapped, the camera "jitters", mostly in the jetpack
and when turning) was still there after #5322 (vsync). jit1 (#5426) found the mouse camera smooth headless, at 140 fps
and uncapped (~3,000 fps), and both are outside the range where this bug is.

**The user's recording.** The maintainer ran a recording build of the user's real session: one line a frame after
`DoRWStuffEndOfFrame` with the clock, the time step, the camera's position and forward vector, CJ's position, the
mouse and the active camera mode. Its last 12 s show a jetpack flight at about 20 m/s, at about 225 fps (median frame
4.4 ms, frames from 3 to 5.5 ms). In camera mode 53 (`MODE_AIMWEAPON`: aiming with a gun on the jet pack) the camera
falls behind CJ by about 0.009 m a frame on frames with a time step of 0.2 or more (4 ms or more). Each time a frame is
shorter, the camera catches up in that frame: 33 snaps of 0.15-0.45 m in 4.5 s. Every snap frame has a time step under
0.2, and the frame before it 0.2 or more. The follow camera (mode 4, 17,461 moving frames) has no such snaps: the user
plays with the mouse, and with it `Using3rdPersonMouseCam()` skips the estimate. That mode's three larger drops are a
gradual pull-in at -45 s and one 0.58 m drop at -20.4 s, a single event (likely camera collision), not periodic.

**Cause.** `CCam::Process` gives the camera a level-and-trend (Holt) estimate of the player's position as its target.
That's the aim camera, and the follow camera with the pad. The estimate is skipped, and the position taken as it is,
when the time step is under 0.2. Its trend is `move / Max(1, timestep)`, which is a time step's move only at 50 fps and
below. Above 50 fps the trend comes out a frame's move, used as a step's, so the estimate lags a moving player more
the higher the rate, until the skip at 250 fps puts it back on the player. Frames hovering around 4 ms, as the user's
do, cross that line all the time. Android's code is the same.

**Measured.** This was a measuring tree of main with jit1's kit (scene hook, scratch logger and input), headless x86-64
Release, null window, renderer and audio, `setarch -R`, bwrap. It used a copy of the user's slot 0 and `gta_sa.set`. CJ
was on the Verdant Meadows strip with a Micro SMG, on the jet pack: up 2 s, then forward with aim held, about 19 m/s, in
mode 53. Sampled from 5 to 11 s. "Uneven" is uncapped with a spin of 4.4 ms ±25% (about 210 fps) or 3.3 ms ±25% (about
265 fps), like the user's frames. A snap is a frame in which the camera-to-CJ distance drops by more than 0.15 m.

Steady flight (no mouse), PC / fix:

| rate | camera to CJ, median (m) | snaps in 6 s | largest snap (m) |
| --- | --- | --- | --- |
| 25 | 4.316 / 4.316 | 0 / 0 | - |
| 60 | 4.422 / 4.316 | 0 / 0 | - |
| 140 | 4.782 / 4.316 | 0 / 0 | - |
| 225 (even frames) | 4.901 / 4.316 | 0 / 0 | - |
| 300 (even frames) | 4.315 / 4.316 | 0 / 0 | - |
| ~210 uneven | 4.592 (4.315-4.964) / 4.316 | **133** / 0 | 0.65 |
| ~265 uneven | 4.315 (4.315-4.731) / 4.316 | **90** / 0 | 0.42 |
| uncapped (~2,800-3,000) | 4.315 / 4.316 | 0 / 0 | - |

With a mouse turn (150 counts/s): PC snaps 0 / 0 / 1 / 4 / 0 / **50** / 2 / 0 at the same rates (the limiter's frames
were less even while turning), and the fix 0 at every rate. The fix's camera-to-CJ distance is 4.333-4.349 m at every
rate. The frame-to-frame second difference of the camera-to-CJ offset is a 0.023 m median, the turn itself; PC's 99th
percentile is 0.49 m at ~210 fps uneven.

On foot at ~210 fps uneven: mouse camera, PC and fix both 0 snaps (the estimate is skipped). Pad camera running: PC
30 snaps (up to 0.18 m), fix 0. Pad camera on the jet pack without aiming: PC 11 snaps, fix 0.

At 50 fps and below (time step 1 or more) neither change does anything: `Max(1, ts)` is `ts`, and `ts < 0.2` is false.
So 25 and 30 fps are PC's to the bit. The 25 fps runs' distances agree to the millimetre; the limiter's frames are not
bit-identical between runs.

**Fix (GTA_FIXES).** The estimate runs at every frame rate, and its trend is a time step's move (`/ Max(0.01, ts)`, the
timer's least step, so a paused frame's 0 doesn't divide). At a steady speed the estimate is then on the player, as at
25 fps, and changes of speed are smoothed the same in real time at every rate.

**Not changed.** Camera collision (`CameraColDetAndReact`, #5433's back-off) and the follow camera's own easing. The one
0.58 m drop in mode 4 of the user's log was not reproduced.

Kit (scratch): `jit2/run.py`, `matrix.sh`, `table.py`, `snaps.py` (the user's log and the headless logs), `sim.py` (the
estimate alone in Python: it predicts the same lags, 0.105 / 0.459 / 0.575 m).
