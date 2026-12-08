# 2026-12-06: a new bike tests its rider's collision before counting it (GTA_FIXES, uninB, #4427)

An uninitialised read in PC's own code, found by uninB's fill differential of the Linux port over every mission and
bitA's free-roam and save runs (#4427). The matching builds don't define `GTA_FIXES`, so their bytes are unchanged.

**Found.** Each new pool slot, `malloc` block and RenderWare free-list entry was filled with one byte before its
constructor ran, and each run was made with 0x00, 0xFF and 0xA5. fpsF's save GTASAsf10.b, ridden from where it was saved
on an NRG-500, parted at frame 4715849: with 0xFF and 0xA5 the bike's collision with a building (model 3509) had two
more points than with 0x00, pieces 1 and 2 of CJ's own collision. They came from the rider's test in
`CBike::ProcessEntityCollision`.

**Cause.** `CBike`'s constructor (Bike.cpp) doesn't set `m_nTestPedCollision`, and Android's doesn't either.
`ProcessControl` counts it 0, 1, 2 while the player rides and sets it to 0 otherwise. `ProcessEntityCollision` adds the
rider's collision points once it's past 1, and at 1 a rider who already touches something sends it back to 0. A bike
the player got on before `ProcessControl` had run without him kept the vehicle pool slot's old byte. Above 2 the byte
stays, so the rider's collision counted from the first frame, without the test.

**Fix.** Under `GTA_FIXES` the constructor sets `m_nTestPedCollision` to 0.

**Checked.** See the PR: the save's ride with the three fills, with and without the fix.
