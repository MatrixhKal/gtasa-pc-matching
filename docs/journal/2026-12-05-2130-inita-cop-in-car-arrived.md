# 2026-12-05: a police car's cops don't get out as if already there (GTA_FIXES, initA, #4427)

An uninitialised read in PC's own code, found by a fill-byte differential of the Linux port (#4427, initA). The
matching builds don't define `GTA_FIXES`, so their bytes are unchanged.

**Found.** The same deterministic run, twice, with fresh heap memory and reused pool slots filled with 0 and then with
255: driving with two stars, the runs parted on the frame the first police car with two cops was made. With 255, the
passenger went into `TASK_SIMPLE_CAR_WAIT_TO_SLOW_DOWN` (leaving the car) at once, where with 0 both kept driving.

**Cause.** `CTaskComplexCopInCar`'s constructor (TaskPolice.cpp) sets `m_bIsDriver` and `m_bFirstTimeStoppedVehicle`
but not `m_bArrivedAtDestination`, so the bit is whatever the task pool's slot held (Android's constructor leaves it
too). The bit means the car has got to the player: `CCarAI::TellOccupantsToLeaveCar` sets it, and `ControlSubTask`
then has the cops get out. Set from the start:
- the passenger aborts its `TASK_SIMPLE_CAR_DRIVE` on its first frame, and `CreateNextSubTask` sets the car's
  `AutoPilot.Mission` to `MISSION_NONE` as it makes the leave-car task, so the car stops chasing;
- the driver starts its first get-out timer (3-5 s) and gets out when it runs out, unless the player is in a car
  that's moving or more than 10 m away (then it starts a drive mission after him).

`m_bTargetInVehicleAtDriveMissionStart`, also left unset, is harmless: each path to the drive mission sets it first.

**Fix.** Under `GTA_FIXES` the constructor clears `m_bArrivedAtDestination`.

**Checked.** See the PR: the drive scenario with fill 0, fill 255 and PC-like slot reuse, with and without the fix.
