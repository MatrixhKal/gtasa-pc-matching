# 2026-12-10: a ped's mental state and first-collision place start initialised (msanA, #4427)

**Done.** msanA's MemorySanitizer sweep (119 mission starts, x86-64 headless port, MSan with an instrumented libc++)
found three `CPedIntelligence` members that PC's constructor never sets and that were read before any write, in every
mission: `CMentalState`'s last health, last car health and last anger (and the health and car health they are copied
from), and `m_vPedPositionAtFirstCollision`. They held what the pool slot held: 0 in a slot never used, the previous
ped's values in a reused one. They now start at 0, a new slot's values.

**Learned.** The last-health compare gives a ped a health-low or really-low event on its first frame only when it was
given a health below 50 before that frame in the slot of a ped that had 50 or more. The car-health compares are bytes
against 600 and 300 and never pass (noted at `CMentalState::Process`). The first-collision place only moves the static
counter's start by one 40 ms step for a ped that collides near where the slot's previous ped last did.

**Checked.** The MSan reports at PedIntelligence.cpp's `CMentalState::Process` and `ProcessStaticCounter` are gone in
the 119 missions. Trajectories: see the PR.
