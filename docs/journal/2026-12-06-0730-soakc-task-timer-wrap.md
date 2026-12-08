# 2026-12-06: task timers past CTimer's 32-bit wrap hang the game (GTA_FIXES, soakC, #4427)

A hang in PC's own code, found by a soak run of the Linux port (#4427, soakC). The matching builds don't define
`GTA_FIXES`, so their bytes are unchanged.

**Found.** soakC's time runs put `CTimer::m_snTimeInMilliseconds` a few minutes before 2^31 and 2^32 and drove around
with every weather type and a fast clock. 2^31 passed with nothing to see. At 2^32 the port's hang watchdog fired in
every run (release and ASan), 5 s of game time before the wrap: the main thread looped in
`CTaskManager::ManageTasks` (`SetNextSubTask` into `CTaskComplexFacial::CreateNextSubTask`) for a cop's secondary task.

**Cause.** `CTaskTimer::IsOutOfTime` tests `(uint32)(start + duration) <= now`. When a timer's end passes the wrap, the
sum comes out small and the timer is out of time as soon as it's set. `CTaskComplexFacial` gives each ped a
`CTaskSimplePause` sub task; it ends at once, `ManageTasks` asks for the next one, which ends at once too, and the
secondary task loop never finds a simple task that isn't finished. The time is saved with the game, and a load only
starts it again from 1 when the save's count is within about 43 hours of the wrap, so a long enough session gets there.
(The comment on that test said 1.8 hours; 4140000000 is 43 hours short of 2^32. Corrected.)

Android's `CTaskTimer` is the same.

**Fix.** Under `GTA_FIXES`, `IsOutOfTime` takes the signed difference of the clock and the end time. That's PC's
answer whenever the end is within 24.8 days of the clock, and stays right across the wrap.

**Checked.** See the PR.
