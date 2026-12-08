# 2026-12-05: (numG) the interior manager's, collision store's, car generators' and save game's numbers named (#4452)

InteriorManager.cpp, savegame_overlay.cpp, ColStore.cpp and cargen.cpp had no #4452 note yet. num6's #5065
(InteriorManager.cpp) and #5075 (savegame_overlay.cpp) named some of theirs and put lines on others; their choices
are kept. This names what's left with a meaning and puts the note on the rest.

## Done

- InteriorManager.h's existing `MAX_INTERIOR_EFFECT_PARTS` for AddSameGroupEffectInfos' `numEffects < 8`; invented and
  marked `real name unknown` (Android has the literals): `INTERIOR_EFFECTS_SEARCH_RANGE` (GetVisibleEffects' objects
  near the camera), `INTERIOR_EFFECTS_KEPT_PARTS` and `INTERIOR_EFFECTS_KEPT_DIST` (Update's PruneVisibleEffects).
- ColStore.h, invented: `COLDEF_NAME_LENGTH` (ColDef's name, as IplStore.h's `IPLDEF_NAME_LENGTH`); ColStore.cpp:
  script.h's `NUM_MISSION_CLEANUP_ENTITIES` for LoadCollision's loop over the mission entities.
- cargen.cpp: carctrl.h's `CARRATING_WORKER` for the farm vehicles' drivers (SetUpDriverAndPassengersForVehicle's
  rating), VehicleModelInfo.h's `CARPLATE_TEXT_LENGTH + 1` for the special plate's text, ModelIds.h's `MODEL_LANDSTAL`
  for the first vehicle model; cargen.h, invented: `CARGEN_FARM_VEHICLE_NODE_RANGE`,
  `CARGEN_FARM_VEHICLE_CRUISE_SPEED`, `CARGEN_MAX_BLOCKING_OBJECTS` (CheckForBlockage) and `CARGEN_LAST_VEHICLE_MODEL`
  (CreateCarGenerator's 630, the same as VehicleModelInfo.h's `VEHICLE_REMAP_SEARCH_LAST_MODEL`, whose name is the
  remap search's).

## Decided

- Notes for what stays bare, all Android's literals too: InteriorManager.cpp's bounding box corners, starting
  distances and near-object buffer (num6's lines kept); ColStore.cpp's empty model range and interior name prefix
  lengths; cargen.cpp's ground probe, hot dog vendor's place and look, alarm and lock rolls and degrees; cargen.h's
  plate text (a line: VehicleModelInfo.h isn't included there); savegame_overlay.cpp's numbers, each with num6's line
  already, its port size checks and Android's unused TempBuffer.
- `#define`s and existing names only, no new includes. Same bytes.

`tools/bare-literals.py --per-file`: InteriorManager.cpp 30 → 26, ColStore.cpp 16 → 15, ColStore.h 1 → 0,
cargen.cpp 16 → 8, savegame_overlay.cpp 33 (note only).
