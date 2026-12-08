# 2026-12-05: (numI) the save files' and small core files' numbers named (#4452)

Seven files with no #4452 note yet: SaveLoad/PCSave.cpp, GenericGameStorage_overlap.cpp, Core/General.cpp,
SurfaceTable.cpp, Stats.h, inifile.cpp and the ports' Arch64Serialize.h. Most of what's in them is buffers, unit
arithmetic and sizes, so most get only the note.

## Done

- SurfaceTable.h, invented (Android has the literals): `SURFACE_TYRE_GRIP_SCALE` (10.0f) and `SURFACE_WET_MULT_SCALE`
  (100.0f), the fixed point surfinfo.dat's tyre grip and wet multiplier are kept in, a byte each (LoadSurfaceInfos,
  GetTyreGrip, GetWetMultiplier).
- inifile.cpp: the peds' default is population.h's `POP_DEFAULT_MAX_PEDS` (Population.cpp's initialiser uses it).
- Arch64Serialize.h (GTA_PORT only): CRunningScriptSerialize's 8, 8 and 34 are script.h's
  `SCRIPT_TEXT_LABEL_LENGTH`, `MAX_STACK_DEPTH` and `NUM_LOCAL_VARIABLES`. They stay defined there once, and the note
  says so: the header doesn't include script.h, and a port-only include could break port builds no gate here checks.
- Stats.h: sStatMessageStruct's TextLabel and LastMissionPassedName are 8-character GXT keys (script.h's
  `SCRIPT_TEXT_LABEL_LENGTH`, not included; script3.cpp copies the name with it).
- Notes in PCSave.cpp, GenericGameStorage_overlap.cpp and General.cpp.

## Decided

- General.cpp's `* (180.0f / PI)` stays: Maths.h's RADTODEG multiplies by 180.0f and divides after, which is a
  different float result.
- Left bare: line and text buffers, the months 1-12 (each with its MONTHn key), DeleteSlot's unused 300000 (the
  DWARF's constant), the 4-byte alignment test, `MAX_PATH - 3`, the port static_asserts' sizes, the angle arithmetic,
  LimitRadianAngle's +-25 clamp, the eight node headings, gta3.ini's 0.5-3.0 range and the cars' 12.
- `#define`s and existing names only, no new includes. Same bytes.

`tools/bare-literals.py --per-file`: SurfaceTable.cpp 11 → 7, inifile.cpp 8 → 7; PCSave.cpp 12,
GenericGameStorage_overlap.cpp 9, General.cpp 12, Stats.h 10 and Arch64Serialize.h 10 keep their counts (notes).
