# 2026-12-05: (numH) the IK chains', bone nodes' and ped IK's numbers named (#4452)

IKChain.cpp, BoneNode.cpp and PedIK.cpp, with no #4452 note yet.

## Done

- BoneNode.h, invented: `NUM_BONE_NODES` (128, BoneNodeManager_c's pool: its array and Init's loop) and
  `NUM_BONE_INFOS` (32, the bones an IK chain can move: both ms_boneInfos, GetIdFromBoneTag's search and SetupBones'
  temporary list, as a bone is in a chain at most once). IKChain.h, invented: `NUM_IK_CHAINS` (32, IKChainManager_c's
  pool and Init's loop).
- Existing names: TaskBasic.h's `IK_MANAGER_NUM_SLOTS` for IKChainManager_c::Update's pass per slot, PedIK.h's
  `PEDIK_EVERYTHING_USED` for CanAcceptLookAt's flag 0x10.
- PedIK.cpp: a note only. Its angles are its statics' first values (named in place, as numA left the camera's), and
  the rest are near-zero tests and one blend threshold.

## Decided

- Left bare, each file's note says so (Android has them as literals): the angle conversions (180 / PI), the near-zero
  lengths and slopes, the facing and reach thresholds, CanAccept's 999 for no range and the look ats' 20, BoneNode's
  45 degrees and 3 by 3 matrix, and the bones' limits in ms_boneInfos.
- `#define`s and existing names only, no new includes. Same bytes.

`tools/bare-literals.py --per-file`: IKChain.cpp 14 → 10, BoneNode.cpp 13 → 11; PedIK.cpp 19 (its note only).
