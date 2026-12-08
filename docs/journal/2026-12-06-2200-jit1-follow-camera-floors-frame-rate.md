# 2026-12-06: the follow cameras' per-frame floors stop the pad's slow turns at high frame rates (GTA_FIXES, jit1, #4956)

The user's report (2026-12-06, 64-bit Linux port, frame limit uncapped): "something in the camera (or on CJ's
movement) makes it jitter a little bit", worse when turning the camera, more obvious in the jetpack, everywhere.

**How it was measured.** A measuring tree of main with the scene hook and a scratch block (not committed): headless
x86-64 Release, null window, renderer and audio, `setarch -R`, bwrap. A copy of the user's slot 0 and `gta_sa.set`
(control method 0, mouse and keyboard; mouse sensitivity 0.0025); CJ put on the Verdant Meadows strip, no peds or
traffic. Each frame logged the real time (QPC), the time step, CJ's position and heading, the camera's matrix, its
`Beta`/`Alpha` and the mouse's counts. Scripts: a straight run, a standing mouse turn, a jetpack flight (2 s up, then
forward) with and without a mouse turn; the mouse a 1,000 Hz mouse at a steady 150 or 300 counts a second (counts by
the real time, whole counts a poll); the pad camera (`m_bUseMouse3rdPerson` off) with the right stick held. Real
rates: the game's own limit at 25/60/140/300, uncapped (2,500-3,500 fps headless), and uncapped with a spin of 1.5-1.8
ms ±50% a frame (470-520 fps, uneven frames). "Off a smooth path" is each frame's distance from a quadratic fit over
±40 ms of real time; a "144 Hz frame" is the newest game frame done by each refresh of an assumed 144 Hz display.

**The mouse camera (the user's) is not stop-start.** Off a smooth path, mouse turn plus jetpack flight:

| | 140 fps | 475 fps, uneven | 2,786 fps |
| --- | --- | --- | --- |
| camera yaw | 0.054° | 0.091° | 0.092° |
| CJ on screen (h / v) | 0.0007° / 0.0003° | 0.0007° / 0.0003° | 0.0011° / 0.0010° |
| CJ's position (y / z) | 1.2 / 0.26 mm | 0.9 / 0.19 mm | 1.6 / 0.30 mm |
| camera to CJ | 0.07 mm | 0.07 mm | 0.64 mm |

The run and the flight without a turn are the same at every rate. The yaw's residue is the mouse's whole counts (one
count turns 0.36° at this sensitivity, the same at every rate); the time step is the real elapsed time (QPC in ns,
#4942's clock carry), and the camera's target is CJ's own position with the mouse camera (no smoothing to toggle).

**The pad camera is.** `Process_FollowPed_SA` and `Process_FollowCar_SA` have two floors written for a frame:
- the turn speed eases toward the stick's by `1 - fDiffBetaRate^timestep` a frame and is zeroed under 0.0001
  (`fPedBetaSpeedMin`, `fCarBetaSpeedMin`, `fCarAlphaSpeedMin`). From rest the first frame's step is that share of the
  stick's speed, smaller the shorter the frame, so it was zeroed again each frame;
- `gAlphaTol`/`gBetaTol` hold the angles when they'd move less than 0.0001 rad in a frame and drop the move: 0.0025 rad/s
  at 25 fps, but at 3,000 fps any turn slower than 0.3 rad/s.

Right stick held (of 128), standing, degrees a second (PC / fix):

| stick | 25 fps | 60 | 140 | 300 | uncapped (~3,300) |
| --- | --- | --- | --- | --- | --- |
| 20 | 3.51 / 3.51 | 3.51 / 3.51 | **0** / 3.51 | **0** / 3.51 | **0** / 3.51 |
| 40 | 57.96 / 57.96 | 57.96 / 58.20 | 58.06 / 58.07 | 58.00 / 57.96 | **0** / 57.95 |
| 80 | 56.15 / 56.15 | 56.15 / 56.15 | 56.15 / 56.15 | 56.15 / 56.15 | 56.15 / 56.15 |

(40 and 80 both reach the speed cap.) At 25 fps the fix gives PC's values to the bit. The mouse camera with the fix:
93.99 deg/s and 0.093° off a smooth path against 93.99 and 0.095 without (the mouse sets the angles directly and its
counts are 0.006 rad and more).

**Fix (GTA_FIXES).** The speed floors test what a 25 fps frame would have left (`(1 - r²)·target + r²·speed`); the angle
holds are `0.0001 · timestep / 2`. Both are PC's at 25 fps.

**What the user sees, then (not fixed here).** Not the game's simulation, which is as smooth uncapped as at 140 in
real time. What's left is the present:
- main presents uncapped play with IMMEDIATE (Vulkan) or interval 0 (GL): it tears. With a mouse turn, the frames that
  get a count move the view 0.36° (about 9 px across 1920 px), and at ~3,000 fps a 144 Hz refresh shows two such tear
  lines at random heights each refresh; in a turn that reads as the picture shaking. zsrv's #5322 (open) presents in
  play with vsync (MAILBOX uncapped), which ends that.
- with MAILBOX each refresh shows the newest frame, whose time is up to a frame before the refresh: at 475 fps with
  uneven frames, CJ's per-refresh step in a flight varies 0.29 of its mean (0.07 at 2,786 fps; 0.33 at 140 fps on 144 Hz,
  where a frame is shown twice four times a second). Small next to the tearing.
- the mouse's whole counts: at a slow turn (150 counts/s, about one a refresh) the view moves 0 or 0.36° or 0.72° a
  refresh, at any frame rate. A port-side sub-count smoothing would add latency; not done.

Kit (scratch): `jit1/run.py`, `ana.py`, `resid.py`, `mana.py`, `matrix.sh` and the hook blocks.
