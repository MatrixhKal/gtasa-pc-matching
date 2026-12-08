# 2026-12-07: CREATE_GROUP writes nothing when the 8 ped groups are full (fullA, #4427)

Part of #4427: one of the full-pool cases eeA listed in #5473 (a finder that answers 0, -1 or NULL when full, with
callers that don't check).

**Done.** Read the finder and every caller, with Android's forms; read main.scm's and script.img's sources (Almamu's
sa_scm_sources) for the commands that fill the table; measured. A scratch tree of origin/main 814d6fea8 with fixDiff's mission kit (#5342's hook) and a logger of my own (not committed): the x86-64 headless null-renderer Linux port (clang 23 -O3), from fpsF's "Los Sepulcros" save. fixDiff's 68 missions each started from its trigger with cutscenes skipped, at a fixed 30 fps, for 300 s and again (another seed) for 900 s of game time. The logger kept each table's peak and counted every refusal. Then a switch made the finder answer "full" from the mission's start, and the 68 missions ran 300 s with PC's code and with the fix. (MTBIKER crashes at its start under the hook with or without any of this, so it's left out.) The layouts are PC's from the matching exe's symbols (`build/gta_sa.symbols.txt` of the old matching build) and the ports' from `nm` of an i386 build (the nix shell) and of the x86-64 scratch build.

**Learned.**

`CPedGroups::AddGroup` returns -1 when all 8 groups are taken (the player's, the gangs' random groups and the missions'). `CPedGroupPlacer`'s three callers test it; `COMMAND_CREATE_GROUP` doesn't, and goes on with `ms_groups[-1]`: `SetDefaultTaskAllocatorType` (which also runs `ComputeDefaultTasks`, deleting whatever the [-1] group's default task pairs point to) and `SetGroupCreatedBy`, then `GetNewUniqueScriptThingIndex(-1)`, which adds 1 to `ScriptReferenceIndex[-1]`. Android's code is the same. The script gets -1 either way (the reference index ORed with -1).

Where the bad write lands:

- **PC 1.0:** `ms_groups` is at 0xc09920, 0x2d4 bytes a group, so [-1] is 0xc0964c-0xc0991f. Its default task allocator pointer (+0x2bc) is 0xc09908, **`ms_followAnyMeansAllocator`'s vtable pointer**, and its created-by byte (+0x2d0) is 0xc0991c, the low byte of **`ms_sitInLeaderCarAllocator`'s**. The next group with either allocator calls through a broken vtable. `ScriptReferenceIndex[-1]` is 0xc098ce, the top half of PedGeometryAnalyser.cpp's `unk_c098cc`.
- **i386 Linux port:** the allocator pointer lands on `CPedShelterAttractor::ms_displacements`, the created-by byte on `gs_iNumWorldProcessLineOfSightUnCached`, and `ScriptReferenceIndex[-1]` on `ms_activeGroups[6-7]`, so group 6 is marked in use.
- **x86-64 Linux port:** [-1] is the 1184 bytes before 0x91ad60 (`gs_iNumWorldProcessLineOfSightUnCached`, `pNastyClump`, `unk_c09898` and more); `ScriptReferenceIndex[-1]` is padding.

Measured:

- Peak: 5 of 8 groups (WUZI1), 4 of them not the missions'. Over 136 runs, never full.
- The scripts: 30 `CREATE_GROUP` lines in 9 scripts. MUSIC5 makes a new group for each wave without removing the last one, but `CPedGroups::Process` removes a group once it has no members, so those don't pile up (MUSIC5's peak was 3). Filling all 8 would take a mission's groups on top of several gangs' random groups and the player's.
- Forced full (only `CREATE_GROUP` refused): 2 missions called it after the force, MUSIC5 and RYDER2. **PC's code crashed at once (SIGSEGV) in both; with the fix both ran their 300 s.**

**The change.** `CREATE_GROUP` tests the index: on -1 nothing is written, the script gets -1 as it did, and -1 isn't added to the mission's cleanup. The group commands that test the index (most of them) skip it. `GET_GROUP_MEMBER` doesn't test it and reads `ms_groups[-1]`, as PC does for any unknown handle; that's left as it is. `CPlayerPed`'s `AddGroup` (the player's own group) isn't changed.

**Decided.** Pool sizes are unchanged. eeA's other cases are in their own pull requests (one per family); the list and
`LinkEntryExit`'s `uint8` flags (PC's own: its `GetEntryExitIndex` reads both as bytes and `LinkEntryExit` pushes 0) are in
fullA's results comment on #4427.

**Next.** None from this.
