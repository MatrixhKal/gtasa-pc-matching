# 2026-12-05: a new car's or ped's last surface starts at the default one, as Android's (GTA_FIXES, initA, #4427)

An uninitialised read in PC's own code, from ubB's sanitizer run (#4427, comment 7444326770: surface 190 is ASan's
0xbe fill) and checked with initA's fill-byte differential of the Linux port. The matching builds don't define
`GTA_FIXES`, so their bytes are unchanged.

**Cause.** `CPhysical`'s constructor leaves `m_LastMaterialToHaveBeenStandingOn` alone (Physical.cpp noted it), where
Android's sets it to 0. On PC it holds what the pool's slot held: the surface the slot's last car, ped or object stood
on. Cars (CAutomobile, CBike, CMonsterTruck, CTrailer) set it from their wheels' collision and peds from their legs',
so it only matters until that first happens.

**Who reads it before then.** With a sentinel (200) in the constructor of a scratch build, ASan named the readers:
- `CAEVehicleAudioEntity::ProcessVehicleRoadNoise`, which picks a car's road noise (grass, gravel/sand/water rumble or
  tarmac) by it. A car the traffic makes in `STATUS_SIMPLE` (moved along its path, no collision) never sets it, and
  has four contact wheels, so it kept the old car's surface for as long as it stayed simple: 32 cars, 27,269 car-frames
  in 4 min of driving, 38 cars, 41,018 car-frames in 4 min on foot, nearly all in `STATUS_SIMPLE`.
- the player's first frame (`CTaskSimplePlayerOnFoot::PlayerControlZelda`'s `CantSprintOn`), a new ped's first
  frames (`CPed::CalculateNewVelocity`'s stairs test, `CPed::UpdatePosition`'s steep-slope test) and
  `CTaskComplexWanderStandard::LookForChatPartners`'s pavement test of another ped. Setting every new entity's value to
  grass (9), steep cliff (18) or shallow water (39) changed no position, speed or rand draw in 5 min of driving and of
  walking, so these are harmless.

**Fix.** Under `GTA_FIXES` the constructor sets it to 0 (`SURFACE_TYPE_DEFAULT`), as Android's does: a simple car's
road noise is the plain one.
