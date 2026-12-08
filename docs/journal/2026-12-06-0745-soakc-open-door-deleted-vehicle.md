# 2026-12-06: a car deleted in the last frame of an open-door anim crashes the game (GTA_FIXES, soakC, #4427)

A crash in PC's own code, found by a soak run of the Linux port (#4427, soakC). The matching builds don't define
`GTA_FIXES`, so their bytes are unchanged.

**Found.** soakC's vehicles run spawns every vehicle model in turn and gets rid of each one by blowing it up, deleting
it as `DELETE_CAR` does, or leaving it. After 2.7 game hours it crashed in
`CTaskSimpleCarOpenDoorFromOutside::FinishAnimCarOpenDoorFromOutsideCB`, called from the anim update
(`CEntity::UpdateAnim` in `CWorld::Process`), in `ComputeAnimID` reading the target vehicle's handling.

**Cause.** The task's `m_pTargetVehicle` is a registered reference, so deleting the vehicle sets it to NULL. Each
frame `CWorld::Process` updates the anims before it runs the peds' tasks. When the vehicle goes in the frame before
the open-door anim ends, the anim's finish callback runs before `ProcessPed` can notice, and it calls `ComputeAnimID`
and `ProcessOpenDoor` through NULL. The task's other finish callbacks that use the vehicle
(`CTaskSimpleCarCloseDoorFromInside`, `CTaskSimpleCarSlowDragPedOut`, `CTaskSimpleCarFallOut`) test it first; this one
doesn't. Android's is the same as PC's.

**Fix.** Under `GTA_FIXES`, the callback opens nothing when the vehicle is gone, as the close-door callback does.

**Checked.** See the PR.
