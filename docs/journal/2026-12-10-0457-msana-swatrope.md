# 2026-12-10: CREATE_SWAT_ROPE clears the space around its own ped (msanA, #4427)

**Done.** msanA's MemorySanitizer sweep found `CREATE_SWAT_ROPE` (script7.cpp) passing `TempCoors` to
`ClearSpaceForMissionEntity` without setting it, in DRUGS4 (Reuniting the Families, the SWAT men on the bridge). The
stack variable held whatever an earlier command of `ProcessCommands1200To1299`'s frame left in it, or garbage, so PC
cleared cars and objects off some other spot and not the swat ped's. Android sets it to the ped's position first, as
the other `CREATE_` commands do; ported.

**Learned.** A read of stack garbage differs between builds and compilers: it's one place where two builds of the same
source can play a mission differently.

**Checked.** The report is gone in DRUGS4.
