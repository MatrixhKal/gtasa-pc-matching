# 2026-12-07: a new fire's removal distance starts at 60 m, not its slot's last fire's (GTA_FIXES, uninC, #4427)

An uninitialised read in PC's own code, found by uninC's fill differential of the Linux port over the game's reused
static arrays (#4427). The matching builds don't define `GTA_FIXES`, so their bytes are unchanged.

**Found.** uninB's fill reached every pool slot and heap block, but not the static arrays whose entries a "find a free
slot" loop hands out again. uninC filled each such entry with one byte at its init and whenever it was freed, here
`CFire::Extinguish` for a fire that no script holds, keeping only what a free slot must keep (its flags, script
reference index and registered pointers). With 0x00, TRUTH2 parted from 0xFF and 0xA5 at frame 3283965: of the 1,250
fires its flamethrower started in 300 s, the 1,240 that took a used slot read a removal distance of 0 and were put out
on their first frame. The free-roam drives at 0 and 3 stars and DRUGS4 parted the same way. Keeping `m_RemovalDist`
through the fill made all four identical again.

**Cause.** `CFire::m_RemovalDist` (from how far from the camera, in 2D, a fire burns down) is set only by
`CFire::Initialise`, to `FIRE_REMOVAL_DIST` (60), at a new game or load. A script's gang roadblock
(`CRoadBlocks::CreateRoadBlockBetween2Points`) starts fires on its wrecks and then sets their distance to
`ROADBLOCK_FIRE_REMOVAL_DIST` (92). Neither `StartFire` nor `StartScriptFire` sets it, and Android's don't either, so
on PC every later fire in a wreck's slot kept the 92 m and burnt on further from the camera than any other fire, until
the next new game or load.

**Fix.** Under `GTA_FIXES` the two `StartFire`s and `StartScriptFire` set `m_RemovalDist` to `FIRE_REMOVAL_DIST`. The
roadblock still sets its wrecks' distance after starting them.

**Checked.** See the PR: TRUTH2, DRUGS4 and the drives with the three fills, with and without the fix.
