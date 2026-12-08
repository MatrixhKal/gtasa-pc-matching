# 2026-12-06: a fence hides its own model's floor and walls (#5421)

**Done.** The user (Mac, Metal) saw the caged footbridge over the tracks near Unity Station draw dark behind its
chain-link mesh: through the strands, the walkway's own ramp and frames were missing and the tracks or the sky showed
instead. It is PC's own behaviour, on every renderer, and comes from the model's mesh order.

**Cause.** The footbridge is one model, `lasbrid1_LAS` (LAs.ide 4882, flags 0x200004: draw last, no back-face
culling; one instance in `las_stream3.ipl` at 1874.5, -1955.9, 17.1). Its six meshes are, in the DFF's order:
`newcut3_LAS`, `lasjmfence1` (the mesh: DXT3, 128x128, one level, an antialiased mask whose alpha runs through every
value from 0 to 15), `ws_trans_concr`, `Heliconcrete`, `combrd1` (the walkway's floor) and `dukbridmet1_LAS` (the
cage's hoops). The entity is drawn from the sorted alpha list (`CVisibilityPlugins::RenderEntity`, reference 100
outdoors). The fence's texels from the reference up to opaque blend over whatever is already drawn and write depth, so
the floor, frames and ramp drawn after it fail the depth test behind every strand: what shows there is what was drawn
before, the tracks below or the sky. Up close the strands are magnified, their soft edges wide, and the hole is big,
which is the user's "huge and blurry" mesh with darkness behind it. RenderWare's mesh builder puts translucent
materials last (`bameshop.c`'s `SortPolygons`), but a streamed DFF's mesh list keeps the exporter's order.

**Fix (GTA_FIXES).** `CAtomicModelInfo::SetAtomic` puts the geometry's meshes in the builder's order once, as the
model is set up: solid materials first, translucent ones (a raster format with alpha, 1555/4444/8888, or a material
colour below 255 alpha, `SortPolygons`' test) after, each group keeping its order. Every atomic model gets it, so the
fences in front of houses the user mentioned are covered too. The helper and its call are compiled only under `GTA_FIXES`,
so PC's code is untouched and the matching builds are byte for byte the same.

**How it was found.**
- The IPLs (binary ones in gta3.img) around Unity Station gave the footbridge, and its DFF's material list and
  binmesh gave the order. The texture's alpha histogram (its DXT3 blocks) showed the soft edges.
- Scene hook (`scene-hook.patch`) scenes on the walkway at 02:35 and 12:00: the Windows non-matching exe under wine
  (D3D9) and the Linux port's x86-64 Vulkan build drew the same frames, ramp and frames cut behind the strands in
  both, so it isn't a port bug. On the Mac, headless Metal (mtl1's offscreen layer) with the user's `gta_sa.set` and
  `settings.ini` (mip mapping on, FX quality very high, draw distance 1.8, widescreen, FXAA), at 3456x2234 through a
  test-only extra video mode and the hook's `GTASA_SCENE_MODES`, showed the same.
- Ruled out: the port's alpha test (barstate.cpp sends PC's reference and function as mtl1 found), mipmaps (the fence
  texture has one level, sampled with no mip filter), the user's settings and the resolution (the same at 800x600
  and at 3456x2234).

**Before and after** (camera 1879, -1943.9, 19.7 looking down the east ramp): the portal frames and parapet behind the
side mesh were stippled through with the tracks before, and are whole after; nothing else in the frame changes. The same
in D3D9 (the non-matching exe, `--fixes` for after, under wine) and Vulkan at noon, and Metal at 3456x2234 at night. Frames: the wiki's `images/fence-mesh-order-before.png` and
`images/fence-mesh-order-after.png`.

**Learned.** A Mac shows up at either 192.168.100.59 or .73 (DHCP); check both. The scene hook's output paths on the
Mac must be absolute: the game's working directory isn't the script's.
