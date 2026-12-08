# 2026-12-07: a mission or random boat's wake counts only the points it wrote (GTA_FIXES, uninD, #4427)

An uninitialised read in PC's own code, found by uninD's fill differential of the Linux port (#4427), which added a
per-frame hash of the Im2D and Im3D vertices to uninC's measuring kit. The matching builds don't define `GTA_FIXES`,
so their bytes are unchanged.

**Found.** With the heap filled at allocation (`CPool::New` included), 0xFF parted the BOAT mission's Im3D hash from
0x00 and 0xA5 at frame 3283486, 334 frames in. Only that column differed. A per-call trace showed the 0xFF run drawing
extra triangles in `CWaterLevel::RenderBoatWakes`.

**Cause.** `CBoat::AddWakePoint` shifts the trail on by one point, but only up to point 31 for the player's boat, 20
for a mission boat (`BOAT_MISSION_LAST_WAKE_POINT`) and 15 for a random one (`BOAT_LAST_WAKE_POINT`). It counts the
trail up to 32 all the same. `CBoat::ProcessControl` calls `PruneWakeTrail` first, which sets the count to the first
point with no time left. For a mission boat that's point 21: the constructor zeroes every point's time, but the
point's place and speed are never written. Then the add counted that point in again, so `RenderBoatWakes` and
`CBoat::IsVertexAffectedByWake` read a place no add had written. In the port that place is whatever the vehicle pool's
slot held (NaN with the 0xFF fill, so the segment was drawn). A probe without fill saw 1,472 such adds in BOAT's 300 s,
from 17 coastguard boats (model 472, mission vehicles), each reading point 21. Here the fresh pool gave (0, 0), 3 km
away, so the segment was skipped as longer than 13 m. On PC the slot holds what its last vehicle left there. A boat's
trail point within 13 m of the trail's end (from a mission boat or the player's boat that used the slot before) is
joined to the trail. Android's `AddWakePoint` is the same.

**Fix.** Under `GTA_FIXES` the count grows only while the shift moves every counted point. That's the trail's last
point plus one. The player's boat, with all 32 points, is unchanged.

**Checked.** With the fix, the full matrix (68 missions, the six from the hook's new starts, free roam, the new game
and the 19 saves, at 0x00, 0xFF and 0xA5) is identical across the fills, BOAT included.
