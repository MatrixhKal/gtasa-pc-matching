# 2026-12-06: a gang member hassling a car starts from his real distance to it (GTA_FIXES, uninB, #4427)

An uninitialised read in PC's own code, found by uninB's fill differential of the Linux port over every mission
(#4427). The matching builds don't define `GTA_FIXES`, so their bytes are unchanged.

**Found.** Each new pool slot, `malloc` block and RenderWare free-list entry was filled with one byte before its
constructor ran, and each mission was run with 0x00, 0xFF and 0xA5 and three seeds. PIMP, started in a Broadway, parted
on its second seed at frame 3286283: two of the gang members hassling CJ's car swapped which one shook a fist, after
one more or one fewer rand call in `CTaskGangHassleVehicle::ControlSubTask`. A probe there showed that four members read
their tracking subtask's distance as 0 with 0x00 and as NaN with 0xFF, on the frame after the subtask was made.

**Cause.** `CTaskComplexTrackEntity`'s constructor (TaskGangs.cpp) doesn't set `m_distToTargetSq`, and Android's
doesn't either; `ControlSubTask` measures it through `CalcTargetPos`. On the frame after the task is made, its parent
`CTaskGangHassleVehicle::ControlSubTask` runs first and reads it through `GetDistToTargetSq`, so it gets what the task
pool's slot held. An old 0 put the member within reach of his place by the car wherever he stood: he went straight to
aligning, and the roll to look at the driver, meant for 2 m, was made from afar. Without a fill, as on PC, 11 of the 12
hassle starts in three PIMP runs read 0 or a denormal.

**Fix.** Under `GTA_FIXES`, `CreateFirstSubTask` measures the distance with `CalcTargetPos`, where the ped is first
known.

**Checked.** See the PR: PIMP's three seeds with the three fills, with and without the fix.
