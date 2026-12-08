# 2026-12-06: an armed ped that ducks backs off without rolling by chance (GTA_FIXES, initD, #4427)

An uninitialised read in PC's own code, found by a narrowed fill-byte differential of the Linux port (#4427, initD).
The matching builds don't define `GTA_FIXES`, so their bytes are unchanged.

**Found.** initC's heap differential parted its casino roulette run (a table's health) and, after initD's first fix,
its dance-hall run, both at peds fighting with guns. initD's narrowed fill found the task pool, then (by allocation) a
`CTaskComplexKillPedOnFootArmed` made by `CTaskComplexKillPedOnFoot::CreateSubTask`, and (by byte) offset 49:
`m_StrafeDirection`.

**Cause.** `CTaskComplexKillPedOnFootArmed`'s constructor (TaskAttack.cpp) sets every member but `m_StrafeDirection`
(Android's too). The strafe code sets it whenever it starts a strafe, but `ControlSubTask` reads it for a ducking ped
before that: with left or right, the ped's duck moves are rolls, one per roll interval with no move in between; with
anything else it moves every frame. So a ped that ducked before it ever strafed backed off a too-close target (or
stood) by rolls or by steps depending on what the task pool's slot last held.

**Fix.** Under `GTA_FIXES` the constructor sets `m_StrafeDirection` to forward: no strafe has been chosen, and forward
is a value only the strafe code otherwise sets that doesn't roll.

**Checked.** See the PR: the roulette and dance-hall runs with fill 0, fill 255 and PC-like slot reuse, with and
without the fix.
