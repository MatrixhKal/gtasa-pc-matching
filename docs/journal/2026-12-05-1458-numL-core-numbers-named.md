# 2026-12-05: (numL) the last core, control, save and renderer files' numbers named (#4452)

The final sweep of #4452, second part: SurfaceTable.h, World.h, user.cpp, obrstr.h, FileLoader.h, Directory.cpp,
Debug.cpp, restart.cpp, curves.cpp, pcsave.h, zonecull.cpp, Streaming.h, PostEffects.h, PlayerSkin.cpp and fxInfo.h
had 2-4 counted literals each and no #4452 note.

## Done

- SurfaceTable.h: the adhesive limits are `NUM_ADHESION_GROUPS * NUM_ADHESION_GROUPS`, as SurfaceTable.cpp indexes
  them.
- user.h: `PLACE_NAME_TIMER_FRAMES` (250) for CPlaceName's timer (real name unknown).
- zonecull.h: `CULLZONES_UPDATE_FRAME_MASK`, `CULLZONES_UPDATE_CAMERA_FRAME` and `CULLZONES_UPDATE_PLAYER_FRAME`
  for CCullZones::Update's every-eighth-frame lookups (real names unknown).

## Decided

- World.h's 32 temporary colpoints are ColPoint.h's `MAX_COLLISION_POINTS`, but World.h only forward-declares
  CColPoint, so the note names it instead of adding an include. pcsave.h's 260 is MAX_PATH, likewise (no windows.h).
- Notes for the rest: SurfaceTable.h's and FileLoader.h's bit-field widths, obrstr.h's and Debug.cpp's string sizes,
  Directory.cpp's 4-byte tag, restart.cpp's far-away search starts, Streaming.h's file name, fxInfo.h's (min, max)
  ranges.
- No note for the obvious arithmetic: curves.cpp's milliseconds to seconds (0.001f), PlayerSkin.cpp's 360 degrees,
  PostEffects.h's triangle (3 corners) and quad (6 corners, two triangles), already commented with their offsets.
- `#define`s and existing names only, no new includes. Same bytes.

`tools/bare-literals.py --per-file`: SurfaceTable.h 4 → 3, user.cpp 2 → 0, zonecull.cpp 2 → 0; the others keep their
counts (notes only).
