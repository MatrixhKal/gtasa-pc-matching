# 2026-12-07: #5494's timers give PC's exact answers below 2^31 ms of game clock (wrapA, #4427)

A follow-up to #5494 (weapons', vehicles', fires' and effects' timers past 2^31/2^32 ms of game clock). wrapA compared
that change with PC's code on a save at 27.6 h of game clock (99.4e6 ms): 68 missions plus free roam at 30 fps. Nine
runs differed (AMBULAN, BCRASH1, CPRACE, DRIV3, DRUGS4, SWEET3, SYN3, TRUTH2 and free drive). The brief asks for PC's
behaviour unchanged below 2^31 ms, so this fixes that.

**Learned.**

- Past 2^24 ms (4.7 h of play) PC's float timers round. A float holds the clock only to its step, 8 ms at 27.6 h.
  - `CFireManager::StartFire` adds the clock to a float burn time and converts the float sum back.
  - `CShotInfo` and `CBulletInfo` keep their ends in floats and compare the clock with them as a float.
  - `CExplosion` subtracts the clock from a float end.
- #5494 made these ends exact integers. Every end then moved by up to half a step, and so did the frame it is reached
  on. AMBULAN's first difference was a fire's burn time, 23516 ms against PC's 23517.
- The port builds with SSE floats (`-msse2 -mfpmath=sse` on i386), so PC's rounding can be reproduced exactly.
- #5494 also had some small-clock differences:
  - **Zero guards.** `T == 0 || ...` said "due" for 0, where PC's `now > 0 + K` waits K ms. For a heli's open-fire
    wait, K is up to 16.7 minutes.
  - **Bus doors.** The doors' test was gated on `m_nBusDoorStart`, where PC tests the timer alone.
  - **Cycling lights.** They started from the clock's place in the cycle, which changes the float rounding past
    2^24 ms.

**Done.**

- **Float ends.** `CTimer::FloatTimeToClock(f)` (`(uint32)(Int64)f`) is a float time as a time on the clock.
  `CTimer::GetTimeInMillisecondsAsFloat()` is the clock as PC's float compares see it. The shot's, bullet's and
  explosion's ends are PC's floats' own values, and the fire's end is PC's float sum. Their tests take the signed
  difference from the rounded clock. That is PC's answer below 2^31 ms, and past it they wrap with the clock.
- **Checked against PC's float code** over 1.17 billion random frames below 2^31: shots' and bullets' ends, the
  explosion's time left and the fire's end all match.
- **Zero guards** give PC's own test for 0: Ropes, the heli's open fire, gun and random helis, the drive-by,
  `DoFixedMachineGuns` and `FireFixedMachineGuns`, the RC Tiger, the Hydra's flares and `FirePlaneGuns`.
- **Bus doors** use PC's tests while the doors aren't running.
- **The cycling lights** use PC's start up to 2^31 ms less 131 s, while PC's sums stay in an Int32.

**Left.** The unsigned "time since" forms of #5494 differ from PC only for a stamp ahead of the clock. Below 2^31 that
happens only when an earlier save is loaded in the same session and the stamp survives the load: PC waits until the
clock catches up, and these count it as passed. The brief asked for the elapsed form for stale values.

**Next.** wrapA reruns the identity sweep on this branch.
