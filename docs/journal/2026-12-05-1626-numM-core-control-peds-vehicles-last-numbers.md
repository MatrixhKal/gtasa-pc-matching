# 2026-12-05: (numM) the last core, control, ped, vehicle and other files' numbers named (#4452)

numL's closing summary left the files with ONE counted literal and no #4452 note. This part takes the core, control,
collision, renderer, save, ped, vehicle, object, task and other ones (42 files).

## Done

- New sizes, real names unknown: Directory.h's `DIRECTORY_NAME_SIZE` (24), PedType.h's `PED_STAT_NAME_SIZE` (24),
  Sector.h's `NUM_REPEAT_SECTOR_LISTS` (3: the vehicle, ped and object lists) and Placeable.cpp's `NUM_MATRICES`
  (900, gMatrixList's).

## Decided

- Names from headers the file doesn't include, given in a note (an include would cost symbols, and try-func compiles
  without the precompiled header): gamelogic.h's `NUM_WEAPON_SLOTS`, garages.h's `NUM_VEHICLE_UPGRADES`, and Ped.h's,
  Bike.h's and Boat.h's frame counts (HierarchyIds.h's `MAX_PED_NODES`, `MAX_BIKE_NODES`, `MAX_BOAT_NODES`).
- One-line notes, Android's literals: record.cpp's far start, Game.h's, Main.h's and CdStream.h's name buffers,
  ColAccel.cpp's IPL cache room, Automobile.h's unread `m_fBasePositions[4]`, PedType.cpp's word buffer, PlayerPed.h's
  $5 fare, fluff.h's `ScrollValues[40]`, weather.h's rain threshold, MemoryMgr.h's 16 id levels,
  GenericGameStorage.cpp's 1750 ms, Radar.h's 4-bit blip type, ObjectData.cpp's 0.8f, EmergencyPed.cpp's range and
  BugstarInterface.cpp's `%f` buffer.
- Already explained by a comment: IplStore.h, TempColModels.h, Clock.h, IKChain.h, TaskGoTo.h, GenericGameStorage.h,
  SaveStructures.h, osw.h.
- Obvious arithmetic: autopilot.cpp's 1000 ms a second, Maths.h's quarter turn (`SIN_TABLE_SIZE / 4`), HandObject.cpp's
  full alpha, worldscan.cpp's 3 points of a hull, text.h's four-character chunk tag, BoneNode.h's three axes,
  PC_PlantsMgr.h's 5 bits after three flags, and player.h's and Planes.h's 31 bits beside a 1-bit flag.
- `#define`s and existing names only, no new includes. Same bytes.
