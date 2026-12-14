# 2026-12-10: a waiting ped's jump-out damping and a tracking ped's sprint start go by the time step (fixH, #4956)

**Done.** fpsL's J10 and J11 (#4956 comment 7430215098), two small frame-rate fixes it measured and left unopened. zsrv
asked for them now.
- **J10, `CVehicle::CanPedJumpOutCar`.** While a ped waits to jump out of a plane, a heli or an upturned car that is
  still moving, each call takes 0.9 off the vehicle's turn and move speed. It does that until the move speed is down to
  10 frames' worth of gravity, and after that it slows it by 0.016 a time step. The player holding the exit key calls
  it once a frame (`CPlayerInfo::Process`), and so does `CTaskSimpleCarWaitToSlowDown`. So at high frame rates the
  vehicle stopped dead sooner. The damping is now `Pow(0.9486833, time step)`, which is 0.9 per 25 fps frame, and the
  threshold is 25 fps's frame of gravity (`JUMP_OUT_DAMP_TIME_STEP` 2.0).
- **J11, `CTaskComplexTrackEntity::CalcMoveRatio`.** The move blend rose by at most 0.2 a call, once a frame. It is now
  0.1 a time step. The task's only user is `CTaskGangHassleVehicle`: gang members walking up to the player's car.

**Checked** in a scratch tree: the scene hook, fpsL's test block, pad forcing for the exit key, exact 1000/R ms frames
and a runtime switch back to PC's code. It ran as the i386 headless null-renderer port, at LS airport's south runway.
- **J10:** a Dodo taxiing at 10 m/s, with the exit key held. PC stopped it in 1.69 / 1.59 / 1.10 / 0.54 / 0.31 m at
  25 / 30 / 60 / 140 / 300 fps. With the fix it stops in 1.69 / 1.57 / 1.46 / 1.43 / 1.40 m. At 25 fps the run is
  identical to PC's.
  - Above 300 fps the Dodo slows by itself: coasting with nobody leaving, it stops in 0.57 s at 700 fps, against no
    loss at 25 and 300 fps. So the plane's own ground handling hides this term there.
  - At 1000 fps and over, the test's warp into the car didn't hold with either code.
- **J11:** a ped 12 m from CJ given the task. PC reached 2 m from CJ at 2.20 / 2.13 / 2.00 / 1.98 / 1.97 / 1.97 / 1.98 s
  at 25 / 30 / 60 / 140 / 300 / 1000 / 2500 fps. With the fix it is 2.20 / 2.17 / 2.13 / 2.13 / 2.12 / 2.12 / 2.12 s.
  The leftover 0.08 s is 25 fps's whole-frame steps.
- **The Linux port** (i386, nix shell, GL ES) builds.

**Learned.**
- At an exact 30 fps both fixes give what 25 fps gives, the reference since 2026-12-04 (Timer.h). That is because
  PC's "30 fps" frame limiter really runs at 25 fps (docs/linux-port.md). J10 at 30 fps is within 0.02 m of PC's. J11
  at 30 fps is 0.03 s later than PC's exact-30 fps run.
- The Dodo slowing by itself from about 500 fps is another frame-rate term, still unexplained (noted on #4956).
