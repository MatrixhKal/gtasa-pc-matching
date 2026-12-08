# 2026-12-05: a pool lookup of the scripts' -1 handle gives no entity (GTA_FIXES, ubB, #4427)

A memory-safety fix of PC's own code, found by sanA's sanitizer run of the Linux port (#4427, comment 7442154497,
(b) 3). The matching builds don't define `GTA_FIXES`, so their bytes are unchanged.

**Done.** `CPool::GetAt` (Templates/Pool.h) turns a handle into an entity: the slot is the handle's upper bits, and the
slot's flag byte must equal the handle's low byte. The scripts keep -1 as the handle of no entity (a car or ped that
was never made, or is gone), and PC has no test for it, as Pool.h already noted. For -1 the slot is -1, so PC reads the
byte before the flags' block, and if that byte is 0xff it returns `&m_aStorage[-1]`, a pointer before the storage,
as an entity. ASan reported the read as a heap-buffer-overflow from `CUpsideDownCarCheck::UpdateTimers`
(script.cpp, every frame for each unused upside-down-car check) and from the 400-499 commands (script2.cpp's
`MARK_CHAR_AS_NO_LONGER_NEEDED`).

The callers use what it returns: `UpdateTimers` reads the "car", and `MARK_CHAR_AS_NO_LONGER_NEEDED` and its car and
object siblings hand it to `CTheScripts::CleanUpThisPed`/`Vehicle`/`Object`, which write to it. What the byte holds
depends on the allocator: glibc and PC's heap keep a block header there whose last byte is 0 for blocks this small, but
an allocator that keeps no header in front of small blocks (macOS's) puts the last byte of another block there.

Under `GTA_FIXES` a negative handle gives NULL, as Android's `GetAt` has it (`index >= 0 &&`).

**Checked.** See the PR: sanA's scenarios on the i386 headless ASan build, PC's path against the fix.
