# 2026-12-05: (numE) AEPCBankLoader.cpp's, Matrix.cpp's and hud_colour.cpp's numbers (#4452)

num4's #5014 named the bank requests' states and commented the FAKEMATCH block's channels; num5's #5029 commented
Matrix.cpp's temporaries and #5033 hud_colour.cpp's table. None of the three had a #4452 note.

## Done

- AEBankLoader.h, invented: `BANK_CDSTREAM_CHANNEL` (the loader's CdStream channel, field_66a's 4). CdStream.h's
  existing `CDSTREAM_SECTOR_MASK` for the two reads' `Sector & 0xffffff`.
- A #4452 note in each file: AEPCBankLoader.cpp (the FAKEMATCH block's subscripts, a lone sound's 4 sectors, the
  headroom's hundredths, the sector shifts, the pak name buffer), Matrix.cpp (the rotations' temporaries' subscripts),
  hud_colour.cpp (num5's table comment extended with GetIntColour's shifts).

## Decided

- The sector shifts (`>> 11`, `<< 11`) stay: CDSTREAM_SECTOR_SIZE is a size, and the shifts are as Android's code.
- `#define`s and existing names only, no new includes. Same bytes.

`tools/bare-literals.py --per-file`: AEPCBankLoader.cpp 140 → 139; Matrix.cpp and hud_colour.cpp comments only.
