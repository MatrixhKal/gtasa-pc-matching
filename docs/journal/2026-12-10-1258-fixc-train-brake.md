# 2026-12-10: a player-driven train's brake squeal reads no unset brake (fixC, #4427)

**Done.** `CAEVehicleAudioEntity::ProcessPlayerTrainBrakes` sets `Brake` only while the train is `STATUS_PLAYER`, but
reads it for the brake squeal's volume whenever the train's audio entity is player-driven (the driver is the player).
It starts at 0 now, as Android's does (bugInv's row 10).

**Learned.** The read is reached every time the player gets out of a train he drives: `CTaskComplexLeaveCar` sets the
train to `STATUS_PLAYER_DISABLED` while he is still its driver. In a headless scratch run (fpsF's save, a mission
freight train made at Unity Station, the player warped in as its driver, then `CTaskComplexLeaveCar`), the unset value
was read on 46 frames in a row, until the player was out (status 4). The i386 clang build's stack slot held 0 there, so
nothing audible changed in that build; PC's was whatever cl's frame had in that slot.

**Checked.** The Linux port (i386 headless) builds with the fix.
