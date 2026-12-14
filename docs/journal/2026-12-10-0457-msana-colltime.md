# 2026-12-10: CPhysical's last collision time starts at 0 (msanA, #4427)

**Done.** msanA's MemorySanitizer sweep found `CPhysical::m_LastCollisionTime` read before its first write in 116 of
119 mission starts (`CCarAI::UpdateCarAI`'s "recent collision" test, about 570,000 times in the sweep). PC's
constructor never sets it, so a new car or ped took its pool slot's value: 0 in a slot never used, the previous
entity's last collision in a reused one. It starts at 0 now, "no collision", a new slot's value.

**Learned.** The stamp only matters within 0.5 s (the car AI's stuck time doesn't restart) and 1 s (a tipped car is
"just crashed" to `CanPedJumpOutCar`) of the previous occupant's last collision. 0 is no sentinel here: every reader
takes the unsigned time since, which is the whole clock for 0, as on PC with a new slot.

**Checked.** The report is gone in the 119 missions.
