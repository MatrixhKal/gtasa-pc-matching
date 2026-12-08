# 2026-12-05: a ped's slide to an attractor's spot gets its timeout (GTA_FIXES, initA, #4427)

An uninitialised read in PC's own code, found by a fill-byte differential of the Linux port (#4427, initA). The
matching builds don't define `GTA_FIXES`, so their bytes are unchanged.

**Found.** With the police car's bit fixed (`CTaskComplexCopInCar`, #4427), the driving runs with fresh memory filled
with 0 and with 255 still parted, 170 s in. On that frame a ped using a 2dfx effect (`TASK_COMPLEX_USE_EFFECT`) was
standing still at the attractor with 0, and still in `TASK_SIMPLE_SLIDE_TO_COORD` with 255.

**Cause.** `CTaskSimpleSlideToCoord` has two constructors. The one with an anim sets `m_iTimer` to -1; the one
without leaves it as the task pool's slot held it (Android's too), and `Clone` makes a copy with that one again.
`ProcessPed` starts its timeout (2 s, `SLIDE_TO_COORD_TIMEOUT`) only from -1, and ends the task once the time is past
`(uint32)m_iTimer`. So with an old value below the game clock (0 in fresh memory) the slide ended on its first frame:
the ped was neither moved onto the spot nor turned to its heading. With a value above the clock, it had no timeout.
The constructor without an anim is used by `CTaskComplexGoToAttractor` (peds walking to a bench, an ATM, a bus stop, a
look-at point...: walk to within the go-to radius, then slide onto the spot) and by the script command
`TASK_CHAR_SLIDE_TO_COORD`, which does the same for mission peds.

**Fix.** Under `GTA_FIXES` the constructor sets `m_iTimer` to -1, as the other one does.

**Checked.** See the PR: the drive and foot scenarios with PC-like slot reuse, with and without the fix.
