# 2026-12-05: the moon shows its phases (GTA_FIXES, from SilentPatch, spK, #5007)

**Done.** SilentPatch's "moonphases now show up correctly, like on the PS2 version (only when playing in 32-bit color
mode)" (SilentPatch for GTA SA, MIT, by Silent, used with his permission; its `MoonphasesFix`, by aap, which wraps the
original's mask draw at 713c4c), rewritten as plain source under `GTA_FIXES` in `CClouds::Render` (clouds.cpp), with
the colour write mask it needs added to the Linux port's renderer.

**Cause, in our source.** The moon is three sprites. The first, untextured, adds full alpha over the moon's square
(source alpha, one). The second is `gpMoonMask`, particle.txd's `lunar` (32x32 A8R8G8B8, black, alpha 0 in a disc and
255 around it, read from the install in place), moved across the moon by the day of the month (`ms_nGameClockDays /
31`). It is meant to take the alpha away where the Earth's shadow falls. The third is the moon's corona texture,
blended by the destination's alpha (destination alpha, one), so only what still has alpha shows. PC draws the mask
with (source alpha, one) as well, which adds to the frame's alpha and takes nothing away. The moon is always full.

**The change.** Under `#if defined(GTA_FIXES)`, around the mask's sprite only: the blend is (source alpha, zero), so
the frame's alpha becomes the mask's; the colour channels aren't written (D3D9's `D3DRS_COLORWRITEENABLE` set to
alpha, through `RwD3D9SetRenderState`, as RenderWare has no render state for it); the alpha test is off, which would
skip the mask's alpha-0 pixels. After it, all four channels and the alpha test function as they were. SilentPatch also
loads a 64x64 `lunar.png` of its own in place of the mask; it's the same disc as the game's, so the game's is kept.
It needs a back buffer with alpha: RenderWare's D3D9 driver takes A8R8G8B8 for a 32-bit mode when the adapter has it
(d3d9device.c); the 16-bit modes have none, as SilentPatch says.

**The ports.** clouds.cpp is shared, so the port's RWMBR gets the colour write mask as the stencil states came in
(#4451): `render_null.cpp`'s `RwD3D9SetRenderState` takes `D3DRS_COLORWRITEENABLE` to barstate.cpp's new
`RwOpenGLSetColorWriteMask`, which queues a new `rqColorWriteMask`. GL ES 2 sets `glColorMask`; Vulkan and Metal put the
mask in the pipeline (and its cache key), as the blend is. The port's stand-in d3d9.h gets the state's name and bits.
In the clang-built Windows exe, `RwD3D9SetRenderState` is now a name both render sets define, so modernrender.py's
dispatcher sends it to the renderer chosen.

**Next.** SilentPatch's patches in SilentPatchSA's other files that CHANGELOG-SA.md doesn't list.
