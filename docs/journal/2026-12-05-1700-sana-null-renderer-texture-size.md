# 2026-12-05: the null renderer's native textures have their size (#4427, sanA)

**Done:** `port/linux/stubs/render_null.cpp`'s `NativeTextureRead` (the headless build's, and any build without GL ES
2) reads the native raster's header after the texture's (d3d9texdic.c's `_rwD3D9NativeRaster`: format, D3D format,
width, height, depth, levels, type, flags) and makes the texture's raster at its width and height, 32-bit, with
`rwRASTERDONTALLOCATE`, so its zeroed memory is made at its first lock (`RasterLock`, as before). It made every native
texture a 1x1 raster.

**Found by** the port's first AddressSanitizer run (the i386 headless build with clang's
`-fsanitize=address,undefined`): a heap-buffer-overflow read in `drawPlateTextEE` (CustomCarPlateMgr.cpp), from
`CCustomCarPlateMgr::CreatePlateTexture`, which copies each letter's rows out of the plate charset texture
(vehicle.txd's `platecharset`) by its stride: from a 1x1 raster's 4 bytes it read up to the letters' last rows, past
the allocation. Every random car's plate does it under GTA_FIXES (SilentPatch's plate of its own for every vehicle, #5084);
PC's path does it for the models with a custom plate. After the change the same runs (a loaded save driving through
Los Santos with traffic, a new game's intro) report nothing there.

**Learned:** only rasters something locks get memory, so the headless build's memory is about what it was.

**Gates:** in the PR.
