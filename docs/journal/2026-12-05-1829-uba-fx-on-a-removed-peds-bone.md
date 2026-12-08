# 2026-12-05: effects on a removed ped's bone don't read its freed matrices (GTA_FIXES, ubA, #4427)

A memory-safety fix of PC's own code, found by sanA's sanitizer run of the Linux port (#4427, comment 7442154497, (b) 2).
The matching builds don't define `GTA_FIXES`, so their bytes are unchanged.

**Done.** `FxSystem_c::AttachToBone` points a system's parent matrix into the clump's HAnim matrix array. The gang
leader's and followers' ambient task (TaskGangs.cpp) does it for its "exhale", and so does the script command
`ATTACH_FX_SYSTEM_TO_CHAR_BONE`. Each frame, `FxSystem_c::Update` (`GetCompositeMatrix`) and the particles that use
the parent multiply by that matrix. Nothing detaches the system when the ped goes, though. When `CPopulation` removes
a gang member while its exhale plays, `CEntity::DeleteRwObject` destroys the clump and frees the HAnim matrices
(`RpHAnimHierarchyDestroy`), and the effect goes on reading them. ASan reported that as a heap-use-after-free in
`RwMatrixMultiply` from `FxManager_c::Update`. PC gets away with it because its allocator keeps the block mapped. A
port with a guard-page allocator, or one that hands the block to something else, would read garbage or fault. Android
has the same code.

Under `GTA_FIXES`, `CEntity::DeleteRwObject` calls a new `FxManager_c::DetachFromMatrices` with a skinned clump's
matrix array before it destroys the clump. Every system whose parent matrix is in that array then takes its own copy
(`CopyParentMatrix`). That's what the game already does for the systems whose parent matrix doesn't outlive them:
the molotov's flame, the planes' jet thrust, the tank's fire and the swimming ripples. The effect finishes where the
head was, and its copy is freed with it (`~FxSystem_c`). This covers every path that destroys the clump: removal,
`Undress` and a model change.

**Checked.** In a scratch tree, with a test block that isn't committed: fpsF's "Los Sepulcros" save, a Grove Street
ped (model 105) made beside the player, an exhale started on its head bone as the gang task does, and the ped deleted
the next frame, five times. The i386 headless ASan build had a runtime switch for the fix. On PC's path, ASan reported
13 heap-use-after-free reads in `FxSystem_c::GetCompositeMatrix` / `RwMatrixMultiply` of memory freed by
`RpHAnimHierarchyDestroy` from `CEntity::DeleteRwObject`. With the fix it reported none. sanA's play scenarios
(driving with a wanted level and on foot, at 30 and 140 fps, and a new game, about 5 minutes each) also run clean
with the fix.
