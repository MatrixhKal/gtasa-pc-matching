# 2026-12-07: the aim cameras at high frame rates: the drive-by's mouse turn and the pad's uneven turns (GTA_FIXES, cam1, #4956)

The user asked (2026-12-07) for a full audit of the camera code for frame-rate problems like jit2's snap (#5441). This
entry is the first fix out of it, for the aim cameras (`CCam::Process_AimWeapon`: aiming a gun on foot, on the jet pack,
from a car; `CCam::Process_M16_1stPerson`: the sniper, the M4 and the camera). The whole audit's table (every camera mode
at every rate) is in the results comment on #4956; the cinematic cameras' fix is a separate PR.

**How it was measured.** A measuring tree of main with the scene hook and a scratch block (not committed), jit2's kit
grown to every camera mode: headless x86-64 Release port, null window, renderer and audio, `setarch -R`, bwrap, a copy of
the user's slot 0 and `gta_sa.set`. CJ is put on LS airport's south runway (the sea south of it for the boat and the
swim) and runs, drives, flies or swims a straight line; from 3 s the input is steady or turning, with the mouse (a
1,000 Hz mouse at 150 counts a second, the user's mouse camera) or the pad (right stick at 64 of 128, the pad camera).
The rates are the game's own limit at 25, 60, 140, 225 and 300, uncapped (3,300-5,000 fps headless), and uncapped with a
spin of 4.4 or 3.3 ms ±25% a frame (~215 and ~280 fps with uneven frames, like the user's). Each frame logs the camera's
position and forward vector against its subject (CJ or his vehicle). Over 5-11 s:
- a snap is a frame whose camera-to-subject offset jumps more than 0.15 m, or whose yaw/pitch jumps more than 1°, off a
  local quadratic fit over ±100 ms of real time;
- jitter is the RMS distance from that fit;
- lag is the median camera-to-subject distance and look angle against the 25 fps run's, with the yaw rate when turning.

A runtime switch in the measuring tree put both fixes on and off in one binary.

**1. The drive-by's mouse turn slowed and stopped.** `Process_AimWeapon` takes its mouse branch only on a frame with
mouse counts. Every other frame takes the pad's branch, and for the driver's free aim in a car (a drive-by) that branch
adds the frame's time to `ACQUIRED_FREEAIM_INCAR_IDLE_COUNTER` unless the stick moves or the gun fires. The mouse branch
never resets it. After 5 s (`ACQUIRED_FREEAIM_STATIC_LIM_A`) of such frames the aim is pulled back round to the car's
heading. At 25 fps a mouse moving 150 counts a second gives every frame counts, so this never builds up; at 225 fps a
third of the frames have no counts, and uncapped nearly all. Drive-by (Infernus at 20 m/s, a Micro SMG, the drive-by
camera, mode 55), mouse turning, the camera's yaw rate in degrees a second, PC / fix:

| 25 | 60 | 140 | 225 | ~215 uneven | ~280 uneven | 300 | uncapped |
| --- | --- | --- | --- | --- | --- | --- | --- |
| 47.0 / 47.0 | 47.0 / 47.0 | 47.0 / 47.0 | **26.6** / 47.7 | **35.4** / 47.7 | **13.8** / 47.9 | **11.2** / 45.9 | **0.0** / 46.8 |

PC's jitter in that turn was 0.17° from 225 fps (the aim pulled back between counts), 0.06-0.10° at 25-140; with the fix
0.10-0.14°, the mouse's whole counts (a count is 0.36° here). **Fix:** a frame without counts within the 40 ms of the
game clock the mouse last moved in (`AIM_CAM_MOUSE_FRAME_MS`, PC's 25 fps frame, the form of #5192's and #5209's
40 ms windows) is the mouse's too. At 25 fps each frame starts its own 40 ms, so nothing changes. A mouse slower than
one count a 25 fps frame still reaches the pad's branch on its empty 40 ms, as on PC at 25 fps.

**2. The pad's turn was uneven with uneven frames.** In both functions the stick's turn for the frame (its speed times
the frame's time step) is eased into `BetaSpeed`/`AlphaSpeed` (`Pow(rate, timestep)`), and the camera turns by them, so
each frame's turn is partly the previous frames'. With even frames that's the stick's speed; with a short frame after a
long one the turn comes out wrong. Pad turning, the camera angle's RMS distance from a smooth path, PC / fix:

| camera | 25 | 225 | ~215 uneven | ~280 uneven | uncapped |
| --- | --- | --- | --- | --- | --- |
| aim (SMG, on foot) | 0.003° / 0.002° | 0.002° / 0.001° | **0.029°** / 0.001° | **0.028°** / 0.001° | 0.016° / 0.000° |
| sniper | 0.001° / 0.000° | 0.001° / 0.001° | **0.019°** / 0.000° | **0.016°** / 0.001° | 0.006° / 0.000° |
| drive-by | 0.002° / 0.001° | 0.003° / 0.002° | **0.031°** / 0.001° | **0.026°** / 0.001° | 0.008° / 0.001° |
| jet pack aim | 0.001° / 0.003° | 0.002° / 0.001° | **0.029°** / 0.001° | **0.026°** / 0.001° | 0.011° / 0.001° |

The turn's rate was also 36.6°/s with uneven frames against 35.9 at 25 fps; with the fix 35.9 everywhere. Small (a
snap is 1°), but it's the kind of unevenness the user sees at 200-300 fps. **Fix:** the speeds are a time step's, eased
the same way, and the frame turns by them times its time step. With an exact time step of 2.0 (25 fps) the arithmetic is
PC's (a scale by 2 is exact).

**Snaps.** None in these cameras at any rate, before or after (jit2's #5441 already in main).

**Checked and not changed here.** The mouse camera's turns go by the mouse's counts at every rate. The in-car free aim's
own pull-back (`AIMWEAPON_FREETARGET_SENS` a time step) and the lock-on turn are per time step already. The jet pack and
swimming pad turns that speed up with the frame rate are #5444's (fpsMax's `Max(1, timestep)` in
`Process_FollowPed_SA`, open): with its change in the measuring tree the jet pack's turn is 16.3-16.9°/s at every rate
(PC 16.3 at 25 fps, 35.4 uncapped) and swimming holds behind CJ (PC's camera swung 36°/s uncapped).

Kit (scratch): `cam1/run.py`, `job.sh`, `analyze.py`, `table.py`, `cam1.inc` (the measuring block).
