# 2026-12-10: the extinguisher puts fires out at high frame rates again (ext1, #5603, after #5000)

**Done.** The user couldn't finish Burning Desire on the x86-64 port at a high frame rate: the extinguisher left the
fires burning. A scratch hook in a copy of `scene-hook.patch` (not committed) starts a strength-3 script fire 3 m ahead
of CJ at Grove Street (Burning Desire's big fires are `START_SCRIPT_FIRE ... 3`), gives him an extinguisher, sprays it
at the fire through `CWeapon::Fire` from 3 s to 33 s of game time and logs the fire's strength every 250 ms. x86-64
port, Vulkan on RADV (RX 5700 XT), 800x600, the rate held by `$GTASA_SCENE_FPS` or uncapped. Spraying until the fire
went out (to the log's 250 ms):

| build | 30 fps | uncapped (~480 fps) |
| --- | --- | --- |
| main (2eb3b3e90) | 2.25-2.5 s | never (3.0 to 2.52 in 30 s) |
| fix | 2.0-2.25 s | 2.0-2.25 s |

**Learned.** #5000 (fps2) limited the area weapons to a shot every 40 ms. That's right for what a shot does once in
fixed amounts (a round, a ped's damage event, a tag's 8 alpha), but not for the extinguisher: a shot puts out water on
the first frame it reaches a fire, `ExtinguishPointWithWater`'s `2 / 50 * time step` of strength, so one frame's worth.
PC's shot a frame made that 2 of strength a second at every rate; after #5000 it was 50 / fps a second, below a fire's
growth back within its level (0.1 a second) above 500 fps. The 2026-12-04 fps2 entry's "or puts a fire out" missed it.

**Decided.** `CShotInfo::Update` gives the extinguisher's shot the water of the 40 ms it stands for (a frame's when the
frame is longer): 2 a second at every rate, as PC at any rate. `AREA_WEAPON_SHOT_INTERVAL_MS` moved to Weapon.h for it.
