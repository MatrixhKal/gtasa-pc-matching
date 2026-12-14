# 2026-12-10: particle steps no longer follow the owner's address (detA, #4427)

**Done.** msnSan and msanA found five missions (HEIST2, SMOKE3, SWEET3, SWEET4, WUZI5) that played differently in two
builds of the same source, one with an unused function added. detA logged every `rand()` and `srand()` with its caller
and the generator's state, and hashed every ped, vehicle, object and the camera each frame, in both builds, from the
process's start. Padding `.text` reproduced it: 16, 48 or 1,008 bytes changed nothing; 4,112 bytes (one page more, so
`.data`, `.bss` and the heap all moved by 4 KB) gave exactly those five missions; 64 KB more gave all twelve tried.

The first call where the builds part, in HEIST2 at its frame 287: the moved build makes an extra `FxSystem_c::Play`
from `CExplosion::Update`, a car explosion's burst of burning fuel. That burst is counted by `FxParticlesThisFrame`
(#5184's helper for the #4956 particle fixes), whose step offset was `((u_native)pOwner >> 4) % 40`: the explosion's
address in `gaExplosion` (`.bss`). Moving `.bss` by 4 KB moves the offset by 16 ms, so the burst fell on another frame;
its fx system takes `rand()` numbers, and every random number after that differed.

`FxParticlesThisFrame` and `FxParticlesThisFrameAlong` take a number of the owner's own now (`ownerKey`): an entity's
`RandomSeed` (vehicles, peds, objects, planes, projectiles, the buoyancy's `CPhysical`), an explosion's slot in
`gaExplosion`, an emitter particle's slot in the fx manager's array. They still spread the emitters over the 40 ms
step; the count a second at each frame rate is unchanged.

**Learned.**
- An address used as a number in game logic makes the game follow the memory layout: another build, another
  allocator, ASLR. The other address uses in `src/` are identities (corona, shadow and marker ids) or visual phases
  (pickups' glow, a light's flicker), and `CEntity::CreateEffects`' entry-exit seed (`day + this`, #5365: PC's own).
- Two smaller layout shifts (16 or 48 bytes) and one of 1,008 bytes changed nothing: only `.bss` and heap moves
  reached the offset.

**Checked.** msnSan's kit: fpsF's save through the scene hook, each mission started at its spot, exact 30 fps, 75 s,
the world hashed every frame.
- **The 12 missions** (the 5 above and the 7 that differ run to run), this fix alone: the build and the same source
  padded by 4,112 or 65,552 bytes play HEIST2, SMOKE3, SWEET3, SWEET4 and WUZI5 identically, frame for frame
  (positions, speeds, `rand()` state, mission variables). Before it, 4,112 bytes changed all 5 and 65,552 all 12.
- **All 119 missions**, before: the build against itself (two runs) differs in 8 missions, against the 4,112-byte build
  in 14, the 5 above and CASINO9, SYN1 and VCRASH1 among them.
- **All 119 missions**, with this fix, the grain fix and the scene hook's new repeatable switch (#4427, detA): the
  build and the 65,552-byte build, two runs each, two at once on a loaded machine, match in 118. DES3 differs run to
  run in one mission variable (a car `GET_RANDOM_CAR_OF_TYPE_IN_AREA_NO_SAVE` picks), not between builds.

**Next.** The run-to-run differences are the streamer's and the population's real-time budgets, the load monitor and
the film grain's `srand(time(NULL))`: the grain is its own fix, the rest a scene hook switch (#4427, detA).
