# 2026-12-05: the rear left light goes out with its own tail light (GTA_FIXES, from SilentPatch, spJ, #5007)

**Done.** SilentPatch's "fix damage state of vehicle rear lights both using RIGHT_TAIL_LIGHT" (SilentPatch for GTA SA,
MIT, by Silent, used with his permission; a 1.0 patch at 6e1d4e in `SilentPatchSA.cpp`, not in its changelog, so not
on #5007's checklist), rewritten as plain source under `GTA_FIXES` in Vehicle.cpp.

**Cause, in our source.** `CVehicle::DoVehicleLights` decides which lights may shine from the damage manager:
`bUseFR`/`bUseFL` test `RIGHT_HEADLIGHT`/`LEFT_HEADLIGHT` and `bUseRR` tests `RIGHT_TAIL_LIGHT`, but `bUseRL` tests
`RIGHT_TAIL_LIGHT` too. `CDamageManager::ApplyDamage` smashes the light of the panel it damages (panel N is light N,
so the rear left panel is `LEFT_TAIL_LIGHT`). So a car with its rear left smashed kept both tail lights and brake
lights, and one with its rear right smashed lost both.

**The change.** Under `#if defined(GTA_FIXES)`, `bUseRL` tests `LEFT_TAIL_LIGHT`; the original line is in the `#else`.

**Next.** #5007's table.
