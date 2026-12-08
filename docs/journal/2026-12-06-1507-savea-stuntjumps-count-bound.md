# 2026-12-06: STUNTJUMPS' load bounds the jumps' count (GTA_FIXES)

A memory-safety fix of PC's own code for #4427: a value from the save used as a count or an index with no test. The matching builds don't define `GTA_FIXES`, so their bytes are unchanged.

**PC.** `CStuntJumpManager::Load` reads `m_iNumJumps` and loads that many jumps into what `mp_poolStuntJumps->New()` gives, with no test; past the pool's 256 `New` returns NULL and the read writes through it.

**Fix.** A count past `NUM_STUNT_JUMPS` fails the load, as a read error does, as does a `New` that gives NULL.

**Measured** with a scratch fuzzer (the x86-64 headless null-renderer port, clang-23, ASan+UBSan, `setarch -R`): every read of fpsF's `GTASAsf3.b` was traced (32,553 reads from 409 call sites); each count or index field was set to 0, 1, its value +-1, its array's size and one more, -1, 0x7fffffff, 0x80000000 and random values, other records' words to 0x7fffffff/0x80000000 and bytes to 0xff, plus random bytes in every block; the checksum fixed and the save loaded for 150 frames. The pull request has the table.

**Real saves load as before.** The 19 saves of fpsF's playthrough, loaded by the port built without and with the fix (both `-ftrivial-auto-var-init=zero`, so padding compares): the re-save on the first frame is the same byte for byte but for its time stamp and checksum, and initA's fixed-frame log (the random number, peds, vehicles, objects and scripts) is the same for 300 frames.
