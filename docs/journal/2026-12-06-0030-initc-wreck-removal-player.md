# 2026-12-06: a wrecked police or news heli is removed as other wrecks are (GTA_FIXES, initC, #4427)

An uninitialised read in PC's own code, found by a stack-init differential of the Linux port (#4427, initC). The
matching builds don't define `GTA_FIXES`, so their bytes are unchanged.

**Found.** initC ran initB's zero-against-pattern stack differential over new areas (interiors, races, the casino, the
schools, the side missions). In the boat school run the two builds parted 166 s in: a wrecked police Maverick that had
fallen through the world was removed by the zero build, 60 s after it was wrecked, and never by the pattern build (it
was still falling, past z -78,000, when the run ended). The unit bisection narrowed it to Control/, then carctrl.cpp.

**Cause.** `CCarCtrl::PossiblyRemoveVehicle` sets its `Player` (the player's centre of the world) only inside the block
for vehicles that aren't locked, can be deleted and aren't a crane's target. The stuck car's test and the wreck's removal
after it read `Player` whatever happened (Android's function is the same). Police and news helis are made locked
`PERMANENT_VEHICLE`s, so they always skip the block, and the wreck test (60 s after the wreck, off screen, more than
6.5 m from `Player`) is the only thing that removes one once it's wrecked: `CHeli::UpdateHelis` drops a wreck from its
list, and `CWorld::RemoveFallenCars` keeps permanent vehicles. On PC the local's slot is the same for every call of
`RemoveDistantCars`' loop, so it mostly still holds the player position of the last vehicle before it that went through
the block; when none had, it held whatever the stack had, and a wreck that failed the test stayed for good.

**Fix.** Under `GTA_FIXES` `Player` is set first, before the block, so the tests after it use the player's position
as PC's usually did.

**Checked.** See the PR: the boat school run, zero against pattern, with and without the fix.
