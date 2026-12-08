# 2026-12-05: (numL) the last RenderWare, memory and collision files' numbers named (#4452)

The final sweep of #4452: the src/ files with 2 or more counted literals and no #4452 note. This PR covers the
RenderWare, memory manager, maths and collision ones: baworobj.c, baclump.c, rtanim.c, rwstring.c, rtquat.c,
uvanim/param.c, RwStuff/MemoryMgr.cpp, Quaternion.h, CompressedFloat.h, CollisionPlugin.cpp and ColAccel.h.

## Done

- MemoryMgr.cpp: InitScratchPad's 16384 is `sizeof(PC_Scratch)`, the scratch pad's bytes (osw.h, which the file
  includes).

## Decided

- baworobj.c, baclump.c and rtanim.c already say what their numbers are in comments (the free lists' default block
  sizes, the animation header's four ints and a real); those comments get the #4452 tag, in the form of numK's
  RenderWare notes (#5286).
- MemoryMgr.cpp's id stack keeps its 16 levels (MemoryMgr.h and Android write it too), CollisionPlugin.cpp its
  four-character tag and PC_Scratch[8] (the model past the 32-byte header), and ColAccel.h its byte-wide bit-fields.
  Each gets a short note.
- No note for the obvious arithmetic: rtquat.c's and param.c's degrees from radians (360 and 180 over pi),
  rwstring.c's rounding up to 4 bytes (already commented), and Quaternion.h's and CompressedFloat.h's w as v[3].
- `#define`s and existing names only, no new includes. Same bytes.

`tools/bare-literals.py --per-file`: MemoryMgr.cpp 2 → 1; the others keep their counts (notes only).
