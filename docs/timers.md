# Times and timers

The game's clocks are millisecond counts in a `uint32`: `CTimer::m_snTimeInMilliseconds` (the game clock, saved with
the game), the previous frame's copies, the pause-mode clock and the non-clipped one. Each wraps to 0 after 2^32 ms
(49.7 days). PC compares times with them as plain numbers (`now > deadline`), which goes wrong at the wrap: a time
stored before it stays ahead of the clock for 49.7 days, and a `now + delay` taken just before it is behind the clock
at once. The wrapA fixes (#4427: #5373, #5431, #5487, #5490-#5495) and the frame-rate fixes (#4956) compare them in
ways that stay right across the wrap. `CTimer` (`src/Game/Core/Timer.h`) has a helper for each way, so a new fix uses
one of these instead of writing the expression out.

## The helpers

| Helper | Is | PC's form |
|---|---|---|
| `CTimer::HasPassed(t)` | the game clock is past `t` | `now > t` |
| `CTimer::HasReached(t)` | the game clock is at or past `t` | `now >= t` |
| `CTimer::IsAhead(t)` | `t` is still ahead of the game clock | `t > now` |
| `CTimer::HasPassedOrUnset(t)`, `HasReachedOrUnset(t)` | as above, with 0 always past ("none", which PC's members start at) | `now > t` with `t` 0 |
| `CTimer::GetTimeSince(t)` | the game clock's milliseconds since `t`, signed (negative while `t` is ahead) | `now - t` compared with a length |
| `CTimer::GetTimeDifference(a, b)` | `a - b` on any one clock, signed | `a > b` on the pause-mode clock, a cached `now`, the previous frame's clock, the float clock |
| `CTimer::IsNewStep(stepMs)` | this frame starts a new `stepMs` of the game clock | `now / stepMs != previous / stepMs` |
| `CTimer::IsNewStepSince(time, last, stepMs)` | `time` is in another `stepMs` than `last`, on any clock | `time / stepMs != last / stepMs` |
| `CTimer::GetStepsElapsed(stepMs)` | how many `stepMs` steps this frame passed, the wrap's included | `now / stepMs - previous / stepMs` |

- **The wrap rule.** The comparisons are the signed difference of the two times: PC's answer while they are less than
  2^31 ms (24.8 days) apart, and right across the wrap. A time further away than that reads the wrong way round, so
  they are for deadlines and recent events, not for a time that can sit for weeks.
- **A time since a start** that is never ahead of the clock (a "last fired", a "started at") is the plain unsigned
  `now - start`, right for 49.7 days; it needs no helper. Use `GetTimeSince` only where the time can be ahead. Check
  every writer first: a "start" that any writer puts ahead of the clock is an end, which the unsigned difference reads
  as long past. A gang roadblock's wreck has its death 16.7 min ahead (`CRoadBlocks::CreateRoadBlockBetween2Points`),
  so `CCarCtrl::PossiblyRemoveVehicle` tests `HasPassed(death + WRECK_REMOVAL_TIME)` (#4427, sentA).
- **Sentinels stay at the call.** A member where 0 means "none" takes the `OrUnset` forms. Where 0 means "not set,
  so not passed", write `t != 0 && CTimer::HasPassed(t)`, and where 0 is never ahead, `t != 0 && CTimer::IsAhead(t)`
  (a script fire's end, `CFire::ProcessFire`, #4427 sentA). Any other sentinel is tested before the helper: the lock-on
  marker's `clearTargetTimer` is -1 while held, so `CWeaponEffects::Render` tests `t != (uint32)-1` first (#5540: the
  signed difference alone took -1 for a time just past and cleared every mark).
- **Steps.** A frame-rate fix that does once a step what PC did once a frame takes `IsNewStep` (one step check a
  frame, however many steps it passed) or `GetStepsElapsed` (every step counted). A step is a multiple of `stepMs` on
  the clock, so nothing is lost however the frames fall. A step kept in a variable of its own (the menus' last scroll,
  the map's last press) takes `IsNewStepSince` with that variable.
- **Written out where nothing fits.** A site whose semantics no helper gives keeps its expression, with a comment
  saying why. The step counts that take no step when the clock goes back (`MAX(0, now / s - previous / s)`, the drunk
  fade, the burning and drowning damage) are like that, as are `CCarCtrl::ReconsiderRoute`'s steps offset by each
  vehicle's seed.

## Writing a timer test

`port/linux/tests/timer_helpers.cpp` is the helpers' test, run by `ctest --test-dir build/linux` (and by CI on the
Linux port). It checks each helper against the expression it replaced at every pair of a set of clock values (either
side of 0, 40, 2^31, 2^32 and 4140000000, where a load restarts the clock) and at 600,000 random pairs, and checks PC's
plain comparison wherever the two are less than 2^31 apart. It then plays the game's cases across the wrap frame by
frame: a deadline set just before 2^32, the 0 and -1 sentinels, and a 40 ms step's count at 25, 60 and 144 fps,
uncapped and uneven. A new helper, or a new sentinel at a call, gets a check there:

1. Set `CTimer::m_snTimeInMilliseconds` (and `m_snPreviousTimeInMilliseconds` for a step) and call the helper, as
   `CheckPair` does.
2. Compare it with the expression written out, and with PC's plain form where the two are less than 2^31 apart.
3. Add the case at the wrap to `CheckWrap`: the clock from just before 2^32 to after it, in frames, with the
   expected answer worked out from the time since the clock started (`clock - set`, unsigned), not from the helper.

A change that converts call sites to the helpers also compares the x86-64 objects before and after (the Release port,
`objdump -d -r`): the same code, or a difference argued in the pull request.
