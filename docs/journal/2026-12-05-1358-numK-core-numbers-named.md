# 2026-12-05: (numK) the core, front end and streaming files' numbers named (#4452)

Sixteen small Core, Maths, win, FrontEnd and cdstream files had 3-7 counted literals each and no #4452 note.

## Done

- FileMgr.h, invented and marked `real name unknown` (Android has the literals): `FILEMGR_DIR_NAME_SIZE` (the two
  directory names and Initialise's getcwd) and `FILEMGR_READ_CHUNK_SIZE` (LoadTextFile's 0x4000 reads).
- references.h, invented: `NUM_REFERENCES` (aRefs, Init's loop and the list's last).
- win/event.cpp: controllerconfig.h's `JOYBUTTON_SIXTEEN` for the two joystick button loops (the states 0 to 15 are
  buttons 1 to 16, `ButtonNum + 1`).

## Decided

- Notes for what stays bare: Crime.cpp's detection ranges and the good citizen's message time and points;
  EulerAng.cpp's 3x3 matrices and 16 * FLT_EPSILON (Shoemake's); obrstr.cpp's 128-byte strings and base 10;
  General.h's 4-byte rounding, rand()'s 15 bits and the random floats' scales; Profile.cpp's bar colours; Game.cpp's
  .dat name and white; zones.h's 10 gangs (PedType.h's NUM_GANGS, not included) and bit-field widths; Entity.h's
  bit-field widths and WindTabel's 16; Debug.h's text buffer and gString2; event.cpp's keys below 255 and
  LastFiveKeyPresses; loadingscreen.h's message sizes; Frontend.h's MAX_PATH; eecdstream_osw.cpp's name size,
  semaphore count and thread stack. hud.h's existing comments on its 400 and 7 are tagged (#4452).
- `#define`s and existing names only, no new includes. Same bytes.

`tools/bare-literals.py --per-file`: FileMgr.cpp 5 → 0, references.cpp 3 → 0, event.cpp 5 → 3; the others keep
their counts (notes only).
