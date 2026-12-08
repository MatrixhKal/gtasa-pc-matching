# 2026-12-07: the 32-bit Windows release built with GTA_PORT (w32p, #4427)

The user's decision (2026-12-07): the 32-bit Windows release is an "everything enabled" build, `GTA_PORT` on as in the
64-bit Windows release, not only `GTA_FIXES`. The matching exe stays build-it-yourself. #5462 (lang1's language list,
`GTA_PORT`) was the immediate reason: until now the 32-bit release offered PC 1.0's English and Spanish only.

**Change.** `tools/modern.py --port` defines `GTA_PORT` for the x86 build (compile-only into `build/modern-port/`;
with `--link`, `-port` after the folder's other suffixes). `--x64` is a port build already, so `--port` changes
nothing there. `release.yml`'s windows-x86 job runs `modern.py --link --opt --fixes --port` and packages
`build/modern-opt-fixes-port/`; `.github/release/windows-x86.txt` says what's enabled and takes the 64-bit README's
language paragraph (the "as PC 1.0's US exe" note of #5462 is no longer true). `--link --opt --fixes` without `--port`
is unchanged for whoever wants `GTA_FIXES` alone.

**What `GTA_PORT` changes in the 32-bit Windows exe** (every `defined(GTA_PORT)` a Windows build reaches, about 200 in
79 files; none needed a change to build: 470 files compile, 618 objects link, as without it):
- Inline asm as intrinsics or C (#4472): osw.cpp's cpuid and rdtsc, RenderWare's `cpuext.c` (portcpu.h). RenderWare's
  SSE and x87 matrix and vector multiplies (ssematml.c, the skin plugin's ssematbl.c and x86matbl.c) are left out:
  d3d9device.c hands RenderWare its own C multiplies (bamatrix.c's row-safe one, #4927) and the skin node blends with
  the generic C. d3d9device.c also leaves out `_rwProcessorInitialize`'s flush-to-zero in MXCSR and the per-camera x87
  single-precision control word: clang's i686 code does its float maths in SSE (its default CPU has SSE2).
- PC's `__ftol2` results where clang's conversion differs (dma.h's `ClFtol`, about 30 sites: replay packing, car AI
  timers, compressed collision and animation floats, decision-maker chances...): out-of-range values wrap as on PC.
- Stream and save formats through PC's 32-bit structures (Arch64Serialize.h, the col files' static_asserts): the same
  layout on x86, so saves still move between this exe, the 64-bit one and PC's.
- Pointers through pointer-sized integers (RenderWare's heap alignment, the skin and hanim matrices, DXT blocks,
  render-state values, FileMgr's handles as the FILE pointer shifted right a bit): the same values on x86.
- The menu: the Antialiasing setting's 8x, 16x and FXAA levels (FXAA is the OpenGL and Vulkan renderers'; on D3D9 it's
  no multisampling), and #5462's language list.
- Pools.h's vehicle slot: unchanged on x86 (its `GTA_PORT` branch is for 64-bit targets only).

**asm/ isn't affected.** The x86 link still assembles HASP4's code and data (`asm/text/00401000_MD5Init.asm`,
`asm/text_ha/00c9e000_unk_c9e000.asm`), which read only their own data and KERNEL32's imports (nothing of src/
calls them), and src/'s three `.asm` files (RenderWare's x87 maths), which stay linked but unused under `GTA_PORT`. No
struct asm/ reads changes. (The x64 build has no asm: the same `GTA_PORT` branches are how it does without.)

**Built** as CI does, `nix-shell nix/ci-shell.nix --arg modern true --run 'python3 tools/modern.py --link --opt --fixes
--port'` after `tools/build.py` (`matches`): 470 files (99 with warnings, none failing), D3D9 and RWMBR's OpenGL and
Vulkan, 147 functions dispatched, 2858 SPIR-V modules.

**Played** on the user's Windows 11 laptop (GTX 1050, Spanish user language), from `C:\gtasa-test\game-clang`, started
in the user's session by one-off scheduled tasks; the registry key, the user's `gta_sa.set` and the folder's exe were
backed up first and restored after.
- The release exe as CI builds it, D3D9: the device dialog, the intro, the main menu, a new game's intro cutscene in
  Grove Street and the pause menu, in Spanish (the user language; spanish.gxt is there).
- With `port/linux/tools/scene-hook.patch` applied in the tree (not committed), the same flags:
  - the language screen, with a `german.gxt` added to `text\` for the run: English, German, Spanish, Back; German
    chosen, the menu then read from that file;
  - a save loaded (`GTASA_LOAD_SLOT`: Grove Street, day 2, $4464) on D3D9, OpenGL and Vulkan, a Rancher made with its
    cheat, entered and driven, on each;
  - against the same commit's build without `--port`, the same load on D3D9: the frames match but for 0.06% of the
    pixels (the clock, a ped).

**Found while testing:** the scene hook's `GTASA_LOAD_SLOT` with `GTASA_PORT_PLAY` leaves the Windows exes' screen
black after the load (0.15 of a core, both builds, and ide2's earlier x64 load run's frame was black too); without
`GTASA_PORT_PLAY` the load plays. GDI captures of the game are taken in the same process that sends the input, as a
second process's start takes the foreground and the game minimises itself.

**Not tried:** the HD 630; the release job on GitHub's runner beyond the workflow_dispatch dry run (the PR).
