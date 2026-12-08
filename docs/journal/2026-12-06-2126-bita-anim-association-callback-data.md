# 2026-12-06: a new animation association has no callback data, so a ped's named anim isn't skipped (GTA_FIXES, bitA, #4427)

An uninitialised read in PC's own code, found by bitA's i386-against-x86-64 differential of the Linux port (#4427). The
matching builds don't define `GTA_FIXES`, so their bytes are unchanged.

**Found.** fpsMis's LOWR parted at frame 3283642, at ped 19's tasks. The ped was running a sequence of named anims
(`WOMAN_IDLESTANCE`). After step 1 finished, step 2's `CTaskSimpleRunNamedAnim` looked for the anim already on the
clump and found an association with no callback type but callback data 0x451d5ac6 on i386 (NULL on x86-64). The task
took it as another task's anim and finished at once, so on i386 the sequence ended there, at its third step.

**Cause.** None of `CAnimBlendAssociation`'s four constructors sets `m_pCBData` (Android's neither). Only
`SetFinishCallback` and `SetDeleteCallback` do, so a new association holds whatever its heap block held until a task
gives it a callback. `CTaskSimpleRunNamedAnim::ProcessPed` reads it through `HasCallBackDataPtr` before it starts its
own anim.

**Fix.** Under `GTA_FIXES` each constructor sets `m_pCBData` to NULL.

**Checked.** See the PR: the stale reads counted in 70 scenario pairs, and LOWR with and without the fix.
