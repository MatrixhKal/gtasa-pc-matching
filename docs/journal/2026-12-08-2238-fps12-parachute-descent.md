# 2026-12-08: the parachute's descent at high frame rates, and the audit's script rows (fps12, #4956)

Part of #4956: the items fpsAud's audit left (https://github.com/Almamu/sa_modern/issues/4956#issuecomment-7532568330).

**Done.**
- **Row 6, the parachute** (the user's decision: fix it like #5453). `SET_CHAR_VELOCITY` (script11.cpp) now takes the
  rest of 25 fps's frame of gravity off the speed it sets when the frame is shorter than 25 fps's, so a speed a script
  sets comes out as at 25 fps at every rate.
- **Row 23, "Catalyst"**: Almamu/sa_scm_sources#16 builds RYDER3's throw power in 40 ms steps (merged).
- **Row 24, "Home Invasion"**: Almamu/sa_scm_sources#17 decays GUNS1's noise meter in 40 ms steps (merged).
- **Row 25, "Fender Ketchup"**: reproduced under PC's `SLIDE_OBJECT` and already fixed by #5208 (below).

**Measured.** A measuring tree of main with the scene hook and a scratch test block (not committed): the headless
x86-64 port (null renderer, OpenAL on its null driver for the audio-gated missions), the user's day-23 save. Fixed-rate
runs give every frame exactly 1000/R ms of game time; "uncapped" runs on the real clock (over 1,000 fps). A runtime
switch put each game-side change on and off in one binary.

The parachute: CJ given a parachute on LS airport's field, dropped from 700 m, the canopy opened at 380 m, his descent
measured over 20 s from 10 s after the opening (and the free fall over 3 s, 6 s after the drop), PC / fix, in m/s:

| rate | canopy | free fall |
| --- | --- | --- |
| 25 | 5.790 / 5.790 | 30.58 / 30.58 |
| 30 | 5.659 / 5.792 | 30.49 / 30.62 |
| 60 | 5.330 / 5.796 | 30.25 / 30.71 |
| 140 | 5.141 / 5.798 | 30.10 / 30.76 |
| 300 | 5.065 / 5.798 | 30.05 / 30.78 |
| uncapped | 5.034 / 5.798 | 29.97 / 30.82 |

The script fixes and CASINO1 are in their PRs and in #4956's rows.

**Learned.**
- **Why the parachute is faster at 25 fps.** PLCHUTE sets CJ's speed with `SET_CHAR_VELOCITY` every frame (-5 m/s down
  under the canopy, the free fall's speed clamped at -30). The scripts run before `CWorld::Process`, so
  `CPhysical::ApplyGravity` then takes a frame's time step of gravity off that speed before CJ moves: 0.8 m/s at
  25 fps, 0.14 at 140. The fix tops this up to 25 fps's frame, as #5453 does for planes' lift (30 fps's frame there,
  25 fps's here as the user asked for this row).
- **The remainder is air resistance.** A ped's drag (`ApplyAirResistance`, `(1 - k|v|)^ts`) also acts once a frame on the
  set speed, so 25 fps loses a little more of it: 0.01 m/s under the canopy, 0.24 in free fall. Left as it is.
- `SET_CHAR_VELOCITY`'s other callers set a speed once (DESERT9, HEIST9, MANSION1's 2 m/s hop, the parachute oddjob's
  jumpers): for them the change is the same frame of sink 25 fps gives a set speed.
- **"Fender Ketchup" was `SLIDE_OBJECT`.** CASINO1's opening scene drives the Feltzer out of the Four Dragons' garage
  (`TASK_CAR_DRIVE_TO_COORD`) while the garage door slides down 0.05 m a frame. With PC's per-frame slide (the scratch
  switch) the door was shut 0.5-1 s into the drive at 140 fps and uncapped, the car still inside, the task never
  finished and the scene never ended (70 s later, still waiting); at 30 fps the car was out in 2.5 s and control came
  back. With main's per-time-step slide (#5208), the car is out in 2.5 s and control is back at 22.6-24.0 s at 30, 140
  and uncapped.
- **Mission audio needs real time.** On fixed-rate runs (game time faster than the clock) the OpenAL null driver never
  finished a line, so CASINO1's dialogue-gated scene stalled; CASINO1 ran on the real clock instead (30 by PC's own
  limiter, 140 by #4932's).
- **Script globals are 8 bytes on.** `variable_info.txt` from sa_script_compiler gives a global's offset from the end of
  main.scm's first jump; `CTheScripts::ScriptSpace` needs 8 added (`$FLAG_PLAYER_ON_MISSION` is 1628 there, 1636 in
  `OnAMissionFlag`). Mission locals are `LocalVariablesForCurrentMission[index]` as listed.

**Next.** The `scm/sources` pin bump to sa_scm_sources' head (its own PR).
