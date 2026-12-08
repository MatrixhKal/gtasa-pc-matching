# 2026-12-05: Frontend_PC.cpp's Pad.h ahead of Frontend.h is a header it uses, so its FAKEMATCH goes (#4361, pchC)

**Done:** the `// FAKEMATCH (#4361)` on Frontend_PC.cpp's `#include "../Core/Pad.h"` goes, and the comment above it and
Frontend.h's note about it say the header is one the file uses. No code changes. Radar.cpp's site went with rdx's
empty-`.pch` build (#4383), so this was the issue's last one.

**Why:** the unit uses Pad.h (CPad::UpdatePads, GetPad, the mouse state; 41 references), and Android's Frontend_PC.cpp
includes it too, after fx.h. The tag was for the line's place only: ahead of Frontend.h, so that GETTIMEINMILLISECONDS's
body isn't below the precompiled CTimer::GetCurrentTimeInPauseMode in the unit's IL and DrawContollerScreenExtraText
(57d8d0) and DisplayHelperText (57e240) aren't held (fea, #3751). It's still needed: with Pad.h back after fx.h (and
#4979's PedIntelligence.h kept first), CheckRedefineControlInput and DrawContollerScreenExtraText are out (2 kept
copies out of order, one-unit compile on 23302c35f). An include order of a header the unit reads anyway is readable
(CONTRIBUTING's 2026-11-24 ruling), as pchA's #5295 and #5296 are. Which header gave the original's unit that IL isn't
known, and the comment says so.

**Gates:** in the PR.
