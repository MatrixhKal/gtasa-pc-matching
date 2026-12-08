# 2026-12-07: the replay's saved camera is freed as the array it was allocated as (repA, #4427)

Part of #4427: the instant replay on the 64-bit builds, repA. The run matrix and the other causes are in repA's results
comment on #4427.

**Done.** Replays were recorded, played to the end and loaded from `replay.rep` on the i386 and x86-64 ports built
with `GTASA_PORT_SANITIZE` (ASan+UBSan).

**Learned.** Every replay ended in an AddressSanitizer report, on both builds, recorded or loaded:
`alloc-dealloc-mismatch (operator new [] vs operator delete)`. `CReplay::StoreStuffInMem` copies `TheCamera` into
`pStoredCam = new uint8[sizeof(CCamera)]`, and `RestoreStuffFromMem` frees it with a plain `delete`. Only `delete[]`
may free an array `new[]` made. MSVC's runtime happens to tolerate it, but it's undefined behaviour on every
compiler.

| ASan builds, a replay played to its end | i386 | x86-64 |
|---|---|---|
| main | alloc-dealloc-mismatch in `RestoreStuffFromMem` | the same |
| this change | none | none |

The state after the replay was the same as before it in every run: the player's position, wanted level, vehicle,
weapon and money, the vehicle and ped counts, and the weather. The clock was one minute on, as PC's
`++StoredGameClockMinutes` makes it.

**Decided.** `delete[] pStoredCam`. Nothing else changes.

**Next.** The other causes are in their own pull requests.
