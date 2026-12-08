# 2026-12-05: (numK) the RenderWare files' numbers explained (#4452)

Eighteen RenderWare files (the D3D9 driver's device, vertex buffers, render states, raster header, Im3D submit node,
the skin plugin's SSE and D3D9 files, the CPU port header, and the core's textures, frames, materials, resampling, Im3D
and pipeline heap) had 3-19 counted literals each and no #4452 note.

## Decided

- Every one is the format's or the SDK's own arithmetic with no name in the headers these files include, as #4987 and
  numF's #5263 judged for the other RenderWare files: vertex declaration slots, image depths in bits a pixel (4, 8, 16,
  32), a triangle's 3 indices, a frustum's 6 planes, a D3DMATRIX's position row, cpuid's four registers and the extended
  leaves' bit, MXCSR's flush-to-zero bit, colour bytes over 255 and opaque white or black, free list block sizes and
  alignments, the default vertex buffer's 128 KB, the skin shader's 128 constant registers, the pipeline heap's first
  4096 bytes and 64 nodes, and 4-byte rounding.
- So each file gets one block comment, ahead of its RCS id (d3d9raster.h and portcpu.h ahead of their first
  declaration), in the form of the earlier RenderWare notes. Nothing is renamed: the SDK's sources are the model and
  write these literals too.
- Comments only, same bytes. `tools/bare-literals.py` doesn't see block comments, so the counts stay (117 in all).
