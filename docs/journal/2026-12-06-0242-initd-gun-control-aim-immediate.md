# 2026-12-06: a script's gun task doesn't start aimed by chance (GTA_FIXES, initD, #4427)

An uninitialised read in PC's own code, found by a narrowed fill-byte differential of the Linux port (#4427, initD).
The matching builds don't define `GTA_FIXES`, so their bytes are unchanged.

**Found.** In initC's Ammu-Nation run (entered by its marker), the bullet traces of the shooting range's off-screen
shooters parted between fill 0 and fill 255 from frame 323: their muzzle positions were about 2 cm apart while the
peds stood at the same place. initD's narrowed fill found the task pool, then (by allocation) the
`CTaskSimpleGunControl`s that `TASK_SHOOT_AT_COORD` (script9.cpp) makes for the shooters and their clones, and (by
byte) offset 58: `m_bAimImmediate`.

**Cause.** `CTaskSimpleGunControl`'s constructor (TaskAttack.cpp) doesn't set `m_bAimImmediate` (Android's doesn't
either); only `CTaskComplexKillPedOnFootArmed` sets it, through `SetAimImmediate`. `Clone` copies it, and `ProcessPed`
passes it to the `CTaskSimpleUseGun` it makes on its first frame, so a script's gun task raised the gun at once or
blended it up by whatever the task pool's slot last held, and its shots left the muzzle from another place.

**Fix.** Under `GTA_FIXES` the constructor clears `m_bAimImmediate`.

**Checked.** See the PR: the Ammu-Nation run with fill 0, fill 255 and PC-like slot reuse, with and without the fix.
