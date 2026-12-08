# 2026-12-05: (numI) the small vehicle files' numbers named (#4452)

Five vehicle files with no #4452 note yet: Trailer.cpp, train.h, Transmission.cpp, MonsterTruck.cpp and
ModelInfo/VehicleModelInfo.h. num1's #4975 note covers the tuning floats in the big vehicle files and numB's #5244 named
Automobile.cpp's per-wheel subscripts; this extends both to these files.

## Done

- train.h, invented (Android has the literals): `TRAIN_NODE_COORS_SCALE` (8.0f) and `TRAIN_NODE_LENGTH_SCALE` (3.0f),
  CTrainNode's fixed point (as numG's `PF_COORS_SCALE` is the path nodes'). m_aTrainNodes' 17 is HierarchyIds.h's
  `MAX_TRAIN_NODES`, which train.h doesn't include: a comment says so.
- Transmission.h, invented: `TRANSMISSION_CHEAT_AI` (1) and `TRANSMISSION_CHEAT_NITROS` (2), CalculateDriveAcceleration's
  nFasterCheat, in Transmission.cpp's tests and Automobile.cpp's ProcessControl that sets them.
- MonsterTruck.cpp: PreRender's transmissions read their wheels by DamageMgr.h's eWheels, as Automobile.cpp does.
- VehicleModelInfo.h: CVehicleStructure's `m_positions[VEHICLE_MAX_POSNS]` and `m_upgrades[VEH_UPGRADE_MAX]`, and
  `m_upgradeModels[VEH_UPGRADE_MAX]` (the enums right above them; Android has the literals).
- A note in each file on what stays bare.

## Decided

- Left bare: the tuning floats (ride heights' 4.0f as Automobile.cpp has it, the 0.35f ground normal Automobile.cpp also
  leaves bare, the supports' 0.1f, traction quarters, the gear boosts, the -0.01f change speeds), the train's bit-field
  widths, the colour slots' material list sizes, the dirt materials (already commented) and ms_lightsOn's four; the
  MonsterTruck GTA_FIXES block's 40 ms frame, left as the block has it.
- `#define`s and existing names only, no new includes. Same bytes.

`tools/bare-literals.py --per-file`: train.h 11 → 3, VehicleModelInfo.h 9 → 6, MonsterTruck.cpp 9 → 8, Trailer.cpp 12 →
12 and Transmission.cpp 9 → 9 (notes; the scan doesn't count nFasterCheat's 1 and 2).
