# 2026-12-05: (numK) the animation, task, vehicle, object and other small files' numbers named (#4452)

Twenty-two small files had 3-16 counted literals each and no #4452 note: AnimManagerData.cpp, CutsceneMgr_overlay.cpp,
MemoryHeap.cpp, AnimBlendUpdate.cpp, TaskAnims.cpp, TaskBasic.h, TaskThreatResponse.cpp, TaskEmergencyServices.cpp,
ShotInfo.cpp, WeaponInfo.h, DamageMgr.cpp, WaterLevel.h, Vehicle.h, door.cpp, Gangs.cpp, Projectile.cpp,
BreakObject.h, CutsceneObject.cpp, fxManager.cpp, ColModel.cpp, AtomicModelInfo.cpp and clothes.cpp.

## Done

- TaskAnims.cpp and TaskEmergencyServices.cpp: AnimBlendAssociation.h's `ANIM_INSTANT_BLEND_DELTA` for the
  immediate aborts' -1000.0f, as numC's #5251 and numH's task PRs use it.

## Decided

- Most of these are Android's literals with nothing to name: blend deltas (4 and 8, numC's call), tuning, random
  chances, physics constants, format sizes. Each file gets a short note saying which. AnimManagerData.cpp's
  PED_TORSO-to-PED_JAW comment and WaterLevel.h's libGTASA column comment are tagged (#4452). WaterLevel.h keeps its
  64.0f written out because that comment ties the text's columns to libGTASA's.
- Gangs.cpp's gang numbers stay: gangwars.h names only the first five, and Gangs.cpp doesn't include it.
  CutsceneMgr's attachment rows keep their [3]: the CUTS_ATTACH_* enum has no count.
- DamageMgr.cpp's #4956 GTA_FIXES block is untouched.
- `#define`s and existing names only, no new includes. Same bytes.

`tools/bare-literals.py --per-file`: TaskAnims.cpp 6 → 5, TaskEmergencyServices.cpp 3 → 2; the others keep their
counts (notes only).
