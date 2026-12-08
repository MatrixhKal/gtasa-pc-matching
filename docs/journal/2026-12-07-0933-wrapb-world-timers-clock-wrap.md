# 2026-12-07: car generators, garages, pickups, gang wars and the other world timers past the game clock's wrap (wrapA/wrapB, #4427)

Part of #4427: wrapA's inventory of the game clock's integer limits. This entry covers the world-state timers in
`src/Game/Control` and the car generators. The scripts' WAIT has its own pull request.

**Done.** Five helpers read every use of `CTimer::m_snTimeInMilliseconds` and the other clocks, then every member that
stores one, and classed each site by how it compares. This entry fixes the Control family's sites (wrapB); the camera's
are listed for the maintainer.

**Learned.**

`CTimer::m_snTimeInMilliseconds` is saved and keeps counting across sessions. It wraps to 0 after 2^32 ms (49.7 days).
A load starts it again from 1 when the save's count is over 4140000000 (`CSimpleVariablesSaveStructure::Extract`), but
keeps every saved time. PC tests most deadlines as plain numbers (`now > deadline`), which goes wrong in two ways:

- **A time stored before the wrap (or before such a load)** is far above the clock afterwards, so it isn't reached for 49.7
  days. This happens with any time still ahead at the wrap, or one never refreshed after it.
- **A sum `now + delay` taken in the last `delay` ms before the wrap** comes out small, so its deadline passes at once.

What that did here:

- `CCarGenerator::Process`: `NextGen` (saved) is always a moment ahead, so after the wrap or such a load no generator made
  a car for 49.7 days: no parked cars, safehouse cars included.
- `CGarage::Update`: a Pay 'n' Spray, bomb shop or keep-car garage that shut just before stayed shut, the player inside
  (`TimeOfNextEvent`, saved).
- `CPickup::Update`: an armed mine stayed safe. A pickup taken didn't come back (`RegenerationTime`, saved). A dropped
  weapon or money stayed, or one dropped in the last 20-120 s went at once.
- `CGangWars::Update`: a war waiting between waves stalled (`TimeStarted`, saved).
- `CGameLogic::UpdateSkip`: a trip skip left the screen black and the controls off.
- `CPhoneInfo::Update`: a phone message kept the controls off.
- `CStuckCarCheck::Process`: a car was never checked again, so `IS_CAR_STUCK` and the stuck warp kept their answer.
- `COMMAND_FIRE_HUNTER_GUN`: a Hunter that had fired couldn't fire again.
- `CStreaming::StreamCopModels`: cops stayed on bikes or in cars.
- `CSetPiece::Update`: a set piece that had gone off stayed off.
- The two-player focus help was held back.
- The garage messages dropped.
- Replay playback across the wrap held on one frame (fpsAud4's playback clock, not PC's code).

**The change.** Each test keeps a form that's PC's answer for every value PC holds below 2^31 ms:

- **Where a stored time can be old, or 0** (generators, garages, mines, the Hunter, cop models, set pieces, focus help):
  PC's own test, or the clock's signed difference from the time. A stale time still counts as passed, as on PC, and one from
  before the wrap or the load counts too.
- **Where the time is always set a moment ahead and only tested until then** (dropped and taken pickups, the skip's fades,
  the phone, garage messages, replay): the signed difference alone, which also fixes the sum that passes at once. Pickups
  keep 0 (`CPickups::PassTime`'s) as passed.
- **Where a start is stored** (gang war waves, the stuck-car check, the skip's offer): the time since it, an unsigned
  difference.

No saved field changes type, size or meaning.

**Left.** `CStats` shows the playing time as the clock, so after the wrap it shows from 0 again. The game keeps no wider
count, so that stays. `COMMAND_GET_GAME_TIMER` gives main.scm the clock as a signed number; any absolute compare in the
scripts is data, for #5055. Camera sites are listed for the maintainer on #4427.

**Checked.** The Linux port builds (i386 and x86-64). wrapA measured the change on a scratch port across 2^32 and after a
load over 4140000000 (#4427).
