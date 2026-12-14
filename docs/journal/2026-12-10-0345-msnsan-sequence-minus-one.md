# 2026-12-10: a sequence task no longer deregisters sequence -1 (msnSan, #4427)

**Done.** msnSan's AddressSanitizer + UndefinedBehaviorSanitizer sweep over every mission start (119 missions, x86-64 and
i386 headless null-renderer ports, clang 21 `-O1`, started through the scene hook from fpsF's save, cutscenes skipped
and played) found one global-buffer-overflow in DRUGS3 with its cutscenes played:

- `CTaskComplexUseSequence::MakeAbortable` deregisters its sequence and sets `m_id` to -1 when an abort comes from a
  damage event that killed the ped. A second such event for the same ped (the body hit again before the task goes)
  found `m_id` already -1 and called `ms_taskSequence[-1].DeRegister()`.
- On PC a `CTaskComplexSequence` is 0x40 bytes, so entry -1's `m_iRefCount` is the word at c178ec, between
  `ms_bIsOpened`'s end (c178d8) and the array (c178f0). It was decremented, and with its `m_bCanBeEmptied` byte set and
  the count reaching 0, `Flush` would have deleted "tasks" read from the bytes before the array.
- The destructor and `CreateNextSubTask` already test the -1. `MakeAbortable` now does too.

**Learned.** Android's `MakeAbortable` is the same as PC's. The report shows only with the cutscenes played: the run
reaches a different fight.

**Checked.** The fix build, with the sweep's other fixes, no longer reports it; DRUGS3's logged trajectory (player,
mission entities, blips, script variables every 100 ms of game time for 150 s) is byte-identical to the build without
the fix.
