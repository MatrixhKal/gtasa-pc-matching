# 2026-12-05: a burst tyre pulls a car or a bike as much at every frame rate (GTA_FIXES, fpsV, #4956)

Part of #4427 and #4956, item O19 of fpsO's second static audit of src/Game, left open by fpsS (a kick held once every
40 ms only got part of the pull back). The reference for these fixes is 25 fps.

**Measured.** A scratch test block on `scene-hook.patch` (not committed) in the headless i386 Linux port (null
renderer, game data from a retail install). An Admiral (a PCJ-600 for bikes) with CJ warped in is put back at the
start of LS airport's south runway 20 times, each time at 20 m/s straight ahead with the front left (a bike's front)
tyre burst, the stick centred and the throttle holding 20 m/s; 1 s left alone, then 8 s logged: the mean |yaw rate|
(the turn speed, weighted by time), the heading's rate over 200 ms of game time, and the drift off the line and the
heading's change at the end (root mean square over the 20 runs, as they go either way). Every frame is exactly 1000/R
ms of game time (a scratch line in `CTimer::Update`); uncapped is the port's own rate on the real clock (about 3,100-3,200
fps). "PC" is main's code; "fix" is this PR's. The kicks are random, so the 8 s drift scatters: 25 fps gives 4.9-7.4 m
across five sets of 20 runs with the same code.

Car (Admiral), PC | fix:

| rate | mean yaw rate (deg/s) | heading rate over 200 ms | drift in 8 s (rms) | heading change (rms) |
| --- | --- | --- | --- | --- |
| 25 fps | 2.32 \| 2.32 | 1.80 \| 1.83 | 5.1 m \| 7.4 m | 3.5 \| 4.1 deg |
| 30 fps | 1.95 \| 2.36 | 1.44 \| 1.83 | 3.5 m \| 6.3 m | 2.6 \| 4.3 deg |
| 60 fps | 1.01 \| 2.11 | 0.61 \| 1.73 | 1.7 m \| 5.1 m | 1.1 \| 3.6 deg |
| 140 fps | 0.45 \| 1.97 | 0.19 \| 1.62 | 0.6 m \| 4.4 m | 0.3 \| 3.2 deg |
| 300 fps | 0.21 \| 1.92 | 0.06 \| 1.52 | 0.2 m \| 3.9 m | 0.1 \| 2.9 deg |
| uncapped | 0.02 \| 1.87 | 0.005 \| 1.46 | 0.03 m \| 5.4 m | 0.02 \| 3.1 deg |

Bike (PCJ-600), PC | fix:

| rate | mean yaw rate (deg/s) | heading rate over 200 ms | drift in 8 s (rms) | heading change (rms) |
| --- | --- | --- | --- | --- |
| 25 fps | 5.67 \| 5.78 | 3.34 \| 3.38 | 7.4 m \| 12.0 m | 5.2 \| 6.0 deg |
| 30 fps | 5.36 \| 5.38 | 3.12 \| 3.31 | 5.6 m \| 9.5 m | 4.0 \| 6.5 deg |
| 60 fps | 4.00 \| 4.52 | 2.40 \| 3.10 | 5.0 m \| 6.9 m | 3.1 \| 4.6 deg |
| 140 fps | 2.66 \| 4.13 | 1.60 \| 2.69 | 4.5 m \| 8.3 m | 2.6 \| 5.4 deg |
| 300 fps | 1.83 \| 3.88 | 1.13 \| 2.62 | 2.9 m \| 7.6 m | 1.9 \| 5.0 deg |
| uncapped | 0.66 \| 3.90 | 0.42 \| 2.68 | 1.4 m \| 5.2 m | 0.8 \| 3.7 deg |

PC's burst tyre stops pulling the vehicle the higher the frame rate: uncapped, a car on a burst tyre keeps its line as an
undamaged one does. The fix keeps the car's pull at every rate (its mean yaw rate 2.3 at 25 fps to 1.9 uncapped, the
drift within 25 fps's scatter) and most of the bike's (two thirds of its yaw rate, all of its drift).

Cornering with the burst tyre (the Admiral at 12 m/s, the stick at 100 of 128 left, 1.2 s of a steady turn, 10 runs):
PC's turn quickens with the frame rate, 60.1 / 61.0 / 65.5 / 68.6 / 70.0 / 71.1 degrees a second at 25 / 30 / 60 / 140
/ 300 fps / uncapped, its slide 6.8 to 10.3 degrees; fixed it is 58.8-59.7 degrees a second and 6.6-6.8 degrees at every
rate. An undamaged car turns the same at every rate (63.2 / 64.0 / 61.7 / 60.5 at 25 / 60 / 140 / 300) and the fix
doesn't touch it.

**Cause.** `CVehicle::ProcessWheel` (cars) and `ProcessBikeWheel` (bikes) run once a frame for each wheel. Each tyre
stops its share of its contact point's sideways speed (1 over the wheels on the ground, so all of it between them), and
a burst one adds a random kick, up to `fBurstTyreMod` (0.13) of the forward speed (at most 0.3), a bike's
`fBurstBikeTyreMod` (0.05, at most 0.12); then the grip caps the push at `fAdhesiveLimit` times the time step. At 25 fps
the kick moves the vehicle sideways and turns it for a frame's 40 ms, until the next frame's grip stops it. At a higher
rate the grip stops it after a shorter frame, and the cap, a time step's, takes most of it: the kicks are smaller and
last shorter, so they average out. fpsS held the kick for 40 ms of the game clock: the tyres still fought it every
frame, each push capped at a time step's grip, and only part came back (1.4 / 0.8 / 0.5 / 0.05 deg/s at 60 / 140 / 300
/ uncapped; here 1.50 / 0.92 / 0.52 / 0.06).

**The change.** On a vehicle with a burst tyre (`HasBurstTyre`, a car's four wheels or a bike's two), the sideways
share and the kick are per time step, as `BURNOUT_GRIP_SHARE_PER_TIME_STEP` makes them in a burnout: PC's a 25 fps
frame times `BURST_TYRE_SIDE_SHARE_PER_TIME_STEP` (0.5), then times the time step; and the kick is drawn once every
`BURST_TYRE_KICK_FRAME_MS` (40) of the game clock and kept (`BurstTyreKick`, by the vehicle's pool slot and the wheel).
The push and the cap then scale alike with the frame, so the grip lets each kick through as at 25 fps, spread over its
40 ms. Both halves are needed: with the share per time step and a kick drawn every frame, the car's mean yaw rate was
1.36 / 0.85 / 0.58 / 0.29 deg/s at 60 / 140 / 300 / uncapped. At 25 fps a frame is 2.0 of time step and every frame
draws a new kick, so nothing changes.

cl 13 compiles it (`build.py --nonmatching --fixes`). The matching builds don't define `GTA_FIXES`.
