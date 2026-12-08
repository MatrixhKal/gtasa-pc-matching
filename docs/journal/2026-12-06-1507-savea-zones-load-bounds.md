# 2026-12-06: ZONES' load bounds the level, the counts, the zones' infos and levels and the infos' population types (GTA_FIXES)

A memory-safety fix of PC's own code for #4427: a value from the save used as a count or an index with no test. The matching builds don't define `GTA_FIXES`, so their bytes are unchanged.

**PC.** `CTheZones::Load` reads `m_CurrLevel` and the three counts straight into the globals and loops over them, and takes each zone's info index and level and each info's population type as they are. A broken or edited save wrote past `ZoneInfoArray`, `NavigationZoneArray` and `MapZoneArray`, and later lookups (`GetZoneInfo`, the gang wars, the population cycle's tables) read past them.

**Fix.** The level and counts go to locals first. A level past `MAX_LEVELS`, a count past its array, a zone whose info is past the infos or whose level is past `MAX_LEVELS`, or an info whose population type is past `POPCYCLE_ZONETYPES` fails the load, as a read error does; the bad value is set to a valid one first, since PC leaves the arrays as the load left them.

**Measured** with a scratch fuzzer (the x86-64 headless null-renderer port, clang-23, ASan+UBSan, `setarch -R`): every read of fpsF's `GTASAsf3.b` was traced (32,553 reads from 409 call sites); each count or index field was set to 0, 1, its value +-1, its array's size and one more, -1, 0x7fffffff, 0x80000000 and random values, other records' words to 0x7fffffff/0x80000000 and bytes to 0xff, plus random bytes in every block; the checksum fixed and the save loaded for 150 frames. The pull request has the table.

**Real saves load as before.** The 19 saves of fpsF's playthrough, loaded by the port built without and with the fix (both `-ftrivial-auto-var-init=zero`, so padding compares): the re-save on the first frame is the same byte for byte but for its time stamp and checksum, and initA's fixed-frame log (the random number, peds, vehicles, objects and scripts) is the same for 300 frames.
