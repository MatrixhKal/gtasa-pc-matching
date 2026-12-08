# 2026-12-05: a car or a bike scraping along a wall slows as fast at every frame rate (GTA_FIXES, fpsAC, #4956)

Part of #4956. fpsAB found it while checking the scrape sounds (X21, comment 7436768461): a car coasting along a wall
loses speed faster the higher the frame rate. The reference for these fixes is 25 fps.

**How it was measured.** A measuring tree of main with the scene hook and fpsAB's scrape test (scratch, not committed):
headless i386 with the null renderer and null audio, address randomisation off, every frame exactly 1000/R ms of game
time ("uncapped" is the real clock). A runtime switch put the fix on and off in one binary. The vehicle is put 0.15 m
off the long wall at LS airport (x 1351.5, by y -2458), CJ driving, moving along the wall at 15 m/s and pointing 4 or 10
degrees into it, then left for 2 s, coasting (no throttle) or at full throttle. Two runs of each. Counters in the
building branch of `CPhysical::ProcessCollisionSectorList` added up the wall's hits and the speed its friction took.

| test (speed after 2 s) | 25 fps | 30 | 60 | 140 | 300 | uncapped |
| --- | --- | --- | --- | --- | --- | --- |
| Admiral, coasting, 4 degrees: PC | 8.21 m/s | 8.01 | 7.35 | 6.08 | 5.51 | 7.10 |
| fix | 8.21 | 8.16 | 8.19 | 8.21 | 8.23 | 8.60 |
| Admiral, coasting, 10 degrees: PC | 7.45 | 7.43 | 6.72 | 5.95 | 5.66 | - |
| fix | 7.45 | 7.57 | 7.61 | 7.57 | 7.61 | - |
| Admiral, full throttle, 4 degrees: PC | 22.77 | 22.63 | 22.04 | 20.78 | 20.14 | 19.83 |
| fix | 22.77 | 22.85 | 22.76 | 22.69 | 22.73 | 22.64 |
| NRG-500, coasting, 4 degrees: PC | 7.99 | 7.88 | 6.21 | 3.59 | 3.46 | 3.62 |
| fix | 7.99 | 7.89 | 7.55 | 7.26 | 7.22 | 7.40 |
| NRG-500, coasting, 10 degrees: PC | 6.36 | 5.92 | 4.01 | 3.42 | 3.38 | - |
| fix | 6.36 | 6.15 | 5.72 | 5.33 | 5.17 | - |
| Admiral hitting the wall at 30 degrees at 20 m/s (5 starting points): PC | 8.15 | 8.50 | 7.57 | 6.66 | 6.45 | - |
| fix | 8.14 | 8.58 | 8.20 | 7.97 | 7.97 | - |
| Admiral away from the wall (4 m off it), coasting | 9.01 | 8.99 | 9.02 | 9.01 | 9.02 | - |

Away from the wall the car slows the same at every rate, with or without the fix. Against it, on PC, the wall's friction
took 0.70 / 1.50 / 2.92 / 3.92 m/s off the Admiral in the first 1.5 s at 25 / 60 / 140 / 300 fps, always at its cap.

**Cause.** The car points a little into the wall. Each frame `CPhysical::ApplyCollisionAlt` bounces its body off the
wall, and `CVehicle::ProcessWheel` then stops the whole of each tyre's share of its sideways speed, under a grip cap
that is far above that speed. So the tyres turn the car's speed back along its heading, into the wall, every frame, and
the next frame's collision hits the wall again. The hit isn't much softer when frames are shorter: about 0.10 m/s a
frame summed over the contact points at 25 fps, 0.06 at 300, so it comes twelve times as often for little more than half
its size. The friction in the building branch of `ProcessCollisionSectorList` is a share of each hit (its cap is the
surface's adhesion over the contact points, times 150 times the hit's impulse over the mass), so it grows with the frame
rate. The car's heading into the wall doesn't settle at a smaller angle at high rates either (0.47 degrees at 25 fps,
0.31 at 300), because the friction itself, at the side of the car, turns the nose into the wall. A bike does the same in
`CVehicle::ProcessBikeWheel`.

Putting the wall's friction per time step instead (its cap times half the time step) overcorrected: 8.94 m/s at 300 fps
against 8.20 at 25, because the hits' turn and the tyres' stop are still per frame. Taking the tyres' sideways share per
time step in every frame, everywhere, made the scrape the same at every rate (8.16-8.22 m/s), but it would change all
cornering at high rates. So the change is limited to vehicles against a wall.

**The change.** Under `#if defined(GTA_FIXES)`, `CAutomobile::ProcessControl` and `CBike::ProcessControl` note the game
time of the last frame the body was against a wall or anything fixed (`bHasHitWall`, set in `ProcessEntityCollision`),
by pool slot, before `CPhysical::ProcessControl` clears it. While that was within `WALL_CONTACT_FRAME_MS` (40, PC's 25
fps frame), `ProcessWheel` and `ProcessBikeWheel` stop `WALL_GRIP_SIDE_SHARE_PER_TIME_STEP` (0.5) times the time step of
the sideways speed, at most all of it, as the burnout and burst tyre fixes do. The window is needed because at high
rates the body touches and leaves the wall from frame to frame: with only the last frame's flag the throttle test still
lost 1.1 m/s more at 300 fps than at 25. The time step is `GetTimeStep()`: the wheels run in `ProcessControl`, outside
the collision's steps. Burst tyres keep their own share.

At 25 fps nothing changes: the result lines were identical with and without the change in the 20 pairs of 25 fps
processes (40 runs) but one run, with the change, which a rerun (twice with and twice without the change) gave as PC's
each time: run-to-run noise.

**Head-on hits** (not changed): the Admiral sent into the wall head-on from about 4 m at 10, 20 and 30 m/s, 3 starting
points, 2 runs each, on main (with #4956's earlier fixes). The health lost is the same at every rate, within 2%:
55.8-56.3 at 10 m/s, 127.3-128.4 at 20 and 196.4-200.2 at 30. The rebound speed is small and has no trend with the rate:
1.5-2.0 m/s at 10 m/s, 0.1-0.4 at 20 and 0.3-0.4 at 30. Nothing there to fix.

**Left as it was.**
- The 30 degree hit still loses 0.2 m/s more at 140 and 300 fps than at 25 (8.0 against 8.1-8.6 m/s): the hit itself, in
  its first frames, isn't changed.
- The NRG-500 at 10 degrees is only partly fixed: 5.2 m/s at 300 fps against 6.4 at 25 (PC 3.4). At 4 degrees it's
  7.2-8.0. The difference is all in the first 0.5 s, the hit and the bike turning parallel to the wall: the wall's
  friction took 2.98 m/s in it at 25 fps, 4.19 at 300 with the change and 6.46 on PC, and almost nothing after it at
  either rate. Like the 30 degree hit, that's the hit's own frames.
- Uncapped, the real clock's frames vary in length and the car touches the wall only part of the time, so its numbers
  are less exact.

Gates: build.py `matches`; try-func --all 0 failed; `--nonmatching --fixes` and `--nonmatching --link-only` link;
check-relocation; count-windows --check; securom --check-tool.
