# 2026-12-05: PedGroup.cpp's first include, TaskAttack.h, is a header it uses, so its FAKEMATCH goes (#4392, pchC)

**Done:** the `// FAKEMATCH (#4392)` on PedGroup.cpp's first line, `#include "../Task/TaskAttack.h"`, becomes a plain
comment. No code changes.

**Why:** #4392 tagged the line as there only for its IL. PedGroup.cpp uses the header, though:
`CPedGroupIntelligence`'s threat code builds a `CTaskComplexKillPedOnFoot` (TaskAttack.h), and Android's PedGroup.cpp
includes it too, after TaskCarUtils.h. So the form is an include order of a header the unit reads anyway, which is
readable (CONTRIBUTING's 2026-11-24 ruling), as pchA's Pad.h in TaskAttack.cpp (#5295) and TaskCar.h in Collision.cpp
(#5296) are. What the order does is unchanged: TaskAttack.h reaches Placeable.h through PedModelInfo.h, ClumpModelInfo.h,
BaseModelInfo.h and Camera.h ahead of PedAttractor.h's `<vector>`, which keeps AllocateDefaultTasks (5f8180) and
GetClosestGroupPed in cl's later round (aud143, #4392). Which header gave the original's unit that IL isn't known, and
the comment says so.

**Gates:** in the PR.
