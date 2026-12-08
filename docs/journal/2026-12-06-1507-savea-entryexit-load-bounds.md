# 2026-12-06: ENTRYEXIT's load bounds the stack's depth and the entry exits' indexes (GTA_FIXES)

A memory-safety fix of PC's own code for #4427: a value from the save used as a count or an index with no test. The matching builds don't define `GTA_FIXES`, so their bytes are unchanged.

**PC.** `CEntryExitManager::Load` reads `ms_entryExitStackPosn` and that many pool indexes into `ms_entryExitStack` (4), then a list of index, flags and link index ended by -1, each index going to `GetSlot` with no test. fixH's #5391 bounded the stack's push and noted the load's count as left. A broken or edited save wrote past the stack and read the pool's flags past their end; a list with no -1 read on past the file.

**Fix.** A depth past `ENTRYEXIT_STACK_SIZE` or a stack entry that isn't in the pool fails the load, as a read error does. A listed index past the pool is skipped, a link past it is none, and the list ends where the file does.

**Measured** with a scratch fuzzer (the x86-64 headless null-renderer port, clang-23, ASan+UBSan, `setarch -R`): every read of fpsF's `GTASAsf3.b` was traced (32,553 reads from 409 call sites); each count or index field was set to 0, 1, its value +-1, its array's size and one more, -1, 0x7fffffff, 0x80000000 and random values, other records' words to 0x7fffffff/0x80000000 and bytes to 0xff, plus random bytes in every block; the checksum fixed and the save loaded for 150 frames. The pull request has the table.

**Real saves load as before.** The 19 saves of fpsF's playthrough, loaded by the port built without and with the fix (both `-ftrivial-auto-var-init=zero`, so padding compares): the re-save on the first frame is the same byte for byte but for its time stamp and checksum, and initA's fixed-frame log (the random number, peds, vehicles, objects and scripts) is the same for 300 frames.
