# 2026-12-05: (numE) the road signs' and car plates' numbers named, second pass (#4452)

num4's #5010 named CustomRoadsignMgr.cpp's `ROADSIGN_LINE_VERTICES` and commented its corners and font cells; num5's
#5034 commented CustomCarPlateMgr.cpp's plate text, charset grid and palette lines. Neither file had a #4452 note.

## Done

- CustomRoadsignMgr.h, invented (Android has the literals): `ROADSIGN_MAX_LINES` (CreateRoadsignAtomicA's four texts
  and materials, and DESTROY_ROADSIGN_PARTS' loop) and `ROADSIGN_LINE_TRIANGLES` (the geometry's triangle count and
  each line's two triangles in `tlist`).
- CustomCarPlateMgr.h, invented: `CARPLATE_CHARSET_COLUMNS`, platecharset's four characters to a grid row; the
  character's source is now `(PY * (CARPLATE_CHAR_HEIGHT * CARPLATE_CHARSET_COLUMNS) + PX) * CARPLATE_CHAR_BYTES`
  (the bracketed product is the 64 it was, folded).
- A note after the includes of each file for what stays bare.

## Decided

- Left bare, in the notes: the text colours and full alpha, the material's lighting, the line height's 0.95f, the
  lines' places by line count, the corner subscripts, the font cells (num4's and num5's comments), the dummy line's 16
  (2DEffect.h's `ROADSIGN_LINE_LENGTH` would need a new include), the texture name's 10, the plate palette's clamps.
- `#define`s only, no new includes. Same bytes.

`tools/bare-literals.py --per-file`: CustomRoadsignMgr.cpp 143 → 143 (the names replaced declarations and `* 2`s the
scan doesn't count; 116 of the rest are getCharPXPY's cells), CustomCarPlateMgr.cpp 47 → 46.
