# 2026-12-06: sequence task commands drop the task when no sequence is open (GTA_FIXES, soakA, #4427)

An out-of-bounds write in PC's own code, found by a long soak run of the Linux port with UBSan (#4427, soakA). The
matching builds don't define `GTA_FIXES`, so their bytes are unchanged.

**Found.** In a run through every interior entrance, UBSan reported `index -1 out of bounds for type
'CTaskComplexSequence[64]'` in `GivePedScriptedTask` and `TASK_LOOK_AT_CHAR`, and later loads of `ms_bIsOpened` that
were not bools (224). The table log showed 29 of the 64 opened flags set for good from then on.

**Cause.** When `OPEN_SEQUENCE_TASK` finds no free slot, it gives the script -1 and leaves `ms_iActiveSequence` at -1.
The task commands the script then gives with ped -1 add their tasks to
`ms_taskSequence[ms_iActiveSequence]`, the sequence before the array. In PC's layout that is 0x40 bytes before
`ms_taskSequence` (0xc178f0), so its `m_tasks` lie on `ms_bIsOpened` (0xc17898) flags 40-63, the missions' half. Each
task pointer written there sets four flags, which stay set, so `GetAvailableSlot` never gives those slots out again,
and the tasks are never freed. The ambient half runs out because the strip clubs' `strip` script keeps one sequence
per visit (a main.scm fault, posted on #5055).

Android's commands are the same.

**Fix.** Under `GTA_FIXES`, the twelve places that add to the open sequence drop the task when none is open, as
`AddTask` drops one when the sequence is full.

**Checked.** See the PR.
