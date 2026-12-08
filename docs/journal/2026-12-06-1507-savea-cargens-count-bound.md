# 2026-12-06: CARGENERATORS' load bounds the generators' count (GTA_FIXES)

A memory-safety fix of PC's own code for #4427: a value from the save used as a count or an index with no test. The matching builds don't define `GTA_FIXES`, so their bytes are unchanged.

**PC.** `CTheCarGenerators::Load` reads `NumOfCarGenerators` (an `Int32`) and loops that many times with a 16-bit counter, testing each record's slot but not the count. A count past 65,535 never ends the loop; before that, each read past the file's end is the reader's recursion. Each generator's `LatestCarID` (its last car's vehicle handle) is later given to `GetAt` in `CCarGenerator::Process`, which tests no slot.

**Fix.** A count past `NUM_CAR_GENERATORS` (500) is set to 0 and fails the load, as a read error does. A last car whose handle is past the vehicle pool is none (-1); PC saves no vehicles, so the handle only names a slot of the game that loads it.

**Measured** with a scratch fuzzer (the x86-64 headless null-renderer port, clang-23, ASan+UBSan, `setarch -R`): every read of fpsF's `GTASAsf3.b` was traced (32,553 reads from 409 call sites); each count or index field was set to 0, 1, its value +-1, its array's size and one more, -1, 0x7fffffff, 0x80000000 and random values, other records' words to 0x7fffffff/0x80000000 and bytes to 0xff, plus random bytes in every block; the checksum fixed and the save loaded for 150 frames. The pull request has the table.

**Real saves load as before.** The 19 saves of fpsF's playthrough, loaded by the port built without and with the fix (both `-ftrivial-auto-var-init=zero`, so padding compares): the re-save on the first frame is the same byte for byte but for its time stamp and checksum, and initA's fixed-frame log (the random number, peds, vehicles, objects and scripts) is the same for 300 frames.
