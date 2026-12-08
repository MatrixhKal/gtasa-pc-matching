# 2026-12-06: POOLS' load bounds the player's clothes and wanted level (GTA_FIXES)

A memory-safety fix of PC's own code for #4427: a value from the save used as a count or an index with no test. The matching builds don't define `GTA_FIXES`, so their bytes are unchanged.

**PC.** `CPlayerPedDataSaveStructure::Extract` copies the player's clothes description (10 model keys, 18 texture keys) and wanted level from the save. When the player is dressed, `CClothesBuilder::RequestGeometry` and `RequestTexture` look each key up in player.img's directory and request whatever `FindItem` left in `posn` and `size` even when it found nothing, so a key that isn't there streamed garbage and `BlendGeometry` crashed on a clump with no atomics.

**Fix.** The load fails, as a read error does, when a clothes key isn't in player.img's directory (read there as `CreateSkinnedClump` reads it) or the wanted level is past `WANTED_LEVEL6`; the player keeps what he has. The check is a new `CClothesBuilder::AreClothesKeysInImage`, under `GTA_FIXES`, as the directory is that file's static.

**Measured** with a scratch fuzzer (the x86-64 headless null-renderer port, clang-23, ASan+UBSan, `setarch -R`): every read of fpsF's `GTASAsf3.b` was traced (32,553 reads from 409 call sites); each count or index field was set to 0, 1, its value +-1, its array's size and one more, -1, 0x7fffffff, 0x80000000 and random values, other records' words to 0x7fffffff/0x80000000 and bytes to 0xff, plus random bytes in every block; the checksum fixed and the save loaded for 150 frames. The pull request has the table.

**Real saves load as before.** The 19 saves of fpsF's playthrough, loaded by the port built without and with the fix (both `-ftrivial-auto-var-init=zero`, so padding compares): the re-save on the first frame is the same byte for byte but for its time stamp and checksum, and initA's fixed-frame log (the random number, peds, vehicles, objects and scripts) is the same for 300 frames.
