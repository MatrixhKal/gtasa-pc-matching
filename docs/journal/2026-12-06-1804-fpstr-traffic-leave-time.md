# 2026-12-06: on-rails traffic goes haywire at high frame rates on a long-played save (GTA_FIXES, fpsTr, #4956)

Part of #4956, after the reporter's note on #5401: "When I switch the limiter off, the traffic goes haywire" (x86-64,
clang Release, `GTA_FIXES`). fps7 (item 42) had measured traffic up to 300 fps and found it the same; fpsDiff and fpsMis
up to 140. The reference for these fixes is 25 fps.

**How it was measured.** A measuring tree of main with the scene hook and a scratch logger (not committed): headless
**x86-64** Release (`-O3`, clang 21 from the nix shell), null renderer, null audio, `setarch -R`, every frame exactly
1000/R ms of game time ("uncapped" is the real clock: 410-1,000 fps here, the reporter's range). fpsF's "Los Sepulcros"
save loaded, noon, CJ kept healthy and unwanted. Four scenes of 180 s of game time each: LS downtown (stand 60 s at
1300,-1400, then carried 6 m above the streets towards 1700,-1600 at 4 m/s), SF (-1990,900 to -1800,400), LV's Strip
(2040,1100 to 2040,1700) and a junction with lights (1700,-1600, standing). Every 100 ms each random car with a driver
within 100 m was logged (status, mission, temp action, speeds, distance to its lane's line between its two links,
whether it should stop for a light), and every frame its jumps (a move more than 1 m plus three frames' travel),
spins, flips, AI-against-AI collisions (`SetDamagedPieceRecord`, one per pair in 2 s), switches to physics and removals.
A runtime switch put the fix on and off in one binary.

**Measured**, the four scenes' mean per rate (PC / fix):

| rate | on rails | AI-AI collisions a minute | mean lane error | jumps a minute | to physics a minute | reversing |
| --- | --- | --- | --- | --- | --- | --- |
| 30 | 82% / 81% | 2.4 / 1.5 | 2.5 / 2.9 m | 0.3 / 0.2 | 3.6 / 2.6 | 0.0% / 0.1% |
| 60 | 82% / 81% | 1.4 / 1.8 | 2.6 / 3.0 | 0.3 / 0.2 | 2.1 / 3.2 | 0.1% / 0.1% |
| 144 | 75% / 83% | 2.9 / 2.6 | 3.5 / 2.6 | 0.8 / 0.8 | 3.4 / 3.7 | 0.2% / 0.1% |
| 240 | 69% / 79% | 5.4 / 2.2 | 4.1 / 3.0 | 10.2 / 0.8 | 7.7 / 3.0 | 1.3% / 0.1% |
| 500 | 44% / 78% | 12.0 / 2.2 | 8.1 / 3.1 | 68.5 / 0.3 | 16.0 / 2.9 | 1.0% / 0.0% |
| 1000 | 34% / 84% | 13.7 / 1.7 | 9.4 / 2.4 | 108 / 0.8 | 16.2 / 3.0 | 2.0% / 0.1% |
| 2000 | 39% / 87% | 14.6 / 2.2 | 8.7 / 2.0 | 147 / 2.2 | 16.6 / 3.7 | 2.5% / 0.0% |
| uncapped | 53% / 76% | 10.4 / 2.3 | 6.2 / 3.2 | 82 / 1.3 | 16.0 / 3.0 | 1.2% / 0.0% |

Under PC's code, from about 240 fps: cars jump 15-30 m in a frame, often into another car; both are switched to physics
and many stay locked into each other for the rest of the run (physics cars' contacts with each other at the junction:
68 in 60 s at 30 fps, 28 million at 1000); the temp actions `TEMPACT_HEADON_COLLISION` and `TEMPACT_REVERSE`
fill up; some cars race through a link a frame. In one 2000 fps run CJ, standing on the pavement, was killed at the junction among spinning cars. With the fix
every column is 30 fps's at every rate. Cars' speeds against their cruise speed, stops at lights (red-light runs 1-5%
at every rate, PC or fix) and stuck-car removals show no trend.

**Cause.** An on-rails car (`STATUS_SIMPLE`, most traffic) is put on its link's curve at `Interp = (Now -
TimeToLeaveLink) / TimeToGetToNextLink`. `CAutoPilot::ModifySpeed`, called every frame its speed changes, keeps
`Interp` by working `TimeToLeaveLink` out again as `Now - Interp * TimeToGetToNextLink`, a float: PC's x87 runs in
single precision (RenderWare's `_rwProcessorInitialize`), the ports' SSE too. The game clock is saved, and past 2^24 ms
(4.7 hours) a float holds it only to 2, 4, then 8 ms (this save: 27.6 hours, 8 ms). So:
- each frame the speed changes the car moves up to 4 ms of its link back or on. At 25 fps a frame moves it 40 ms; at
  500 fps 2 ms, so cars shake back and forth (on-rails cars stepping backwards in a frame, the junction in 60 s: 27 at
  30 fps, 3,266 at 240, 6,333 at 500);
- a car that has only just entered its link (within a frame of it, so within a millisecond or two at high rates) gets a
  leave time **past the clock** (in 60 s at the junction: 0 of 9,386 calls at 30 fps, 3 at 240, 4,710 of 84,530 at
  500). `Now - TimeToLeaveLink` is unsigned, so `Interp` is then about 2^32 ms over the link's time: `UpdateCarOnRails`
  puts the car far off its curve (the jumps), and the next `ModifySpeed` takes that `Interp` back off the clock, which
  puts the leave time millions of ms back and has `PickNextNodeAccordingStrategy` take a link every frame.
`GenerateOneRandomCar`'s `TimeToLeaveLink = Now - Fraction * TimeToGetToNextLink` is the same float, so a new car can
start past the clock too; at 30 fps the clock passes it by the next frame, at high rates the car is off its curve for
several frames. The ports' `ClFtol` note ("an Interp far out of 0-1 ... 3.8e9 and -8.1e9 were seen") was this.

**Fix (GTA_FIXES).** In #5204's block of `ModifySpeed`: on the frames between its 40 ms truncations the car's share of
the link, `Interp * TimeToGetToNextLink` (a few thousand ms at most, exact in a float), is rounded and taken off the
clock in whole milliseconds; the truncation frames keep PC's line, so 25 fps (every frame one) is unchanged. After it,
and after `GenerateOneRandomCar`'s, a leave time past the clock is the clock. At 25 fps it never was in 38,000 calls,
so 25 fps doesn't change.

Tried in the measuring tree:
- only `Interp`'s difference made signed (three places): the jumps go, but the shaking stays (21,161 backward steps in
  60 s at 1000 fps against 25 at 30) and a few cars still crash;
- the whole leave time in double on every frame: everything clean, but 25 fps's float rounding changes (and on the
  Windows fixes build the x87 stays in single precision, so double alone wouldn't do it there);
- this form: no leave time past the clock at any rate; backward steps once a 40 ms truncation, as at 25 fps.

**Left.** The truncation frames' float rounding still moves a car up to 4 ms once every 40 ms, as at 25 fps (at 1000
fps: 43 mm backward steps, 25 a second over ten cars). At 2000 fps the millisecond clock moves every other frame, so
on-rails cars move every other frame (and `#5204`'s whole-millisecond rounding gives 6 mm backward steps). Both small.

Kit (zsrv's scratch): `fpsTr/kit` (`run.sh`, `matrix.sh`, `analyze.py`, `measuring-tree.diff`).
