# 2026-12-06: the stealable objects' list overflows into the interior manager's entry exit (GTA_FIXES, soakD, #4427)

A memory overwrite in PC's own code, found by a soak run of the Linux port (#4427, soakD). The matching builds don't
define `GTA_FIXES`, so their bytes are unchanged.

**Found.** soakD's interior run (the player taken in and out of interiors by script, `SET_AREA_VISIBLE`, `LOAD_SCENE`
and `SET_CHAR_COORDINATES`, every few seconds) crashed in `Interior_c::Init`, reading `g_interiorMan.m_pEntryExit->rect`
through a pointer made of two floats. A per-frame watch of `InteriorManager_c` showed `m_numStealableObjects` at 35 and
`m_pEntryExit` overwritten in the same frame. ASan didn't see it: the writes stay inside `g_interiorMan`.

**Cause.** `Interior_c::PlaceObject` (PC 5934e0) appends each new stealable object to
`g_interiorMan.m_stealableInfos[32]` with no bound (593814-593882: `imul $0x1c` on the count at 0xbb3a18 and stores at
0xbb3a1c + 28 n). The count goes back to 0 only in `SetEntryExitPtr`, when the player goes through an entry exit to a
different one, so every interior furnished in between adds to it. The 33rd entry's `pEntity` lands on `m_pedsAlive`
and its `pos.y` on `m_pEntryExit` (0xbb3dac), which `Interior_c::Init` reads (593c65) for the next interior's seed.
`Interior_c::Init`'s own list beside it, `m_stealInfoSetupIds[64]`, is bounded. Android's is the same.

**Fix.** Under `GTA_FIXES`, an object past the end isn't added. It's then in no list, which `PlaceObject` already
handles: it's placed and can be taken, but isn't remembered as stolen.

**Checked.** See the PR. With the list emptied at each entry, as going through a door does, it peaked at 9 objects in
1593 entries. So doors alone don't reach 33; moves into interiors that skip the entry exit code (a script's, or the
soak's) do.
