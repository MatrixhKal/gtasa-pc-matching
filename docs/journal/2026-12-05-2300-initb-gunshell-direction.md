# 2026-12-05: a ped's first shot before its arm is up drops its shell at the gun (GTA_FIXES, initB, #4427)

An uninitialised stack read in PC's own code, found by a stack-init differential of the Linux port (#4427, initB). The
matching builds don't define `GTA_FIXES`, so their bytes are unchanged.

**Found.** The port was built with `-ftrivial-auto-var-init=zero` and with `=pattern`, and the same deterministic runs
were made on both. A hash of every Im3D vertex was logged on each frame. In the four-star drive, the two builds parted
on one gun shell's quad. A unit bisection (pattern init in one group of files at a time) led to Weapon.cpp, and a probe
found the ped and the path.

**Cause.** In `CWeapon::FireInstantHit`, a ped firing at a target entity or position before its arm has reached it (no
`PEDIK_GUN_REACHED_TARGET`, not a crosshair gun) takes a branch that sets nothing. No line of sight is tested, but the
gun's flash and its shell are still made. The shell is placed `fGunShellPosAdd` (0.2-0.65) back along `fxShotVector`,
which no path has set, so it goes wherever the stack slot says. Android's function is the same. The flash doesn't use
the vector, because `TriggerGunshot` takes the ped's own matrix.

**Fix.** Under `GTA_FIXES`, `fxShotVector` starts as the shooter's forward, as the untargeted shot sets it.

**Checked.** See the PR.
