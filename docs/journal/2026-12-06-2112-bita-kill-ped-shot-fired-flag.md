# 2026-12-06: a ped told to kill another on foot no longer ducks at once as if the player had shot (GTA_FIXES, bitA, #4427)

An uninitialised read in PC's own code, found by bitA's i386-against-x86-64 differential of the Linux port (#4427):
two headless null-renderer builds from the same tree, clang -O2, the same `GTA_FIXES`, a fixed 30 fps step, and a
hash of every ped, car, object, script, rand draw and sound per frame. The matching builds don't define `GTA_FIXES`,
so their bytes are unchanged.

**Found.** fpsMis's RYDER2 parted at frame 3284504: the rand count first, then a ped's tasks. On i386 the ped got a
secondary duck task (`TASK_SIMPLE_DUCK`) on the first frame of its `CTaskComplexKillPedOnFootArmed`; on x86-64 it
didn't. The armed task had been handed `m_bShotFiredByPlayerFlag` set.

**Cause.** `CTaskComplexKillPedOnFoot`'s constructor sets every member but `m_bShotFiredByPlayerFlag` (a bit at 0x0c;
Android's constructor too), and nothing in the game ever sets it: `ControlSubTask` passes it to its melee or armed
subtask each frame and then clears it. So on the task's first frame the subtask got whatever bit the task pool's slot
held. The armed subtask, for a ped with `DUCK_WHEN_PLAYER_SHOOTING`, then ducks by its duck chance, as though the
player had fired. The slot's old contents differ between i386 and x86-64 (the pool's slots and the classes in them
have other sizes), which is how the differential saw it.

**Fix.** Under `GTA_FIXES` the constructor clears it, as the melee and armed subtasks' constructors clear theirs.

**Checked.** See the PR: 70 scenario pairs with the stale bit counted, and RYDER2 with and without the fix.
