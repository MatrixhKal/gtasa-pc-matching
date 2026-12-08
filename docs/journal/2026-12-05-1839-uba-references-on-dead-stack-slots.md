# 2026-12-05: references to a car aren't left on dead stack slots (GTA_FIXES, ubA, #4427)

A memory-safety fix of PC's own code, found by sanA's sanitizer run of the Linux port (#4427, comment 7442154497, (b) 1).
The matching builds don't define `GTA_FIXES`, so their bytes are unchanged.

**Done.** `CTaskComplexDestroyCarArmed`'s constructor registers the target car's reference on the address of its
argument `pTargetVehicle`, not of its member `m_pTargetVehicle` (TaskAttack.cpp, noted in the source as the
original's). That address is a stack slot that's dead once the constructor returns, which has two effects:
- **The member isn't tracked.** If the car is deleted while the task runs (the population removes it, a script
  deletes it), `m_pTargetVehicle` still points into the vehicle pool. `ControlSubTask`'s and `CreateNextSubTask`'s
  NULL tests never fire, so the ped keeps aiming at the freed slot or at whatever car the pool puts there next. The
  destructor's `CleanUpOldReference` runs on that slot too.
- **The dead slot stays registered.** `CEntity::ResolveReferences` writes NULL into it when the car is deleted, if it
  still holds the car's address, and by then it belongs to some other function's frame. `PruneReferences` reads it
  until the slot stops holding the car's address. ASan reported both as stack-use-after-return, in
  `PruneReferences` (from `CAutomobile::ProcessAI` and `CReferences::PruneAllReferencesInWorld`) and in
  `ResolveReferences` (from `~CEntity`). The frame it named was
  `CTaskComplexDestroyCarArmed::CTaskComplexDestroyCarArmed`.

The task is made by `CTaskComplexDestroyCar`, which armed peds run against a car: `CTaskComplexKillPedOnFoot` when
its target is in a vehicle (the police and gangs against the player in a car), road rage, the event responses and a
script command. `CTaskComplexDestroyCarMelee`'s constructor, next to it, registers its member, and so does Android's
`CTaskComplexDestroyCarArmed` (Android's TaskAttack.cpp).

Under `GTA_FIXES` the constructor registers `m_pTargetVehicle`'s address, as Android does. The destructor already cleans
that one up, and the task's NULL tests now end it when the car goes.

With that fixed, the same stack-use-after-return reports kept turning up now and then. A scratch probe in
`RegisterReference` recorded who registered each address, and `PruneReferences` and `ResolveReferences` printed that
record when they read a poisoned one. It named the second cause, `CEventCarUpsideDown`'s destructor. It registers its
reference again instead of cleaning it up (Events.cpp, noted in the source; Android's text has the same bug). The
event is made on the stack in `CTaskSimpleCarDrive::ProcessPed` when a car has been upside down for a while, so the
dead event's member stays registered. A clone of it is made on the heap and deleted, and stays registered the same
way. Under `GTA_FIXES` the destructor cleans the reference up (`TIDYREF`), as every other event's does.

**Checked.** See the PR: sanA's scenarios on the i386 headless ASan build, PC's path against the fix.
