# 2026-12-08: the lock-on marker is drawn again (tgtA, #4427)

The user, playing main's x86-64 Linux build on Vulkan (c43c5e023): "there's an issue with the target indicator, i don't
see it in the vulkan build". That indicator is the marker over a locked-on target: three triangles around a ped, from a
pad or the lock-on aim.

**Done.**

- **Reproduced headless.** The x86-64 SDL2 port of main ran on a private Xvfb, GL ES 2 on llvmpipe and Vulkan on
  lavapipe (`side-by-side.py renderers`, grove-noon). The scene hook had one extra line: `CWeaponEffects::MarkTarget(0,
  the player's position, ...)` every frame, as `CPlayerPed`'s lock-on calls it. Neither renderer drew the marker. It
  was not a Vulkan bug: the user plays on Vulkan only.
- **Cause: #5494 (wrapA), merged after v0.2.0.** `CWeaponEffects::Render`'s clear test became a signed difference:
  `clearTargetTimer && (Int32)(now - clearTargetTimer) > 0`. But `MarkTarget` sets `clearTargetTimer` to -1, meaning
  "held, don't clear". PC's unsigned `clearTargetTimer < now` never passes for 0xffffffff. The signed difference makes
  it `now + 1`, which is always past. So every mark was cleared in the same frame's `Render`, before it was drawn.
- **Fix.** The test leaves out -1 as well as 0 (`src/Game/Weapons/WeaponEffects.cpp`). The wrap fix still holds for
  real clear times.
- **Frames after the fix.** GL and Vulkan both draw the three triangles, a black outline (blend ZERO/ZERO) under the
  health colour (SRCALPHA/INVSRCALPHA). The two frames are alike: whole-frame PSNR is 33.1 between the renderers,
  against 32.4 before.

**Learned.**

- **The same flag fed more than the pad's marker.** It also covered the heat-seeker's and the Hydra's lock-on box
  (`TARGET_FLIGHT`, from `CCam` and `CVehicle`). `m_bLockedOn` is only set inside that branch of `Render`, so
  `CWeaponEffects::IsLockedOn(0)` stayed false. A heat-seeking rocket never locked (`CWeapon::Fire`), and a Hydra's
  homing missile never fired locked (`CVehicle`).
- **No render path was involved.** The Vulkan prebuilt pipelines (#5522), shaderc warm-up (#5509), AllowTearing
  (#5524), HIGHDPI (#5538) and the RW headers (#5484) don't touch this. With the fix, both renderers draw the marker the
  same way.
- **No other sentinels.** In #5494's other signed-difference tests, no field is ever set to -1 or another sentinel.

**Next.** Nothing.
