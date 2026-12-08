# 2026-12-05: (numI) the small ped and task files' numbers named (#4452)

Six files with no #4452 note yet: Task/TaskSeekEntity.h (numH's #5274 named its seek and follow times), TaskFlee.cpp,
Peds/pedplacement.cpp, PedIntelligence.h, PedAttractor.h and PedAttractor.cpp.

## Done

- pedplacement.h, invented (Android has the literals): `PED_PLACEMENT_DEFAULT_RANGE` (0.75f) and
  `PED_PLACEMENT_DEFAULT_MAX_NUM` (2), IsPositionClearForPed's defaults for -1; `PED_PLACEMENT_CAR_TEST_RADIUS` (0.25f),
  both IsPositionClearOfCars' sphere; `PED_PLACEMENT_PROBE_DEPTH` (100.0f), `PED_PLACEMENT_NO_GROUND_Z` (-100.0f) and
  `PED_PLACEMENT_GROUND_MIN_Z` (-99.0f), FindZCoorForPed's probes.
- PedAttractor.cpp: CTaskComplexGoToAttractor's move state 4 is Ped.h's `PEDMOVE_WALK` (four calls).
- Comments where a size's name is in a header the file doesn't include: CAttractorScanner's [10] (2DEffect.h's
  `MAX_NUM_QUEUE_TYPES`, which Clear loops to), m_eventIndices' [96] (EventTypes.h's `MAX_NUM_EVENT_TYPES`), CDecision's
  [4] (the EVENT_SOURCE_*s), and the attractors' GetType numbers (2DEffect.h's `QT_ATM` to `QT_STEP`).
- Notes in TaskSeekEntity.h, TaskFlee.cpp, pedplacement.cpp and PedAttractor.cpp.

## Decided

- Left bare: the stand stills' and anims' 8.0f/4.0f blend deltas (numC left them as tuning) and their times, the
  tired task's and timed drive's times, the boat step's 0.25f and 0.2f, the follow chat's 0x3FFF frame mask, the
  drive's 30.0f, the scream's volume, the 0-100 rolls, FindZCoorForPed's 0.5f/0.1f/1.0f offsets, the shelter's five
  places and the scanner's m_threats' four.
- `#define`s and existing names only, no new includes. Same bytes.

`tools/bare-literals.py --per-file`: pedplacement.cpp 10 → 2, PedAttractor.cpp 7 → 3; TaskSeekEntity.h 11,
TaskFlee.cpp 9, PedIntelligence.h 8 and PedAttractor.h 8 keep their counts (notes and comments).
