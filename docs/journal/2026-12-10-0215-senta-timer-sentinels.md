# 2026-12-10: the wrap fixes' timers keep their 0 and ahead-of-the-clock meanings (sentA, #4427)

After #5540 (the lock-on marker's -1), Almamu asked: "Worth a check for other sentinel values (0xffffffff, -1) in
timers your other wrap PRs". This is that check, for every timer site that zsrv's wrap and timer pull requests changed
(#5373, #5431, #5487, #5490-#5495), as they are after #5550's helpers.

**Done.**

- **Method.** For each changed site: every value its field can hold, from every writer in `src/`, including
  constructors and resets (0), -1/0xffffffff, small and large constants, `now + x`, save loads, script commands and
  task arguments. PC's test (the parent of each merge) and today's were then compared for each value, at small clocks,
  either side of 2^31 and up to 2^32. Scratch programs did the comparison, family by family
  (audio/render/core, control, tasks/peds/events, weapons/vehicles).
- **Two regressions.** Neither is a -1.
  - **`CFire::ProcessFire` (#5494).** `StartScriptFire` leaves `m_nTimeToBurn` at 0. Once `ClearAllScriptFireFlags`
    makes a script fire an ordinary one, PC's `now < end` is false, so the fire burns down a level at once, then one
    every 7 s until it goes out. This happens at every mission's clean-up, and in Burning Desire's, the firefighter's
    and the quarry's scripts. `IsAhead(0)` is true from 2^31 ms on, so such fires burned on while the camera was
    near. The merge's later end kept the 0 the same way. Fix: `m_nTimeToBurn != 0 &&` at both tests.
  - **`CCarCtrl::PossiblyRemoveVehicle`'s wreck removal (#5493).** A gang roadblock's wrecks have their death put
    `ROADBLOCK_WRECK_DEATH_TIME_DELAY` (1,000,000 ms) ahead of the clock, so PC's `now > death + 60000` keeps them
    about 17.7 min. #5493's unsigned time since the death read a death ahead of the clock as long past. That was true
    at every clock, so those wrecks went as soon as they were out of view (3-7 s). Fix: `HasPassed(death +
    WRECK_REMOVAL_TIME)`.
- **ctest.** `timer_helpers` has both cases, a fire's end of 0 at every edge clock and the wreck kept 1060 s from a
  small clock, 2^31 and 2^32. With the regressed forms put back, 75,026 of its checks fail.
- **docs/timers.md.** Check every writer before using the unsigned time since. A 0 that is never ahead takes
  `t != 0 && IsAhead(t)`.

**Learned.**

- **No other site differs.** Every other 0 is on an `OrUnset` helper, behind an explicit test, or on a site that ORs
  in PC's own test. Every -1/0xffffffff (`m_informTime`, `m_iTimer`, `m_iCantSeePedStartTime`, `GUN_CONTROL_NO_ATTACK_
  TIME`, `CTaskSimpleIKChain`'s `m_time`, the radio's stop times, `LastMissionPassedTime`) is tested at its site.
  `CTaskTimer`'s -1 duration is out of time at once in both forms.
- **A sentinel can be a writer's offset, not a constant.** The wreck's death time is a real time plus 16.7 min, so the
  check has to follow every writer, not just look for 0 and -1.
- **Long-lived stamps.** Some stamps differ from PC once they are more than 2^31 ms old while still being tested.
  docs/timers.md's wrap rule accepts this, so they are listed on #4427, not changed. Only `CTheScripts::
  LastMissionPassedTime` is saved: after 24.8 days of game clock with no mission passed, CJ speaks in the winning mood
  for 3 minutes once. The others need one unbroken session of 24.8 days: the event scanner's start, the hit-anim delay,
  a weapon's timer (a load resets it through `GiveWeapon`), `TestForNewRandomHelisTimer` while no heli model loads,
  and the pad's no-shake time.
- **Camera.cpp.** No wrap pull request changed a timer comparison there, and #5550 changed only two step checks there.
  Its plain comparisons are listed for the maintainer on #4427.

**Next.** Nothing.
