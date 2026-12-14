# 2026-12-08: the renderer sets told apart in the source, one way to build them (ide1, #4427)

The user chose option B of ide1's renderer plan (journal 2026-12-08-1927): restructure the backends so the renderer
sets can be told apart in the source, with no object renaming anywhere. The goal is one way to build everywhere: the
Linux port, `tools/windows.py` and the vs2025 solution compile the same sources, and the solution builds the
release's D3D9 + OpenGL + Vulkan exe with no Python and no glslc.

**What had renamed objects, and what does it now**

| Before | Now |
|---|---|
| `port/linux/tools/prefix-backend.py`: objcopy renamed every global symbol of each render queue backend's objects (`gles2_`, `vk_`) | `rq/RQBackendNames.h`, forced ahead of a backend's units with `RQ_BACKEND_PREFIX`: the names both backends define become `<prefix><name>` in the source. These are `RQBackendFill`, the 54 commands, the table's free functions and the glue's (`PortRenderer*`, `OS_ScreenSwapBuffers`, `RQGetVendor`/`RQGetRenderer`). The 12 static members among the table's entries (`RQTexture::Create`...) are declared and defined as `RQ_BACKEND_MEMBER(name)` |
| `tools/windowsrender.py`: the same for the backends on Windows, then `d3d9_`/`mbr_` on each driver set's objects, in their COFF symbol tables, and a MASM dispatcher written at build time | `port/windows/renderer/render_set_names.h`, forced ahead of each set's units with `GTASA_RENDER_SET_PREFIX`. The D3D9 units' items in `gtasa.vcxproj`/`renderware.vcxproj` get `d3d9_`, and RWMBR's new projects (`rwmbr`, `rq_gles2`, `rq_vulkan`) get `mbr_`. The dispatcher is committed (`render_sets_x86.asm`, `render_sets_x64.asm`, assembled by MSBuild's MASM customization and by windows.py's ml), with `render_sets.cpp` |
| `gl_win32.cpp`, `vk_win32.cpp`, `rq_backends.h` written at build time | committed, written by `tools/windowsrender.py` (now only a generator, `--check` in CI). `vk_win32.cpp` covers every function of `vulkan_core.h` and `vulkan_win32.h` (789), not only the referenced ones, so it depends only on committed headers |
| the SPIR-V table, made with glslc by CI's spirv job and handed to the Windows jobs (`GTASA_VULKAN_SPIRV_TABLE`) | committed, `port/windows/renderer/vk_spirv_table.cpp` (1.5 MB, 2,858 modules), made in `nix/ci-shell.nix`. The spirv job now remakes it and fails if it differs, and runs `windowsrender.py --check` |

- `render-sets.txt` lists the names the D3D9 and RWMBR drivers both define: 65 renames and the 147 dispatched functions
  with their x86 and x64 symbols. The renames are C names, C++ free functions, the three custom pipeline classes
  (whole) and `CClouds`' `RenderHorizon` (a member: `CClouds::d3d9_RenderHorizon` in the D3D9 unit). Two data members
  of the renamed classes are shared, kept once as before (the D3D9 set's): `m_fDNBalanceParam`, `m_EnvMapLightingMult`.
  The game sets them, and RWMBR's units leave them out under `GTASA_RENDER_SET`. Their plain and `mbr_` names are the
  D3D9 copy's by link's `/alternatename` (`render_sets.cpp`'s `#pragma comment`).
- The link is the completeness check, on Linux and Windows alike. A name two sets define that a header lacks is a
  duplicate definition, and a listed function a set no longer defines is unresolved.
- Linux keeps its shaderc at run time; only the Windows backend reads the table.
- Dropped: `-DGTASA_PORT_RQ_TEST_BACKEND` (GL ES 2's set linked a second time as "gles2test"). A second copy of the
  same sources needs every name renamed, which the source prefixes no longer do.
- `tools/windows.py` compiles every project's units as the projects say (the new projects included, MASM by ml/ml64).
  Objects are named by project too, since `RQBackendTable.cpp` is in both backends' projects. It no longer adds
  `GTASA_RENDER_SETS` itself: `gtasa.vcxproj` defines it.
- macOS (Metal, `RQ_SINGLE_BACKEND`) defines no prefix, so the names stay as they were. `rq/metal`'s definitions now
  read `RQ_BACKEND_MEMBER(Create)`, which is `Create` there.

**Behaviour**
- Linux x86-64: the executable's `.text` is 464 bytes smaller and `.rodata`, `.data` and `.bss` are the same size.
  prefix-backend.py had also renamed each backend's copies of shared inline functions (the three `RQ*` destructors,
  std templates), which now merge. Every such pair was checked: the only bodies of different sizes are
  `RenderQueue::ApplyQueued`'s, the same source under the renderer's and the game's flags.
- No call goes through anything new. The table and its dispatchers are the ones prefix-backend.py's build had.
- Frame rates, x86-64, a new game with `GTASA_PORT_PLAY` on SDL's offscreen driver, `GTASA_PORT_RATE`'s samples after
  the first five, 150 s a run, two runs each, alternated:

| renderer | before (mean / median fps) | after |
|---|---|---|
| GL ES 2, llvmpipe | 94.5 / 100.5, 94.7 / 100.4 | 97.0 / 104.7, 94.9 / 105.3 |
| Vulkan, lavapipe | 95.6 / 91.9, 94.5 / 91.8 | 89.7 / 87.0, 96.4 / 95.1 |

  The spread within a run is ±37 fps, as the intro's scenes change. The differences are noise: no measurable cost.

**Tested**
- Linux x86-64 (nix shell, SDL2, GL ES 2 + Vulkan): built and linked with no objcopy step, then the runs above on both
  backends, each in game (state 9).
- The laptop (GTX 1050), from `C:\gtasa-test\ide1` only, branch `ide1-render-sets`:
  - **The build.** A fresh clone, no Python on the PATH, then `MSBuild.exe gtasa.sln` from the installed Visual Studio.
    Win32 and x64 linked; the first try showed the two shared data members, fixed as above.
  - **The runs.** Each exe on D3D9, OpenGL (WGL, OpenGL 4.6 NVIDIA) and Vulkan (1.4.312, GTX 1050), the renderer chosen
    by the registry's saved `Renderer`, which the device dialog's OK keeps. The traces said `renderer: <name> (147
    functions dispatched)`. All six (Win32 and x64 × D3D9, OpenGL, Vulkan) went through the menu and a new game to CJ
    in Grove Street, walking.
  - Two runs first went astray in the menu: the game's pointer sat on "Opciones" and ENTER took it, and on x64 an
    ENTER meant for the logos reached the menu. That's the test's input timing, not the build; those runs were
    repeated.
  - The audio went to OpenAL Soft's wave writer, as the session still has no sound device the game can open.
  - **Restored afterwards:** `gta_sa.set` and the registry (`Renderer=d3d9`).
  - The OpenGL and Vulkan runs write the renderers' caches to `%LOCALAPPDATA%\gtasa-pc`, as every Windows build has
    since #4688.
- CI (#5549): the Linux, macOS and Windows (`tools/windows.py`) builds, and the spirv job's checks.

**Next**
- A unit added to `port/linux/renderer` must be added to `rwmbr.vcxproj` or a backend's project too. CMake globs them
  on Linux; the projects list them.
- `render-sets.txt` must change with any new name both drivers define. The link says which.
