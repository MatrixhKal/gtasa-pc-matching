# 2026-12-10: an info, bribe, kill-frenzy, property or save pickup's message colour reads slot 0 (fixE, #4427)

**Done.** `CPickups::DoPickUpEffects` left `Index` (the `aWeaponDisplay` slot that colours a pickup's floating message)
unset for the bribe, info, kill-frenzy, property and save game pickups. It's 0 for them now, Android's form (bugInv's row
14). Hardening: zsrv approved it although the stock game can't reach the read.

**Learned.** `Index` is read only for the floating message, which needs the out-of-stock or for-sale pickup type, a bonus
or clothes model, or a revenue pickup. fixC found all 334 `CREATE_PICKUP`s of main.scm and script.img pass type 3 or 15.
In the 119-mission run, the save (1277), property (1272), info (1239) and bribe (1247) pickups had `Index` unset, but
none had a message flag. 102 message reads were all the revenue pickup's slot 53. A constructed info pickup of the
out-of-stock type (7), as a script mod's `CREATE_PICKUP` would make it, read `aWeaponDisplay[-13416]` before the fix, with PC's
unset value emulated as fixC did. After the fix it reads `[0]`.

**Checked.** The before/after scratch run above, and the 119 missions from fpsF's save (exact 30 fps,
`GTASA_SCENE_REPEATABLE`, 75 s each) with and without fixE's four fixes. 119 of 119 had the same trajectories and world
hashes (256,597 frames). The i386 Linux port builds.
