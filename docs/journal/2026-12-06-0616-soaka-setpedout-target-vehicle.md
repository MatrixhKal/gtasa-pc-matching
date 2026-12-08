# 2026-12-06: CTaskSimpleCarSetPedOut places the ped by the vehicle its door is on (GTA_FIXES, soakA, #4427)

A crash in PC's own code, found by a mission soak run of the Linux port (#4427, soakA). The matching builds don't define
`GTA_FIXES`, so their bytes are unchanged.

**Found.** The game crashed in `CVehicleAnimGroup::ComputeAnimDoorOffsets` on a NULL anim hierarchy, from
`CPed::Teleport` → `FlushImmediately` → `CTaskComplexEnterCar::MakeAbortable(IMMEDIATE)` →
`CTaskSimpleCarSetPedOut::ProcessPed` → `CPed::PositionPedOutOfCollision` → `GetPositionToOpenCarDoor`, while CJ was
jumping onto a copbike from the front. A probe showed the door position was asked of the Greenwood he had driven
before.

**Cause.** `CTaskSimpleCarSetPedOut::ProcessPed` passes no vehicle to its `PositionPedOutOfCollision`, which then uses
the ped's `m_pMyVehicle` with the task's door. For a get-in cut short at once, `m_pMyVehicle` is still the car the ped
last drove. He is put at that car's door, wherever it is. If the door is a bike's front (`CAR_WINDSCREEN`) and that
car uses `stdcaramims` or `lowcaramims`, which have no window get-in, the anim's hierarchy is NULL and the game
crashes. `SET_CHAR_COORDINATES` and `CLEAR_CHAR_TASKS_IMMEDIATELY` flush the player's tasks this way.

Android's code is the same.

**Fix.** Under `GTA_FIXES`, the ped is placed by `m_pTargetVehicle`, the vehicle the door is on.

**Checked.** See the PR.
