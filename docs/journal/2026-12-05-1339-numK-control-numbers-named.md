# 2026-12-05: (numK) the script commands', cheats', entry exits' and other control files' numbers named (#4452)

script7.cpp, script6.cpp, script.h, setpieces.cpp, onsctime.cpp, entryexits.cpp, cheat.cpp/.h and tag.cpp had no
#4452 note yet. This names what has a meaning, notes the rest, and takes numF's two follow-ups (#5269's journal).

## Done

- Radar.h, invented and marked `real name unknown` (Android has the literal): `BLIP_SCALE_SCRIPT`, the scale 3 the
  scripts' ADD_BLIP_FOR_* commands give their blips: script2.cpp's CAR, CHAR, OBJECT and COORD, script4.cpp's PICKUP,
  script9.cpp's SEARCHLIGHT and script11.cpp's DEAD_CHAR.
- script.cpp: IsCarUpsideDown's `nNumWheelsOnGround < 4` takes DamageMgr.h's `MAX_WHEELS` (numF's second follow-up).
- script.h, invented: `SCRIPT_ANY_WHEEL` (IS_CAR_TYRE_BURST's 4 for any wheel) and `SCRIPT_METRES_PER_FOOT` (the
  0.3f of CONVERT_METRES_TO_FEET and its _INT form).
- script6.cpp: those two, `MAX_WHEELS` for the car's wheel loop and Vehicle.h's `VEHICLE_HEALTH_ON_FIRE` for
  IS_CAR_ON_FIRE's 250.0f (the same health and meaning).
- script7.cpp: Radar.h's `BLIP_COLOUR_RED_ALT` for ADD_SHORT_RANGE_SPRITE_BLIP_FOR_COORD's colour 5, and
  `SCRIPT_TEXT_LABEL16_LENGTH` for IS_PLAYER_WEARING's texture name, which it reads with that length.
- cheat.cpp: Pad.h's `PAD_NUM_ASCII_KEYS` for DoCheats' keys, `CHEAT_STRING_LEN - 2` and `- 1` for AddToCheatString's
  28 and 29, and Maths.h's `DEGTORAD` for the tanker trailer's heading (the same expression).
- entryexits.cpp: `ENTRYEXIT_TITLE_LENGTH - 1` for the dummy's strncpy of 7.

## Decided

- Notes for what stays bare: the scripts' local text buffers (their lengths beside them), SET_CAR_FORWARD_SPEED's 60,
  the heli rotor's 0.22f and heading's 90 degrees, the weapon shop corona's alpha and pull, the bike's wheel folds,
  the hunter gun's 150 ms, ammo and shells, the 4000 m fire radius, the mission pack's indices from 65535 down, the
  camera interpolation's 100 percent; the set pieces' 2/3 speed; the on-screen timers' 1000 ms, 60 s and two digits;
  the marker cone's yellow; tag.cpp's percentages and alpha bytes; cheat.h's 92 (NUM_CHEATS, declared after them in
  the class); script.h's 4- and 2-byte copies.
- onsctime.cpp keeps its 60: Clock.h's `CLOCK_SECONDS_PER_MINUTE` comes in only through the precompiled header, and
  try-func's VC10 compile of COnscreenTimer::AddCounter has no Clock.h, so the name doesn't compile there. The note
  names it instead.
- `#define`s and existing names only, no new includes. Same bytes.

`tools/bare-literals.py --per-file`: script7.cpp 15 → 13, script6.cpp 13 → 7, cheat.cpp 4 → 0, cheat.h 3 → 3,
entryexits.cpp 6 → 5, onsctime.cpp 6 → 6, setpieces.cpp 6, script.h 5, tag.cpp 3 (notes only).
