# 2026-12-11: the camera's near clip after a player rebuild reads computed bones (camA, #4427)

**Done.** msanA's MemorySanitizer run of HEIST9 (#4427) found `CCamera::ImproveNearClip` reading uninitialised memory:
the player's bone matrices, through `CPedModelInfo::AnimatePedColModelSkinnedWorld`, on the frame a script rebuilt the
player (`CClothes::RebuildPlayer`: new clothes, a haircut, the fat and muscle stats). The rebuild makes a new clump,
whose hierarchy's matrices `RpHAnimHierarchyCreate` allocates and leaves unset. `Dress`'s `SetModelIndex` computes them
with `UpdateRpHAnim`, but from keyframes no animation has written yet (the anims are given back after it), and the
player's `PreRender`, which computes them from the anims, comes after the camera in the frame. So the camera's near clip
was made from the allocation's garbage for that one frame. Android's `RebuildPlayer` and camera are the same.

On every other frame the camera reads the matrices of the frame before (the ped's `PreRender` is after the camera).
`RebuildPlayer` now keeps the old clump's last matrices and puts them in the new hierarchy when it has the same number
of bones (it is the same skeleton, the player hasn't moved): the camera reads the last computed bones, as on any other
frame, and the next `PreRender` computes the new ones as before.

**Checked.** A scratch tree (the scene hook and a test block that calls `RebuildPlayer` at a set time, before the
scripts and the camera) on the x86-64 headless null port:

- MemorySanitizer (msanA's build: clang -O1, MSan libc++, origins): the forced rebuild on foot reports
  `ImproveNearClip` once before and not after; HEIST9 (75 s from its start) twice before, none after. The other reports
  (`RemoveDistantCars`, `ResolveReferences`, `RwMatrixMultiply`) are the same in both, and not this change's.
- Plain builds (clang -O1): the near clip, frame by frame through the forced rebuild, is the same before and after
  (0.3, the clip on foot: the rounded garbage there gave the same value), and so is the per-frame world hash.
- 119 missions (fixA's list), 75 s each at 30 fps with `GTASA_SCENE_REPEATABLE`, before against after: 119/119
  identical (fm.log and the per-frame hash), 256,597 frames.
- The Linux port (i386, nix shell) builds.
