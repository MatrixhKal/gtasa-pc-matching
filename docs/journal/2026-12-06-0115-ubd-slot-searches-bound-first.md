# 2026-12-06: PC's slot searches read past full tables, which clang 22/23 and gcc 16 miscompile (GTA_FIXES, ubD)

After hairC found #5338's crash (`CMenuSystem::SwitchOffMenu` reads `MenuInUse[2]` before its bound test, and clang 22
and 23 drop the test), ubD looked for the same kind of undefined behaviour elsewhere in src/, before users' newer
compilers find it. The matching builds don't define `GTA_FIXES`, so their bytes are unchanged.

**Done.**
- A static sweep of src/Game and src/RenderWare: a script for conditions that index an array before testing the
  index's bound in the same `&&`/`||` chain (40 hits: 16 slot searches that read one past a full table, 3 more in MenuSystem.cpp for #5349, the rest false), the loops that walk one past an array, and clang 23's
  and gcc 16's warnings (`-Warray-bounds`, `-Wtautological-*`, `-Wshift-count-*`, `-Waggressive-loop-optimizations`,
  `-Wnull-dereference`). The port already builds with `-fno-strict-aliasing`.
- Which ones the compilers exploit: each site compiled as is and with its test swapped, clang 23 and gcc 16 at -O3,
  and the code read. Small probes first showed the shapes: clang 23 bounds a loop by a *global* array's size (the
  #5338 shape), gcc 16 also by a *member* array's.
- x86-64 headless null-renderer ports built with clang 21 (the nix shell's), clang 23 (-O3, `-fstack-protector-strong`,
  as #5338's reporter), clang 23 with the fixes, clang 23 with `-fno-delete-null-pointer-checks -fwrapv`, and clang 23
  with UBSan. A scratch block filled each table past full in one frame through the game's own Add function, from fpsF's
  "Los Sepulcros" save:

  | table (size) | clang 21 | clang 23 | clang 23, fixed |
  |---|---|---|---|
  | explosions (16) | 16 of 24 added | SIGSEGV in AddExplosion | 16 of 24 |
  | projectiles (32) | 32 of 40 | SIGSEGV (CWorld::Add from AddProjectile) | 32 of 40 |
  | shots (100) | 100 of 120 | all 120 "added" (past the table) | 100 of 120 |
  | bullets (8) | 8 of 16 | all 16 "added" | 8 of 16 |
  | radar traces (175, 115 used) | 60 handles, then -1 | 200 handles, SIGSEGV in CHud::DrawRadar | 60, then -1 |
  | previous briefs (20), 30 added | the table rotates | 861 of the 1024 bytes after it overwritten (TheText) | 0 bytes |

- UBSan (clang 23, x86-64) on a new game, fpsF's save in CJ's house, the barber (12 items) with a save, the save loaded back,
  TransFender (hairB's carmod), SWEET1 through #5342's hook: nothing new beyond sanA's list (#4427) and the sites above;
  it reports `PreviousBriefs` written at 21 and 23 and `gaExplosion[16]`.

**Fixes** (each `#if defined(GTA_FIXES)`, PC's line in `#else`; the bound tested first, so a full table behaves as PC's):
- weapons: `CBulletInfo::AddBullet`, `CExplosion::AddExplosion`, `CProjectileInfo::AddProjectile`, `CShotInfo::AddShot`;
- `CMessages::AddToPreviousBriefArray`, `CRadar::SetCoordBlip`, `CRadar::SetEntityBlip`;
- the script spheres, effect systems, search lights and checkpoints, `CGarage::NeatlyLineUpStoredCars`,
  `CPathFind::AddInteriorLink`, `CStreaming::LoadCdDirectory`, `CVehicleModelInfo::GetNumRemaps` (gcc 16 counts at
  most three of four paint jobs);
- the bouncing-panel loops that walk a fourth panel into `ChassisDoor`: `CPlane::ProcessFlyingCarStuff` (gcc 16 gives
  every damaged part off the first two panels the third panel's index), `CPlane::VehicleDamage`,
  `CAutomobile::FixPanel`.

**Learned.**
- `-fno-delete-null-pointer-checks -fwrapv` doesn't stop this family: the clang 23 build with them overwrote TheText
  the same way and crashed the same way on full explosion, projectile and blip tables. The out-of-bounds read is what
  the compiler uses, and no flag turns that off.
- Not every read past an array is exploited: clang bounds loops only by whole objects (globals, locals), so the member
  arrays' reads stay PC's behaviour under clang; gcc uses member arrays' sizes too. Enum values outside their range
  (`AnimationId` -1, `AssocGroupId` 128-133) are only folded with `-fstrict-enums`, which the port doesn't pass.
- gcc 16 doesn't build the port: TaskSeekEntity.h's templates are an "instantiating erroneous template" error even with
  `-Wno-template-body`, and the x86-64 `InterlockedIncrement(long volatile *)` overloads in port/linux/include/windows.h
  conflict as C functions.
