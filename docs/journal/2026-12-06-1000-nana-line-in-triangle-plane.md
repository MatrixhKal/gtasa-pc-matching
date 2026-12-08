# 2026-12-06: a line lying in a triangle's plane gives a NaN collision point (GTA_FIXES, nanA, #4427)

A fix of PC's own collision code, behind the 64-bit crash in `CAEAudioEnvironment::GetDistanceAttenuation` that
soakC's races soak found (#4427). The matching builds don't define `GTA_FIXES`, so their bytes are unchanged.

**Found.** soakC's races soak is deterministic, so it was re-run with NaN traps in a scratch port build. The first
non-number in the run is a car on rails (`STATUS_SIMPLE`, a Stallion in Idlewood at 2007.7 -1610.5). Its front
height in `CCarCtrl::DragCarToPoint` comes from a vertical line, through `CWorld::ProcessVerticalLine`,
`CCollision::ProcessVerticalLine` and `ProcessLineTriangle`. That line hit a wall triangle, whose normal in model
space is (0.7075, -0.7065, 0), and the line lay in the wall's plane.

**Cause.** `ProcessLineTriangle` takes a hit when the line's ends are on opposite sides of the plane or on it
(`d1 * d2 <= 0`). A line in the plane has both distances 0, so it passes. Its `t` is then a numerator over
`normal . (end - start)`, which is 0. Here the numerator, worked out in a different order from the distances, rounds
to a tiny non-zero value, so `t` is infinite. That gives:
- a collision point of (NaN, NaN, inf), since 0 times infinity is NaN;
- a ratio of -infinity, which beats every real hit.

The car's height, matrix and position became NaN, then its driver's, then the sounds at them:
- its rain sound;
- about 3,000 game seconds later, a collision sound of the player against a building, met with a NaN height.

PC reads such a NaN distance as table entry 0, but x86-64 crashes on it (#5376). `ProcessVerticalLineTriangle`
(`c * ZDelta`) and `IsStoredPolyStillValidVerticalLine` work out `t` the same way. The latter also meets a degenerate
stored poly, whose zero normal `Normalise` turns into (1, 0, 0), a vertical plane. Android's are the same as PC's.

**Fix.** Under `GTA_FIXES`, all three treat a zero denominator, a line parallel to the plane, as no hit. The stored
poly is also marked invalid, as it is for a miss.

**Checked.** See the PR.
