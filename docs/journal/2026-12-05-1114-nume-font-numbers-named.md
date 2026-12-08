# 2026-12-05: (numE) font.cpp's numbers named, second pass (#4452)

num3's #4989 named font.cpp's glyph metrics (texture grid, glyph UVs, fonts.dat widths, FO_PS2_* sprites) and
commented what stays bare where it's used. The file had no #4452 note yet.

## Done

- font.cpp, invented (Android has the literals): `BUTTON_SPRITE_TOP` and `BUTTON_SPRITE_BOTTOM`, PrintChar's button
  symbol rect (2 and 19 at the current scale), beside num3's `BUTTON_SPRITE_WIDTH()` (17).
- A note after the includes listing what stays bare and where each is explained.

## Decided

- PrintChar's insets, the tokens, buffers, the character maps and foreign_table stay as num3 left them, with his
  comments. The 255s are colour and alpha-fade full values.
- `#define`s only, no new includes. Same bytes.

`tools/bare-literals.py --per-file`: font.cpp 92 → 91 counted literals.
