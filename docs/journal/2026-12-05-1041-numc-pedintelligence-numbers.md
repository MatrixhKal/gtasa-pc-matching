# 2026-12-05: (numC) PedIntelligence.cpp's numbers named (#4452)

num4's #5011 named the interesting entities, the acquaintance types and the mission decision makers, and left the
event tables, the decision file's indices and the tuning. This names what is left that has a meaning of its own.

## Done

- Existing names: World.h's `WORLD_TO_SECTOR` for the three sector-range scans (CEntityScanner's, the attractor
  scanner's and CInterestingEvents'), twelve conversions; Timer.h's `TIMER_STEPS_PER_SECOND` for the potential
  collision scanner's speeds per second and TestPedStuck's one second of frames (`/ (timestep * 4)`, a quarter).
- `PedIntelligence.h`, invented (Android has the literals): `STUCK_NO_GROUND_MIN_Z`, `STUCK_NO_GROUND_Z1` and
  `STUCK_NO_GROUND_Z2` (5000/5001/5002, TestPedStuck's no-ground heights for its two probes) next to
  CPedStuckChecker; `PED_AI_MAX_NEAR_ENTITIES` (1024) for the two FindObjectsInRange arrays, next to
  CAttractorScanner.
- num1's float note says what's named since.

## Decided

- Left bare: the event priorities' and durations' tables (num4's comments describe them), the decision file's
  `probs[n]` indices, the closest-distance starts (1.0e8 and 1.0e10, each once), the 0.01f timestep floors, the
  stuck test's drift limits, the 0.923 dot, the sound volumes and the random chances.
- `#define`s and existing names only, no new includes. Same bytes.

`tools/bare-literals.py --per-file`: PedIntelligence.cpp 179 → 155.
