# 2026-12-08: the millisecond checks go through CTimer's helpers (msA, #4427)

The user asked (2026-12-08) for the millisecond checks added by the wrap fixes and the frame-rate fixes to be one
standard form rather than written out at each site. No behaviour changes.

**Done.**

- **Inventory.** Every hand-written comparison of a time with a clock in `src/` and `port/`: the wrapA series (#5373,
  #5431, #5487, #5490-#5495, #5540's) and the frame-rate fixes' steps (#4956).
  - 95 signed differences: `(Int32)(now - t)` against 0 or a length. 93 sites plus `HasPassed`/`HasReached`'s own
    bodies. They read the game clock, a cached `now` (the audio's `CurrentTimeMs`, `CTaskSimpleRunAnim`'s
    `currTime`), the pause-mode clock (the twin loops), the previous frame's clock (the Hunter's first shot), the
    float clock (bullets, shots, explosions) and the replay's playback clock.
  - 15 of them have a sentinel next to them: 0 as "none, so past" (`t == 0 ||`), 0 as "not set" (`t != 0 &&`), and
    -1 as "held" (the lock-on's `clearTargetTimer`, `CEvent`'s `m_informTime`, the go-to task's `m_iTimer`).
  - 52 calls of the old `HasPassed`/`HasReached`, which had the 0 rule built in.
  - 68 step checks, `now / X != previous / X`: 63 against the previous frame, 5 against a kept time (the map's
    presses, the menus' scan bar, stats scroll and helper fade, the minigun's last shot). None carries a remainder by
    hand or catches up in a loop. Every one is a step on the clock's grid, so the remainder is carried by the grid.
    The counts (`now / X - previous / X`, `GetStepsElapsed`) catch up. PC's own `now - last > X; last = now` (the
    replay's recording, the player skin's turn) snaps to now, and was left as PC's.
  - 7 step counts written out: the model, object and vehicle fades, the drunk fade, drowning and burning.
  - About 70 unsigned times since a start (`now - start > length`, from #5490/#5491/#5493/#5494). These are right
    as written for 49.7 days, and documented as the form to use.
- **Helpers** (`Timer.h`, inline): `GetTimeDifference(a, b)`, `GetTimeSince(t)`, `HasPassed`, `HasReached`, `IsAhead`,
  `HasPassedOrUnset`, `HasReachedOrUnset`, `IsNewStep(stepMs)`, `IsNewStepSince(time, last, stepMs)`, beside the
  existing `GetStepsElapsed`. `HasPassed`/`HasReached` lose their built-in 0 rule. Their 52 callers became the
  `OrUnset` forms, unchanged, so the sentinel shows in the name.
- **Converted**: 93 signed differences and 68 step checks. 161 sites, as the helpers' table in
  [docs/timers.md](../timers.md). `AE_AMBIENT_SOUND_DUE` and `MAP_PRESS_DUE` keep their names, with the helpers as
  their bodies. Sentinels stay at the call.
- **Left written out, with a comment why**: the 7 step counts. They take no step when the clock goes back or wraps
  (`MAX(0, ...)` or `> 0`), where `GetStepsElapsed` counts the wrap's steps. `CCarCtrl::ReconsiderRoute`'s steps
  are offset by each vehicle's seed.
- **Test**: `port/linux/tests/timer_helpers.cpp` (ctest `timer_helpers`, 17.9 million checks). Each helper is
  checked against the expression it replaced at every pair of 49 edge values (either side of 0, 40, 2^31, 2^32 and
  4140000000) and 600,000 random pairs. PC's plain comparison is checked within 2^31. Across the wrap: a deadline
  set 1000 ms before 2^32 (and before 2^31), the 0 and -1 sentinels (the lock-on case of #5540), a 40 ms step's count
  over 800 ms across 2^32, and a minute across the wrap at 25, 60 and 144 fps, uncapped and uneven. The step count
  matches the written-out form at every rate, 1500 ± 1. A mutated `HasPassed` (`>=`) fails 359 checks.
- **Docs**: [docs/timers.md](../timers.md) (the helpers, the wrap rule, sentinels, steps, and "Writing a timer test"),
  and a rule in CONTRIBUTING.md.

**Checked.**

- x86-64 Release port (clang 21, `-O3`, null renderer, headless; nix x64 shell), all 511 objects before and after:
  474 identical and 37 different. The 37 have 121 functions that differ. 101 of those differ only in where the load
  of `CTimer::m_snTimeInMilliseconds` sits (`mov` plus its GOT relocation) and in nop padding. Their instruction and
  relocation counts are otherwise equal. A helper's argument is evaluated before the clock is read inside it, so clang
  no longer hoists the clock's load above the branches. Most of these are `CTaskTimer::IsOutOfTime`, inlined into
  every task (`CTaskSimplePause::ProcessPed`: one load at entry before, one per path after, no store to the clock
  between). The other 20 are the same reordering, plus register allocation, branchless against branching selects
  (`GetCurrentCJMood`'s clear of the override), and tail duplication of a call site (`CTaskSimpleCarDrive::ProcessPed`'s
  `IsPlayer`, `CFire::ProcessFire`'s `rand`), which adds copies of a call but none to a path. In `CTrain::DoTrainGeneration`,
  `SearchFreq`'s two constants now each get a multiply in place of a `div`. The test shows each expression equal,
  and the objects show nothing else changed.
- ctest: `win32_handles` and `timer_helpers` pass.
- No game run: zsrv's clock-wrap soak setup isn't in the repository. With identical semantics proven per
  expression and no other object change, a soak would replay #5540's and wrapA's own runs.

**Next.** A new fix uses the helpers (CONTRIBUTING). `GetStepsElapsed` against the `MAX(0, ...)` counts is a choice
for later: the counts lose one frame of steps at the wrap, which nobody sees.
