# 2026-12-06: a save's load stops at the file's end instead of recursing (GTA_FIXES)

A memory-safety fix of PC's own code for #4427: a value from the save used as a count or an index with no test. The matching builds don't define `GTA_FIXES`, so their bytes are unchanged.

**PC.** `CGenericGameStorage::LoadDataFromWorkBuffer`, on a read longer than what's left of the work buffer, reads the rest, loads the next piece and calls itself for what's left. It takes what's left as `SAVE_WORK_BUFFER_SIZE - ms_WorkBufferPos`, but a save is 202,752 bytes: three 51,200-byte pieces and a last one of 49,152, so in the last piece it's 2,048 bytes too many. A read past the file's end (which any count from a broken save asks for) then finds `LoadWorkBuffer` failing, ignores it, and calls itself with the same size forever, a stack overflow. A read longer than a whole piece also copied past `ms_WorkBuffer`.

**Fix.** What's left is `ms_WorkBufferSize - ms_WorkBufferPos` (the piece's own size), a read goes on piece by piece, and a piece that can't be loaded fails the load (`ms_bFailed`), so the read returns false and `GenericLoad` reports the block. For every read PC's saves make the two sizes agree until the last piece's end, so a good save reads the same bytes.

**Measured** with a scratch fuzzer (the x86-64 headless null-renderer port, clang-23, ASan+UBSan, `setarch -R`): every read of fpsF's `GTASAsf3.b` was traced (32,553 reads from 409 call sites); each count or index field was set to 0, 1, its value +-1, its array's size and one more, -1, 0x7fffffff, 0x80000000 and random values, other records' words to 0x7fffffff/0x80000000 and bytes to 0xff, plus random bytes in every block; the checksum fixed and the save loaded for 150 frames. The pull request has the table.

**Real saves load as before.** The 19 saves of fpsF's playthrough, loaded by the port built without and with the fix (both `-ftrivial-auto-var-init=zero`, so padding compares): the re-save on the first frame is the same byte for byte but for its time stamp and checksum, and initA's fixed-frame log (the random number, peds, vehicles, objects and scripts) is the same for 300 frames.
