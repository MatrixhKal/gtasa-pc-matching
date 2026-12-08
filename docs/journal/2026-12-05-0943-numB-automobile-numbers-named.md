# 2026-12-05: (numB) the automobile's numbers named (#4452)

Extends num3's #4995 (the damage choices, `MAX_WHEELS`) in Automobile.cpp. Its floats stay tuning, under the file's
note from #4975; this takes the numbers that mean something.

## Done

- Existing names: the wheel enum (`FRONT_LEFT_WHEEL`...) for the suspension lines' and the hydraulics' per-wheel
  subscripts (`fControlArray`, `aScriptControl`) and the front-wheel test of the wheel scale; `MAX_WHEELS` for the
  bandito's suspension components; `CG_BONNET`/`CG_BUMPER` for SpawnFlyingComponent's groups; `VEHICLE_ATOMIC_DAMAGED`,
  `VEHICLE_ATOMIC_NONE` and `VEHICLE_ATOMIC_DONTCULL` for the panels' and doors' atomic flags; Physical.h's
  `PHYSICAL_MAX_STATIC_FRAMES` for the still frames' cap (Bike.cpp already has it).
- Automobile.h, invented and marked `real name unknown` (Android has the literals): the rhino's road wheel lines
  (`RHINO_ROAD_WHEELS_PER_SIDE`, `RHINO_LEFT_ROAD_WHEEL_LINE`, `RHINO_RIGHT_ROAD_WHEEL_LINE`), `HYDRAULIC_JACKED_STEPS`
  (in the #4956 GTA_FIXES branch and PC's alike: same value and meaning, behaviour unchanged),
  `AUTOMOBILE_BURN_TIME_TO_ENGINE_FIRE`/`_TO_BLOW_UP` (as Bike.h's `BIKE_BURN_TIME_TO_BLOW_UP`), the flying components'
  lives by temporary object count, `AUTOMOBILE_NUM_SIREN_CORONAS`, `HARVESTER_BODY_PART_FRAMES`, `TANK_GUN_RELOAD_TIME`,
  `TOWTRUCK_PICKUP_MAX_FOUND`.

## Decided

- Comments in place of names: the siren coronas' and point light's flash cycles, the FBI rancher's 256 ms flash,
  DoVehicleLights' 3 (`VEHICLE_LIGHTS_TWIN` and an unread 2), the pad shake cut-out, the bus doors' times (and their
  getting-in bits, TaskCarUtils.h's `CAR_DOOR_FLAG_*`, which would need a new include), the burning aircraft's slower
  timer, the rc tiger's ammo, Render's removal range and the rhino's outer/inner road wheel lines.
- Left bare: random chances and ranges, pad shake lengths and frequencies, CRGBA components, the `4, as in FixPanel`
  loops (commented already), the harvester's per-frame body parts (`case` frames, commented).
- `#define`s and existing names only, no new includes. Same bytes.

`tools/bare-literals.py --per-file`: Automobile.cpp 706 → 655 counted literals.
