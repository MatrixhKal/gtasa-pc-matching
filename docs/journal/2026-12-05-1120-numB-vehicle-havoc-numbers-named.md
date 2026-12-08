# 2026-12-05: (numB) the vehicles' havoc and the automobile's wheels named (#4452)

A second pass over the vehicle files after #5244, #5247 and #5253, for a quantity the four blow-up and damage
functions share.

## Done

- Vehicle.h, invented and marked `real name unknown` (Android has the literals): what the player's havoc
  (HavocCaused) and PROPERTY_DESTROYED stat gain for a vehicle blown up (`BLOWN_UP_VEHICLE_HAVOC`,
  `BLOWN_UP_VEHICLE_PROPERTY_MIN`/`_SPREAD`: the car's, plane's and helicopter's BlowUpCar, the same 20 and 4000 to
  9999 in all three) and for one damaged by more than 10 (`DAMAGED_VEHICLE_HAVOC`, `DAMAGED_VEHICLE_PROPERTY_MIN`/
  `_SPREAD`: CVehicle::InflictDamage). Heli.cpp's two lines are the same quantity, so they're in here too.
- Automobile.cpp: the wheel enum for SetUpWheelColModel's wheel spheres and ProcessControl's script control test,
  `MAX_WHEELS` for the middle wheels' spheres after them and the sphere counts.
- Automobile.h, invented: `MIDDLE_LEFT_WHEEL_PARTICLES_INDEX` and `MIDDLE_RIGHT_WHEEL_PARTICLES_INDEX`, the 5 and 6
  ProcessControl gives AddSingleWheelParticles for a six-wheeler's middle wheels.

## Decided

- Comments: the player's air control's 500 ms and 1000 ms, the five tries to move clear of a collision (as Bike.cpp's
  in #5253), the horn's 150 to 277 frame wait (the car's and the bike's).
- `#define`s and existing names only, no new includes. Same bytes.

`tools/bare-literals.py --per-file`: Automobile.cpp 652 → 641, Vehicle.cpp 616 → 614, Planes.cpp 159 → 156 (after #5253), Heli.cpp
127 → 124.
