# 2026-12-07: weapons, vehicles, fires, effects and HUD timers past 2^31/2^32 ms of game clock (wrapA, #4427)

Part of #4427: wrapA's inventory of the game clock's integer limits (`CTimer::m_snTimeInMilliseconds` is saved and
keeps counting across sessions; it passes 2^31 after 24.9 days of play and wraps to 0 after 49.7 days). This entry is
the family of the world's effects, weapons, vehicles, renderer and HUD. The scripts', the peds', the audio's and the
other Control families are in their own pull requests.

**Done.** Read every clock compare in src/Game/Core (not Camera), Weapons, Vehicles (not cargen.cpp), Renderer,
Effects, FrontEnd, Objects and Text that the inventory classed as breaking at 2^31 or 2^32, with the stores feeding
them. Changed each as plain code with a comment saying what PC did.

**Learned.**

- PC's usual form is an absolute compare: `now > end` or `now > last + interval`. When the clock wraps to 0, every end
  set before it reads as far in the future until the clock comes back round (49.7 days), and an end set in the last
  moments before it, whose sum passes 2^32, reads as passed at once.
- Three of PC's own float timers break from 2^31, not 2^32: `CShotInfo` and `CBulletInfo` store `(int32)(clock + life)`
  in a float. Past 2^31 that int32 is negative (PC's `__ftol2` keeps the low 32 bits; x86's own conversion gives
  0x80000000), so every flamethrower, spray can and extinguisher shot and every sniper bullet ended on its first
  update. The building lights that cycle (`FL_CYCLE_1-3`) start from the clock as an Int32 and stay dark from 2^31.
- The #4956 frame-rate fixes that count 40 ms steps as a difference of quotients (`now / 40 - previous / 40`) go
  negative on the wrap frame: about -107 million. `CVehicle::UpdateClumpAlpha` and `CObject::PreRender` then pushed a
  fading vehicle's or object's alpha up by hundreds of millions (never removed). `FxParticlesThisFrame` could return
  about 100 million particles (a frozen frame). `FirePlaneGuns` locked a plane's guns until the clock came back round.
  `CEntity`'s model fade already had the `MAX(0, ...)` guard.

**The forms used.**

- An end on the clock (`now > end`): the signed difference `(Int32)(now - end) > 0`. That is PC's answer whenever the
  end is within 24.8 days. Where 0 means "none" or a new object's, 0 keeps PC's answer.
- A time since a stamp that is only ever the clock's time (`now > last + interval`): the unsigned difference
  `now - last > interval`. That is the same below the wrap, right across it, and right however old the stamp is.
- `TimeOfLastShotFired` also holds a time ahead of the clock (`FireFixedMachineGuns`' reload). It uses the signed
  difference, and 0 is a vehicle that never fired.
- The shot's, bullet's and explosion's float ends are now `UInt32` times on the clock (same size; none is saved). Below
  2^24 ms, where PC's float holds them exactly, they are PC's.

**Left.**

- The shotgun reload sounds' crossing tests in `CWeapon::Update`: one sound skipped or doubled on the wrap frame.
- `CStats`' playing-time line, which is the clock: it shows 0 h after the wrap.
- The Skimmer's nose-over end, a float in `m_f2ndSteerAngle`.
- The stores whose readers are in carctrl.cpp or Population.cpp (`DontUseSmallerRemovalRange`, `m_nTimeOfDeath`,
  `m_TimeOfCreation`, `TempActionFinish`, `m_nEndOfLifeTime`) go with those families.
- Camera.cpp's sites are listed for the maintainer on #4427, not changed.

**Next.** wrapA's scratch-port runs across both limits are reported on #4427.
