# 2026-12-05: Stats.cpp's Physical.h and menusystem.h ahead of PlayerPed.h are headers it uses, so their FAKEMATCH goes (#4425, pchC)

**Done:** the `FAKEMATCH (#4425)` comment above Stats.cpp's `#include "Physical.h"` and
`#include "../FrontEnd/menusystem.h"` becomes a plain comment. No code changes.

**Why:** the unit uses both headers: it calls `CMenuSystem::NumMenusInUse()` (twice) and reads CPhysical's
`m_vecMoveSpeed` of the player's vehicle, bike and BMX. The tag was for the lines' place only: ahead of PlayerPed.h,
which puts NumMenusInUse's copy (558dc0) between tag.h's and stuntjump.h's as in the original's run (fpb, #3751
7264435222), with ConstructStatLine (55a780) keeping its keys' numbers. rtagB showed the lines are still needed there
(#4425, 2026-11-30), and #4407's enumerator payment is gone. An include order of headers the unit reads anyway is
readable (CONTRIBUTING's 2026-11-24 ruling), as pchA's #5295 and #5296 are. Which headers gave the original's unit that
IL isn't known, and the comment says so.

**Gates:** in the PR.
