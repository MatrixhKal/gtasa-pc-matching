# 2026-12-05: Camera.cpp's World.h and Entity.h ahead of Camera.h are headers it uses, so their FAKEMATCH goes (#4424, pchC)

**Done:** the `FAKEMATCH (#4424)` comment above Camera.cpp's first two includes, `World.h` and `Entity.h`, becomes a
plain comment. No code changes, so Camera.cpp's count windows don't move.

**Why:** the unit uses both headers all through (CWorld, CEntity, CColPoint, gaTempSphereColPoints, CLEAN_UP_REFERENCE),
and Android's Camera.cpp includes both, after Timer.h and Camera.h. The tag was for the lines' place only: ahead of
Camera.h, so that under precompiled_mfirst.h the unit's own records start after the `.pch`'s CMaths::Tan, ASin and
CVector::operator!= (509740-509760), ahead of CCamPathSplines' (5097b0) as in the original's run (fpc, #3751). incA
showed no `.pch` list does it instead (#4424, 2026-12-02). An include order of headers the unit reads anyway is readable
(CONTRIBUTING's 2026-11-24 ruling), as pchA's #5295 and #5296 are. Which headers gave the original's unit that IL isn't
known, and the comment says so.

**Gates:** in the PR, with count-windows `--shifts -2:2 --check` at Camera.cpp's recorded windows.
