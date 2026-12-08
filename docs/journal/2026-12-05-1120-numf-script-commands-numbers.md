# 2026-12-05: (numF) the script command files' numbers named (#4452)

num4's #5016 did the script*.cpp files' text label reads and argument counts. script3.cpp, script4.cpp and
script10.cpp-script13.cpp still had no #4452 note. This pass names what other headers already have names for, and
leaves a note for the rest.

## Done

- Existing names:
  - Radar.h's `BLIP_COLOUR_*` for the blip colours the commands pass (2, 5, 6, 1);
  - `BLIP_MARKER_SET_ALPHA`/`BLIP_MARKER_SET_PERIOD` for the script spheres' and the locate command's cylinder (the
    same 228 and 2048 as a mission blip's marker; their pulse stays 0.1f, the blip's is 0.2f);
  - carctrl.h's `CAR_GEN_MAX_RANDOM_CARS` (the car park command's 45);
  - script.h's `UPSIDEDOWN_CAR_MAX_UP_Z` (IS_CAR_UPSIDEDOWN's 0.3f), `SCRIPT_TEXT_LABEL_LENGTH` and
    `SCRIPT_TEXT_LABEL16_LENGTH` (label copies, compares and STRING_CAT's limits), `SCRIPT_THING_DECISION_MAKER`
    (GetActualScriptThingIndex's 7);
  - World.h's `WORLD_HALF_SIZE` (DRAW_CORONA's id, both the GTA_PORT and the plain form);
  - component.h's `CT_PANEL_FRONT_LEFT` and `CT_DOOR_BONNET` (the panel and door damage commands' 11 and 5);
  - Bike.h's `NUM_BIKE_WHEEL_LINES` and DamageMgr.h's `MAX_WHEELS` (IS_VEHICLE_ON_ALL_WHEELS);
  - Vehicle.h's `VEHICLE_HEALTH_FULL` (FIX_CAR's 1000.0f);
  - `sizeof` for two local buffers (GET_LOADED_SHOP's name, the help message's 400).
- Invented, in script.h, marked `real name unknown`: `SWITCH_START_MAX_CASES` (7) and `SWITCH_CONTINUED_MAX_CASES`
  (9), the pairs behind the 14 and 18 arguments; `SCRIPT_CORONA_ID_ROW_SIZE` (12001.0f); `SCRIPT_VEHICLE_CAM_TWEAK`
  (`NUM_VEHICLE_CAM_TWEAKS - 1`, the tweak the scripts set).
- Comments in place: CREATE_RANDOM_CHAR's model 7 (ModelIds.h's `MODEL_MALE01`, which script4.cpp doesn't include) and
  the mission passed tunes' beat tracks.
- A #4452 note in each of the six files: the floats (num1's wording; Android's file has every value left as a literal
  too) and the ints left.

## Decided

- num4's choices kept: the local `Char Label[10]` buffers and the program counter steps stay numbers.
- The blip scale 3 stays a number: script2.cpp's ADD_BLIP_FOR_* commands pass it too, and that file isn't part of
  this pass. One name for all of them would need script2.cpp as well.
- GIVE_MELEE_ATTACK_TO_CHAR's bits are explained, not named: TaskAttack.h's `MCOMBO_FLAG_*` have the same values but
  belong to a combo set's flags, and nothing shows the extra combo flags mean the same.
- `#define`s and existing names only, no new includes. Same bytes.

`tools/bare-literals.py --per-file`: script3 25 → 17, script4 30 → 23, script10 32 → 27, script11 41 → 37,
script12 41 → 36, script13 26 → 19 (195 → 159).
