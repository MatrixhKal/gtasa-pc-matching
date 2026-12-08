# 2026-12-05: (numB) the vehicle's numbers named (#4452)

Extends num4's #5005 in Vehicle.cpp (its comments for the rates, lights, beams and fades are kept). Its floats stay
tuning, under the file's note from #4975.

## Done

- Vehicle.h, invented and marked `real name unknown` (Android has the literals): AddSingleWheelParticles' option flags
  `WHEEL_PARTICLES_BLOODY`, `WHEEL_PARTICLES_MORE_SKIDMARKS` and `WHEEL_PARTICLES_NO_SKID`, used where they're tested
  (Vehicle.cpp) and set (Automobile.cpp, whose comment listed the bits, Bike.cpp, Bmx.cpp);
  `NUM_STORED_COLLISION_LIGHTINGS` (m_storedCollisionLighting's size and its two loops); `HEADLIGHT_BEAM_NUM_VERTICES`
  and `HEADLIGHT_BEAM_NUM_INDICES` (DoHeadLightBeam's fan); `PLANE_MISSILE_LOCK_ON_TIME` (FirePlaneGuns' 1500 ms
  lock-on, twice); `AI_HORN_HONK_LENGTH` (PlayCarHorn's 45 horn frames, the car's and the bike's).
- Automobile.h, invented: `NITRO_BOOSTS_SMALL`, `_LARGE` and `_DOUBLE`, the nitro bottles' boosts (AddVehicleUpgrade),
  next to #4995's `NITRO_INFINITE_BOOSTS`.
- Existing names: the wheel enum for FlyingControl's in-air test's and GetSpecialColModel's per-wheel subscripts, `MAX_WHEELS` for
  HasBurstTyre's car loop, VehicleModelInfo.h's `VEHICLE_ATOMIC_MASK` for SetVehicleAtomicVisibilityCB's second test
  (its first already uses it).

## Decided

- Left bare: the beam's twelve index values (the fan, under #5005's comment), the door anims' open and close times
  (per anim, and the jacked anim's 0.3f is its window's length), random chances and ranges, pad shakes and the rates
  #5005 commented, the rotor's axis `case`s (±1-3, an axis and its sign), CRGBA components.
- `#define`s and existing names only, no new includes. Same bytes.

`tools/bare-literals.py --per-file`: Vehicle.cpp 632 → 616, Automobile.cpp 706 → 703, Bike.cpp 265 → 262, Bmx.cpp
64 → 63.
