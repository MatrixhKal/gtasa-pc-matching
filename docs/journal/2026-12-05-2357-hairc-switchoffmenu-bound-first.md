# 2026-12-05: the barber's crash (#5338) was SwitchOffMenu's read past MenuInUse, under clang 23 (GTA_FIXES, hairC)

The #5338 reporter's x86-64 port crashed in `CMenuSystem::Process` at Reece's, during Ryder's INTRO2, at the same offset
(0x22d18b) twice, and not in a build with debug symbols. hairA and hairB couldn't make it crash; both built with the nix
shell's clang 21. The matching builds don't define `GTA_FIXES`, so their bytes are unchanged.

**Done.**
- Built d4084e9e5 (the reporter's commit) for x86-64 in several ways and matched the backtrace's seven return addresses.
  The nix shell's clang 21 with no build type isn't -O0: the wrapper's fortify hardening adds -O2, so it is the same
  binary as RelWithDebInfo. Without the hardening, no build type is -O0, and its code is far bigger than the reporter's.
  The system's clang 23 (23.1.6), Release (-O3) and `-fstack-protector-strong` (with Vulkan and SDL2, as the reporter's)
  matches every one of the reporter's addresses exactly, 0x2000 higher (`.text` starts a page later with nix's
  libraries). clang 22 doesn't match; nor does clang 23 without the stack protector.
- In that build 0x22d18b is `movzbl 0x40(%rax),%eax`, Process+0x14b: the load of `MenuNumber[id]->type` in `Display`
  (MenuSystem.cpp:315), inlined from Process's `Display(CurrentMenuInUse, true)` (:143), with `id` CurrentMenuInUse.
- **Cause.** `SwitchOffMenu` finds the new current menu with
  `while (!MenuInUse[CurrentMenuInUse] && CurrentMenuInUse < MAX_NUM_MENUS)`. With no menu left in use, it reads
  `MenuInUse[2]`, past the array, before the bound test. That read is undefined behaviour, so clang 22 and 23 (at -O2
  and -O3) take the index as always in bounds there: they drop the bound test and the `== MAX_NUM_MENUS` reset, and
  compile the loop as a scan for the first byte that isn't 0 after `MenuInUse`. In the x86-64 port that is
  `num_menus_in_use` (0), padding, then the low byte of `MenuNumber[0]`, the pointer just deleted: CurrentMenuInUse
  becomes 15. The next menu (id 0) sets `MenuInUse[0]`, and on its first frame `CHud::Draw`'s Process finds
  `MenuInUse[15]` (that pointer's low byte) set and reads `MenuNumber[15]`, 0x78 bytes into `.bss` past the array
  (`gRadarTextures`' slots), as a menu. clang 21 keeps the bound (`MenuInUse[0] ? 0 : MenuInUse[1] ? 1 : 0`), and -O0
  (CMake's Debug, the reporter's build with symbols) compiles the loop as written. Both are fine.
- **Reproduced** with clang 23's MenuSystem.o linked into the hook build (`-O3`, headless, scene hook with #5342,
  hairA's INTRO2 drive from the "In the beginning" save): CJ in Reece's chair, CROSS to preview the first cut. The
  barber's script deletes the list (CurrentMenuInUse 0 to 15), makes the "buy it?" menu, and that menu's first frame
  crashed with the reporter's backtrace: SIGSEGV at Process+331, `rdi` 15, `rax` 0x00000c2a00000c29 (two radar texture
  slots). The same run with clang 21's object, or with the fixed source under clang 23: no crash, CurrentMenuInUse stays
  0, and all six cuts go through.
- **Fix** (`GTA_FIXES`): the bound is tested before the read, in SwitchOffMenu's loop and in the same loop in
  `InputStandardMenu` (which clang 23 happened to keep bounded). With it, clang 23 compiles SwitchOffMenu's loop to
  `CurrentMenuInUse = !MenuInUse[0] && MenuInUse[1]`.
- Almamu's review of hairB's CreateNewMenu change: with both slots in use, a new menu now gets `MENU_NONE` (157 as the
  `uint8` it returns), decided before the `new`, and the game says why on stderr (the first ten times, as
  `CWorld::GetIsLineOfSightClear`'s message does: the pause map's legend menu asks again each frame). Every function
  that the scripts and the pause map call with an id (SwitchOffMenu, CheckForAccept, CheckForSelected,
  SetActiveMenuItem, ActivateOneItem, HighlightOneItem, InsertMenu, InsertOneMenuItemWithNumber, SetColumnWidth,
  SetColumnOrientation, GetCarColourFromGrid) leaves an id past the arrays alone. Process only gets MENU_NONE (as such)
  or the pause map's own menu id, which the pause map checks first.

**Learned.** The nix shell's clang wrapper adds -O2 when no build type is given (fortify hardening), and nix's clang
is 21 while distributions have 22 and 23. A port bug that is undefined behaviour PC got away with may show only with a
newer clang. A backtrace's return-address gaps can find the reporter's compiler, version and flags.

**Next.** The reporter tests the PR's branch. The gyms' missing `DELETE_MENU` is the data's own (#5055's ground).
