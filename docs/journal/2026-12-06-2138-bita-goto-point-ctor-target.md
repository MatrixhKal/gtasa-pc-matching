# 2026-12-06: a new go-to-point task stores its target, not just a target that differs from its slot's (GTA_FIXES, bitA, #4427)

An uninitialised read in PC's own code, found by bitA's i386-against-x86-64 differential of the Linux port (#4427). The
matching builds don't define `GTA_FIXES`, so their bytes are unchanged.

**Found.** fpsMis's MUSIC1 parted at frame 3283688, at ped 33's tasks (a gang hassle's go-to). The ped's
`CTaskComplexGoToPointAndStandStill` had the same target on both, but a radius of 3.1071 on i386 and 3.2012 on x86-64.
The x86-64 ped kept the radius of the task its slot last held, larger, so it stood still a frame earlier.

**Cause.** The constructor stores its target through `SetTarget`, which only stores a target that differs from the one
held: it tests `m_vTarget` and `m_fSlowDownDistance`, which the constructor hasn't set yet, so it tests what the task
pool's slot held. (Its radius test compares `m_fTargetRadius` with itself, as PC's does.) When the slot's last task had
the same target and slow-down distance, the store was skipped: the task kept that task's radius and `m_bNewTarget` bit.
`CTaskComplexGoToPointAiming`'s constructor has the same test.

**Fix.** Under `GTA_FIXES` both constructors store with `bForce`.

**Checked.** See the PR: the skipped stores counted in 70 scenario pairs, and MUSIC1 with and without the fix.
