# 2026-12-10: each camera pickup gets its own night glow (fixD, #4427)

**Done.** bugInv's row 13 (#4427). `CPickups::DoPickUpEffects` gives a snapshot (camera) pickup a corona at night
(before 05:00, or with night or infrared goggles on) when the player isn't looking through the camera. PC registered it
with ID `(u_native)&pPickUp + 29`: the address of the function's local `pPickUp`, not the pickup's address.
`CEntity::PreRender` calls `DoPickUpEffects` for every pickup object from the same stack depth, so every snapshot in
range gave the same ID. `CCoronas::RegisterCorona` looks a corona up by its ID, so the second and later pickups each
frame took over the first one's slot and moved it. Only one glow was drawn, at whichever snapshot came last in that
frame's pre-render order: steady for a still camera, jumping between them when the order changes. Android has the same
line. The ID is now `(u_native)pPickUp + PICKUP_CORONA_ID_OFFSET`, the pickup's own address (`FindPickUpForThisObject`
never returns NULL: it falls back to `aPickUps`). The pickups' other coronas use `(u_native)pEntity`, the object's
address. That's a pool address, so it can't meet an `aPickUps` one.

**Checked.** A scratch tree had the scene hook, a probe and `$FIXD_FIX` to choose between the two IDs in one binary. It
ran as the i386 GL ES port on llvmpipe, on a private 1280x720 Xvfb.
- **The scene:** a new game at 02:00, with a fixed camera over two San Fierro snapshots: pickups 107 (-2802.75, 375.38,
  36.5) and 128 (-2765, 375, 15), and pickups 142 (-2591, -16, 17) and 144 (-2593, 56, 16).
- **The pickups:** INITIAL makes all 50 snapshots. fpsF's saves have none left: every one has `SNAPSHOTS_TAKEN` 50/50,
  so a new game's state was used.
- **The IDs:** before the fix, the probe logged one ID for every snapshot in every frame (0xffff68c1 under
  `setarch -R`). After it, each snapshot had its own ID.
- **The frames:** 30 frames (one every 10 game frames) per run.
  - Before: only the last pickup registered glowed. The first one's 40x40 box held at the unlit scene's level in all 30
    frames (peak grey 59 at 107; mean 24-29 at 142).
  - After: both glow in every frame (peak 67-135 at 107; mean 41-82 at 142). The last pickup's glow is the same as
    before.
- **Build:** the Linux port (i386, nix shell, GL ES and Vulkan) builds.
