# 2026-12-06: a held object starts turned with the ped, not by its task slot's old float (GTA_FIXES, uninB, #4427)

An uninitialised read in PC's own code, found by uninB's fill differential of the Linux port over every mission
(#4427). The matching builds don't define `GTA_FIXES`, so their bytes are unchanged.

**Found.** Each new pool slot, `malloc` block and RenderWare free-list entry was filled with one byte before its
constructor ran, and each mission was run with 0x00, 0xFF and 0xA5. DRIV2 parted at frame 3285749: with 0xFF, the
package CJ had just snatched (`kmb_packet`, object 62) had NaN in its matrix, then in its speed, and two frames later
the script failed the mission ("One of the packages is at the bottom of the sea"). A watchpoint on the matrix found the
write: `CTaskSimpleHoldEntity::SetPedPosition`, called by `IS_CHAR_HOLDING_OBJECT`, turning the ped's matrix by
`m_fHeadingOffset`.

**Cause.** Two of `CTaskSimpleHoldEntity`'s three constructors (TaskSecondary.cpp) don't set `m_fHeadingOffset`, and
Android's don't either. `ProcessPed`'s first frame works it out from the entity's heading, but a script's
`TASK_PICK_UP_OBJECT` gives the task, and `IS_CHAR_HOLDING_OBJECT` and `CPedIntelligence::ProcessAfterPreRender` call
`SetPedPosition` in the same frame. So the object was first placed turned by whatever float the task pool's slot held,
and `ProcessPed` then kept that turn as the offset. Without a fill, as on PC, DRIV2's hold tasks read old floats such as
0.5, 1, 2.1, -2,500 and 2^45 radians.

**Fix.** Under `GTA_FIXES` both constructors set `m_fHeadingOffset` to 0, as the third does.

**Checked.** See the PR: DRIV2 with the three fills, with and without the fix, and the old floats read without a fill.
