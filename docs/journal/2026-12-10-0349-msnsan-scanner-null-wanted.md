# 2026-12-10: the police scanner tests the wanted record before taking its member (msnSan, #4427)

**Done.** `CAEPoliceScannerAudioEntity::AddAudioEvent` looks for the player whose `CWanted` owns the scanner, over
players 0 and 1. It took `&FindPlayerWanted(1)->m_PoliceScannerAudioEntity` with no second player, whose wanted record
is NULL. UBSan reported it as a member access within a null pointer, from a crime that `CPed::KillPedWithCar` reported
in STEAL1. The address was the member's offset, never `this`, so PC's result is kept. The pointer is now tested first.

**Checked.** The report is gone in STEAL1.
