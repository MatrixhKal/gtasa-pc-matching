# 2026-12-06: an object under a car is run over by its own damage effect, not by a byte of the car (GTA_FIXES, bitA, #4427)

A wrong-type read in PC's own code, found by bitA's i386-against-x86-64 differential of the Linux port (#4427). The
matching builds don't define `GTA_FIXES`, so their bytes are unchanged.

**Found.** fpsMis's QUARRY parted at frame 3283590: object 5 (model 1303) had 950 health on i386 and 1000 on x86-64.
On i386 it had taken 50 damage (`WEAPONTYPE_RUNOVERBYCAR`) from `CPhysical::ProcessCollisionSectorList`, with its own
damage effect 0.

**Cause.** Where the object is `this` and the other entity is a car, PC's test for the run-over damage reads
`((CObject *)pPhysical)->m_nCollisionDamageEffect`, and `pPhysical` is the car (the source already marked it as an
original bug; Android has it too). The byte at that offset inside a `CVehicle` belongs to the car's audio entity's
scratch sound: on i386 (PC's layout) the low byte of its `m_pAudioEntity` pointer, on x86-64 a byte of its bank slot.
So whether an object under a car took 50 damage depended on a pointer's low byte: on i386 it was at least
`D_EFFECT_SMASH_COMPLETELY` (20) on 188 of 204 visits, on x86-64 on none. The branch where the car is `this` asks the
object's own effect.

**Fix.** Under `GTA_FIXES` the test reads the object's own effect, `((CObject *)this)->m_nCollisionDamageEffect`.

**Checked.** See the PR: the branch counted in 70 scenario pairs, and QUARRY with and without the fix.
