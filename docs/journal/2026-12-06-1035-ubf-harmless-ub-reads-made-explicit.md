# 2026-12-06: the "harmless" undefined reads read what PC reads, by name (GTA_FIXES, ubF, #4427)

Earlier sanitizer and soak runs (#4427: sanA, ubB, ubC, ubE, soakC) left some of PC's undefined reads alone as
harmless: PC reads a neighbour that is always there. #5338 and #5349 showed such a read can turn into a crash once clang
22 or 23 uses the undefined behaviour, so each one was checked with the newer compilers and then made defined. The
matching builds don't define `GTA_FIXES`, so their bytes are unchanged.

**Sites.** `m_aSpecialHydraulicData[-1]` in `CAutomobile::ProcessControl`'s hydraulic damping; `bMoreSkidMarks` read
before it's set; the melee combo sets -4 and -3 (idle and move) in `CTaskSimpleFight` (`ProcessPed`'s reference,
`ChooseAttackPlayer`, `ChooseAttackAI`, `FindTargetOnGround`); `pPassengers[-1]` at six car-door sites (TaskCar.cpp,
TaskCarAccessories.cpp); `m_tasksSecondary[-1]` in `CTaskComplexBeInGroup::MonitorSecondaryGroupTask`; `CPathFind::Init`'s
writes to index 64-71 of two 64-entry arrays; `1 << -1` in `CPedModelInfo::CanPedDriveCars`; `1 << 31` in RenderWare's
bameshop.c.

**Compilers.** Each unit was compiled as the port compiles it (its compile command, i386 and x86-64) by clang 21, 22
and 23 and gcc 16 at -O2 and -O3, once with PC's code and once with the fix, and the changed functions were compared.
None of them removes a test, shortens a loop or folds a branch at these sites: every one still loads the index -1, -3 or
-4 and writes all 72 entries of `CPathFind::Init`'s loop (gcc as two `memset`s over the same bytes). The two shifts
compile to the same code either way. The exception is `bMoreSkidMarks`: every compiler builds the wheel's particle
flags as `bloody + 2 * bMoreSkidMarks`, which only works for a bool of 0 or 1, where cl tests the byte.

**Why fix them anyway.** The port's .bss isn't PC's, so a read before a table finds other neighbours there:
`m_aComboData[-4]` is `CFormation`'s tables in the x86-64 port and DefaultPCSaveFileName's characters on PC. And the
next compiler may use what these don't yet. The fixes read what PC reads, by name (`pDriver` for `pPassengers[-1]`,
`m_tasks[TASK_PRIORITY_DEFAULT]` for `m_tasksSecondary[-1]`, bit 31 for the shift by -1, false for the hydraulic test,
whose neighbours on PC are never above 0.5). Where PC's bytes are the user's save path (the combo flags), Android's 0 is
used; that value only feeds a move that `StartAnim` ignores for those commands.

**Checked.** The x86-64 headless port (clang 23, -O3) built twice, with PC's code at these sites and with the fixes, ran
six 5-minute scenarios from fpsF's save at a fixed 30 fps time step (a gym fight, on foot at wanted 2, lowriders in
traffic, every vehicle model, gang recruits and wars, soakC's door probe). The sites were reached (counters in both
builds), and rand, every ped, vehicle and object, the audio, Im2D, Im3D and the scripts hashed the same in every frame.
