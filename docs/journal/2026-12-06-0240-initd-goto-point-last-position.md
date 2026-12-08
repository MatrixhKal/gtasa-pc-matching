# 2026-12-06: a ped's first step to a point it must pass isn't taken as passed already (GTA_FIXES, initD, #4427)

An uninitialised read in PC's own code, found by a narrowed fill-byte differential of the Linux port (#4427, initD).
The matching builds don't define `GTA_FIXES`, so their bytes are unchanged.

**Found.** initC's heap differential (fresh memory and reused pool slots filled with 0 against 255) parted five of its
scenarios (dskool2, dance, lowr, mpool, tattoo2) at police peds near resting police cars, and the cars then had
collisions on one side only. initD narrowed the fill: ASan's malloc fill alone changed nothing, the pool-slot fill
alone reproduced it, and of the pools only the task pool's 128-byte slots did. A bisection over the task pool's
allocations (filling only the n0-n1-th `CPool::New` with 255) found one `CTaskSimpleGoToPoint` made by
`CTaskComplexFollowPointRoute::CreateSubTask`, and a bisection over its bytes found offsets 32-39: `m_vLastPedPos.x`
and `.y`.

**Cause.** `CTaskSimpleGoToPoint`'s constructor (TaskGoTo.cpp) doesn't set `m_vLastPedPos` (Android's doesn't
either). `ProcessPed` works out whether the ped has passed the target from it and the ped's position now, then stores
the position, so on its first frame the test reads what the task pool's slot last held. It matters for a task that
must overshoot its target: `CTaskComplexFollowPointRoute` passes that on, and `CTaskComplexWalkRoundCar` (a ped walking
round a car in its way) asks for it. When the old bytes put the "last" position on the far side of the point, the
ped counted the corner as passed on the first frame, took the next point at once, and cut through the car.

**Fix.** Under `GTA_FIXES` the constructor sets `m_vLastPedPos` to the target, so nothing counts as passed on the
first frame (the difference is zero) and the test works from the second frame as it always did.

**Checked.** See the PR: the scenarios with fill 0, fill 255 and PC-like slot reuse, with and without the fix.
