# 2026-12-10: Smooth Gradients, a Display Setup row (band2, #5614)

**Done.** The user chose #5614's option C (band1's measurements: the banding is PC's own, from the colour filter's
gain of 1.5-2.1 on 8-bit buffers and the 8-bit ramp) as a setting: Display Setup > Advanced's **Smooth Gradients**
row, off by default, saved as `SmoothGradients` (settings.ini, the Windows registry), Restore Defaults off, taken at the
next swap on every renderer with no restart. docs/linux-port.md#smooth-gradients has the design.

- The row: `MENUOPT_ONOFF_SMOOTH_GRADIENTS`, `FED_SMG` after Resolution (sa_data_files#11, all five languages, not
  merged: the user reviews it; the `datafiles/sources` pin is its branch's commit). Advanced's Back moves to 400.
  `Frontend_PC.cpp`'s `GetSmoothGradients`, and `PortSmoothGradients` for the renderers (C, with the test override
  `$GTASA_PORT_SMOOTH_GRADIENTS`).
- The ports (GL, Vulkan, Metal; the Windows exes' GL and Vulkan are the same code): `glue/smooth_glsl.h`'s swap pass
  (the ramp's 16-bit values from a 256x2 RGBA8 table, read between entries, plus triangular noise of a level), 16-bit
  unorm back buffer, resolve, ramp copy and render targets where the device has them (GL ES 3.1 +
  `EXT_texture_norm16` or desktop GL 3.3; Vulkan `R16G16B16A16_UNORM` with blend, filter, blit; Metal always), the
  dither alone otherwise, said by the trace and the diagnostics line. Vulkan's and Metal's pipelines key on the
  attachment's format. The Windows SPIR-V table has the two new present shaders (vkspirv.py, ci-shell).
- D3D9: a 16-bit render target stands in for RenderWare's back buffer surface, camera textures are
  `A16B16G16R16`, the flip draws it through a ps_2_0 dither (fxc 10.1's bytecode) into the real back buffer; a lock
  converts to PC's 8 bits on the CPU. The toggle is the device reset the present interval's change already does.

**Learned.**
- D3D9's first run had the sunset sky's clouds 5 levels less green with the row on: PC's post-effects front buffer is
  a camera texture of **X8R8G8B8** (`_rwD3D9FindCorrectRasterFormat` for a 32-bit camera texture), whose alpha
  samples as 1, and the colour filter blends it with `SRCALPHA`. Its `A16B16G16R16` stand-in carried the back
  buffer's alpha (the clouds lower it). Fixed by setting the stand-in's alpha to 1 after each copy or drawing into
  it (`_rwD3D9SmoothFillAlpha`, a colour-write-alpha quad); the shift is now 0.2 at most, as on the ports. The ports
  never had it: their "565" target texture samples alpha 1 (GL_RGB, or the swizzle with 16-bit storage).
- PC's back buffer is `A8R8G8B8` where the device has it (`D3D9SetPresentParameters`); with an X8R8G8B8 one the D3D9
  row keeps PC's 8 bits.
- The scene hook's frames aren't repeatable from run to run (trees, clouds, birds move with the game's time, which
  depends on the load), so "Off is main" was checked on what stays still: the main menu's window, identical pixel for
  pixel (GL, llvmpipe), and the sky boxes (box shift 0.0 against main, the 8x8 differences the moving parts').

**Checked:** see the PR: Linux x86-64 GL and Vulkan on the RX 5700 XT (headless, private user folder, bwrap),
Windows x86 D3D9, GL and Vulkan on the GTX 1050 laptop (scene runs and the menu's toggle on each; its registry and
gta_sa.set restored). Not run: Metal (the test Mac was offline; CI builds it), MSAA with the row on beyond the trace,
Windows x64 (CI builds it).

**Later (2026-12-10).** The user tested the draft on Linux/Vulkan and asked for the row **on by default**: a missing
`SmoothGradients` key is On (written as 1), only `0` is Off (PC's picture), and Restore Defaults turns it On. The
`datafiles/sources` pin moved to sa_data_files main (763d967: #11's FED_SMG, merged, and #9's object.dat fix).
