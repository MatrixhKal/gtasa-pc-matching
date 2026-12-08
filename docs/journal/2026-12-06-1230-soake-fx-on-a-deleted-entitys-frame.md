# 2026-12-06: effects made on a deleted car don't read its freed frame (GTA_FIXES, soakE, #4427)

A memory-safety fix of PC's own code, found by soakE's sanitizer run of the Linux port (#4427). The matching builds
don't define `GTA_FIXES`, so their bytes are unchanged. It extends ubA's fix for effects on a ped's bone (#5336,
`2026-12-05-1829-uba-fx-on-a-removed-peds-bone.md`) to the entity's own matrix.

**Found.** The vigilante and firefighter soak (COPCAR and FIRETRU in turn, the criminals' cars blown up by the
player, fpsF's "End Of The Line" save, x86-64 headless ASan+UBSan build) reported heap-use-after-free reads in
`RwMatrixMultiply` and `MatrixMultiply`, from `FxSystem_c::GetCompositeMatrix` in `FxSystem_c::Update`, in each of
three runs. The memory was a RenderWare frame free-list block, freed when the last frame in it went (a civilian ped
removed by `CPopulation::ManagePopulation`). A scratch probe in `CEntity::DeleteRwObject` listed the systems whose
parent matrix was one of the frames being destroyed: 4,208 in a 575 s run, 4,062 of them `explosion_medium`, already
killed (`PlayAndKill`) and still playing, on the root frame's modelling matrix of a criminal's car; the rest were
cars' `fire_car` and `overheat_car`, objects' 2d effect particles and gunshots' smoke.

**Cause.** `CExplosion::AddExplosion` makes a car's explosion effect on the car's own matrix (`GetRwMatrix`, the
root frame's `modelling`), and a helicopter's or boat's likewise; `Fx_c::TriggerGunshot` does the same with the
shooter's. The effect plays for a few seconds. When the car is deleted in that time, `CEntity::DeleteRwObject`
destroys its frames, and the effect goes on multiplying by the freed matrix each frame. On PC the frame goes back to
RenderWare's free list, so the effect reads whatever frame takes the slot next, or a freed block. Android has the same
code.

**Fix.** Under `GTA_FIXES`, `CEntity::DeleteRwObject` calls `FxManager_c::DetachFromMatrices` (ubA's) with the
entity's own matrix before it destroys the model, for atomics and clumps alike. Every system made on it takes its
own copy (`CopyParentMatrix`) and finishes where the car was.

**Checked.** See the PR.
