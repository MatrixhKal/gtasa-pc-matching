# 2026-12-05: (numF) the D3D9 driver's numbers named (#4452)

num3's #4987 explained the format arithmetic of d3d9vertexdeclaration.c, d3d9convrt.c, d3d9dxttex.c,
d3d9vertexshader.c, skind3d9instance.c and baimage.c in block comments, but none of them said #4452, and
d3d9texdic.c (src/Game/RwStuff) had no pass at all.

## Done

- d3d9texdic.c, named (all invented, marked `real name unknown`; the file had no names for them):
  - `D3D9NATIVERASTERALPHA`, `D3D9NATIVERASTERCUBE`, `D3D9NATIVERASTERAUTOMIPMAP` and `D3D9NATIVERASTERCOMPRESSED`, the
    native raster header's flags (1, 2, 4, 8; the struct's comment already listed them), at all 13 uses;
  - `D3D9NATIVEPAL4ENTRIES` (32) and `D3D9NATIVEPAL8ENTRIES` (256), the palettes the stream holds;
  - `D3D9CUBEFACES`, written as the D3D9 SDK's `D3DCUBEMAP_FACE_NEGATIVE_Z + 1` (d3d9types.h, which the file already
    reaches through d3d9raster.h);
  - `D3D9NATIVEWRITEBLOCKSIZE` (1024) and `D3D9NATIVEWRITEBLOCKSHIFT` (10), the 1KB blocks the writer uses.
  - A note for what's left: the DXT pitch's `>> 2` and the filter and addressing fields' shifts.
- d3d9vertexshader.c: a note for the shader text's numbers: texture coordinates from v5 on, a spot light's colour as its
  fourth constant, the cube map's rows, the caps' version word, the 0-255 colour scale, the three light lists and
  D3DX's 16-byte alignment.
- d3d9dxttex.c: a note for the DDS reader's bit counts, strides, the 32-bit image and 16-bit DXT rasters, and
  A16B16G16R16's high bytes.
- #4987's block comments in d3d9convrt.c, d3d9vertexdeclaration.c, d3d9dxttex.c, skind3d9instance.c and baimage.c now
  say `(#4452)`, so a grep finds them; baimage.c's also covers the free lists' block sizes.

## Decided

- The vertex declaration's ranges (255, 32767, 65535, 511), the pixel conversions' masks and the DXT arithmetic keep
  #4987's choice: explained, not named. Neither the D3D9 SDK's headers nor RenderWare's have names for them.
- The vertex shader version stays `0x300`/`0x200`/`0x100`: d3d9types.h's `D3DVS_VERSION` includes the 0xFFFE0000 tag
  that the code masks off.
- `#define`s only, no new includes. Same bytes.

`tools/bare-literals.py --per-file`: d3d9texdic.c 21 → 0; the six others keep their counts (comments only).
