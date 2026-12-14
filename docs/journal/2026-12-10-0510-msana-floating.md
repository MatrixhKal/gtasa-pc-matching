# 2026-12-10: a car's floating-frame count starts at 0 (msanA, #4427)

**Done.** msanA's MemorySanitizer sweep found `CAutoPilot::FramesFloating` read before its first write in TORENO1 and
DES3: `CCarCtrl::DragCarToPoint`, for a car on rails. Neither PC's constructor nor Android's sets it, so it held the
vehicle pool slot's value: 0 in a slot never used, the previous car's count in a reused one. It starts at 0 now.

**Learned.** Over `DRAG_FLOATING_FRAMES` (16), a car's first height probe used the floating car's wide sample range,
which can find another surface above or below the car. The uninitialised height then flowed on, through
`ProcessVerticalLine`, into the car's position and `IsSphereVisible` (Camera.h's inline): one root behind 70
of the two missions' report sites.

**Checked.** The reports are gone in TORENO1 and DES3.
