# 2026-12-05: Sprite.cpp's Camera.h ahead of sprite2d.h and CalcHorizonCoors defined last are readable orders, so their FAKEMATCH goes (#4358, pchC)

**Done:** both `FAKEMATCH (#4358)` comments in Sprite.cpp become plain comments. No code changes.

**Why:** neither form adds anything the unit doesn't need:
- Camera.h ahead of sprite2d.h is an include order of two headers the unit uses (TheCamera, and CSprite2d's vertex
  helpers); Android's Sprite.cpp has sprite2d.h first.
- CalcHorizonCoors defined after the second Set4Vertices2D is a definition order; libGTASA's DWARF has it at
  Sprite.cpp:208, after CalcScreenCoors.

Both are there for IL: under the empty `.pch` they put GetViewMatrix's copy (70cdd0) ahead of AddTrilistIndices'
(70cde0) and hold CalcHorizonCoors after the Set4Vertices2D pair (70e3e0), as the original has them, standing in for
~37,156 bytes of the original unit's own IL (spr, journal 2026-11-29-0353). incB showed no `.pch` list can do it instead
(#4358, 2026-12-02). An include order and a definition order are readable forms (CONTRIBUTING's 2026-11-24 ruling:
"a statement or declaration order ... needs no FAKEMATCH tag, even where libGTASA or Android says the original
differed"), as pchA's #5295 and #5296 are. Where the original's IL came from isn't known, and the comments say so.

**Gates:** in the PR.
