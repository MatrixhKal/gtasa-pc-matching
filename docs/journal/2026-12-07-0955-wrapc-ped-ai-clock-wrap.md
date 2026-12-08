# 2026-12-07: the peds', tasks', events' and traffic AI's times past 2^31/2^32 ms of game clock (wrapC, #4427)

Part of #4427: wrapA's inventory of the game clock's integer limits (`CTimer::m_snTimeInMilliseconds` is saved with the
game and keeps counting: 2^31 ms is 24.9 days of play, 2^32 ms 49.7 days, where it wraps to 0; a load starts it again
from 1 only when the save's count is over 4140000000). This is the ped, task, event and traffic-AI family.

**Done.** Read every clock compare in src/Game/Peds, src/Game/Task, src/Game/Event, carctrl.cpp, carai.cpp,
autopilot.cpp and conversations.cpp (wrapA's inventory rows plus a grep of my own), with each member's stores, and
classed each one. Fixed the ones that break as plain code; built both Linux ports (i386 and x86-64).

**Learned.**

- PC compares the clock with stored times as plain numbers: `now > time`, `now > last + length`, `now < start +
  length`. Once the clock wraps, a time from before the wrap stays ahead of it for 49.7 days, and one whose sum
  overflowed is behind it at once. The bad ones: every ped made before the wrap, the player too, stopped scanning for
  events (`CEventScanner::m_startTime`, set once at the ped's creation); dead peds stayed standing; wandering peds and
  cops stopped scanning for criminals, cars to steal and punters; fighters and shooters stopped attacking; the hit anims,
  the player's look, the camera's reload, the adrenaline's end, conversations and their answers, the car creation
  nodes, the cop cars, ambulances and fire trucks, the removal of wrecks and kept cars, and every car in a temporary
  action (`AutoPilot.TempActionFinish`, 18 tests in `SteerAICarWithPhysics` and one on rails) all stuck for 49.7 days.
- The frame-step counts the #4956 fixes added (`now / step - previous / step`) come out about -2^32 / step on the wrap
  frame: a ped fading out never went (alpha 8.6e8) and one fading in stayed hidden, the static counter jumped by 4.19e9,
  a partner's give-up time moved 17 minutes, the police crew's get-out timer took a random 0-65535.
- `CTaskSimpleIKChain` keeps its times as int32s, so it breaks at 2^31 already: a look-at started before 2^31 never ended
  until the clock wrapped round again.
- Sentinels that matter: `GUN_CONTROL_NO_ATTACK_TIME` (0xffffffff, never), the slide's and the inform events' -1
  (none), and 0 (none, always past) in most members.

**The change.**

- `CTimer::HasPassed(time)` and `HasReached(time)` (Timer.h): PC's `now > time` and `now >= time` as the clock's signed
  difference, 0 always past as in PC. That's PC's answer for any time within 24.8 days of the clock. Lengths from a past
  time go by the time since it (`now - last > length`), which is PC's answer wherever PC's is right.
- `CTimer::GetStepsElapsed(step)`: the frame-step count across the wrap too.
- The IK chain compares its int32 times by their unsigned difference.
- The sentinels keep PC's meaning. No saved field changes type, size or meaning.

**Decided.** `CCarCtrl::UpdateCarOnRails`' `(Int64)` compare of `TimeToLeaveLink + TimeToGetToNextLink` is wrapA's own
pull request. `CTaskSimplePlayerOnFoot::PlayIdleAnimations`' `now > 20 minutes` (no singing in the car for the first 20
minutes of the clock) isn't a stored time: after a wrap it's PC's own first 20 minutes again, left as it is. The
`now / step != previous / step` tests only tick once more at the wrap, left. The rest of the family's compares are
differences already (safe).

**Next.** wrapA measures the family on the scratch port and reports on #4427.
