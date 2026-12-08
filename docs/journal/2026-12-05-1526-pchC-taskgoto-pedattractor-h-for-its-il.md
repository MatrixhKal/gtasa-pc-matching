# 2026-12-05: TaskGoTo.cpp reads PedAttractor.h first instead of the IL-only audio headers (#4416, pchC)

**Done:** TaskGoTo.cpp no longer reads AEPedSpeechAudioEntity.h and AEPedWeaponAudioEntity.h on its first lines (the
unit names nothing of theirs). PedAttractor.h, a header it uses (CPedAttractor, GetPedAttractorManager, CPedTaskPair's
CTask), moves from among the ped headers to the first line, ahead of Physical.h and pathfind.h (both used too). Same
bytes and `.bss`, so the FAKEMATCH of #4416 goes.

**Why there:** the original's TaskGoTo.obj has CPathNode::GetCoors(CVector &) const's copy (667310) between CVector2D's
operator= (6672f0) and CPed::GetDesireadHeading (667380), so pathfind.h's bodies were read on Ped.h's side, after
enough of the unit's own IL that GetCoors doesn't wait on CVector's precompiled constructor (inc3, fpb, #4416).

**Measured** (one-unit compiles with the build's flags, scratch kit `fm/pchC/r13/kit`, pchA's one.py and sweep1.py;
"kept" = the copies LINK keeps from TaskGoTo.obj, the original's evidence; on 23302c35f). AEPedWeaponAudioEntity.h
dropped, and each of the unit's 54 other include lines moved into AEPedSpeechAudioEntity.h's place:
- no audio line: 44 kept copies out of order (each audio line alone: 44 too);
- **PedAttractor.h: 0 out**, `.bss` the same;
- PedGroup.h (which includes PedAttractor.h): 0 out, `.bss` the same, but 22 unkept copies out against 16;
- Ped.h, PlayerPed.h, copped.h, TaskGangs.h: 1; Vehicle.h: 1 and `.bss` differs; TaskCarAccessories.h 5, TaskBasic.h 6,
  TaskSecondary.h and PedIntelligence.h 7, TaskCar.h 8, TaskGoTo.h, TaskAnims.h and TaskPolice.h 15, Route.h 24;
  every other line 44 to 51.

Which header gave the original's unit that IL isn't known; PedAttractor.h is one of the unit's own, so the form is an
include order (CONTRIBUTING's 2026-11-24 ruling), as pchA's #5295 and #5296 are.

**Gates:** in the PR.
