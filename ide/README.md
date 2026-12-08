# The Windows builds and the IDE projects

The Windows exes, x86 and x64, are built with Microsoft's own tools: Visual Studio's MSVC (cl, link, rc, ml) and the
Windows SDK. Two ways, from one set of projects:

- **`tools/windows.py`**, from a command line: what the releases ship. ide/vs2025's Normal configuration (Win32 for
  x86, x64), plus the renderer choice: Direct3D 9, OpenGL and Vulkan, picked in the start-up dialog.
- **`vs2025/gtasa.sln`** in Visual Studio (2019 to 2026): the same units, built by Visual Studio itself, with PC's
  Direct3D 9 renderer only. Build, get `gta_sa.exe`, debug it with its PDB.

The byte-matching build (VS.NET 2002's cl 13, VC6, LINK 7.0, and the vs2002, vs2005 and vs2010 solutions that ran
them) is [gtasa-windows-matching](https://github.com/Almamu/gtasa-windows-matching)'s, sa_modern's upstream.

## What it needs

- Visual Studio 2019 or later (Community is enough) with the "Desktop development with C++" workload and a Windows
  10 or 11 SDK. The SDK has Direct3D 9, DirectInput, DirectSound, DirectDraw and DirectShow's headers and libraries.
- Python 3.8 or later (for `tools/windows.py` and `tools/windows_libs.py`).
- `build/windows-libs/`: the prebuilt libraries, which `tools/windows_libs.py` downloads from their publishers and
  checks against their sha256s (`tools/windows.py` runs it first; before opening the solution, run it once yourself):

| Library | Version, from | What for |
|---|---|---|
| D3DX9 | Microsoft.DXSDK.D3DX 9.29.952.8 (nuget.org, signed by Microsoft): the June 2010 DirectX SDK's headers, `d3dx9.lib` and `D3DX9_43.dll`, x86 and x64 | RenderWare's D3D9 driver assembles its vertex shaders with `D3DXAssembleShader` |
| OpenAL Soft | 1.25.2, openal-soft.org's Windows binaries (LGPL-2.1-or-later): headers, `OpenAL32.lib`, `soft_oal.dll` copied as `OpenAL32.dll` | the audio device: `port/linux/audio/dsound_openal.cpp`, DirectSound 8 and EAX 4.0's reverb on OpenAL Soft and EFX |
| FFmpeg, x64 | 8.1.4, BtbN's FFmpeg-Builds (LGPL, shared) | the user tracks' decoders (`port/linux/audio/usertracks_ffmpeg.cpp`: .mp3, .wma, .aac, .m4a...) |
| FFmpeg, x86 | 6.0, sudo-nautilus/FFmpeg-Builds-Win32 (BtbN's scripts for 32-bit Windows, LGPL, shared; BtbN publishes no 32-bit build) | the same |

zlib, libpng, libjpeg, libogg and libvorbis are projects of the solution, built from their releases' files in
`thirdparty/`; RenderWare's public headers are `src/RenderWare/include`'s ([docs/renderware-headers.md](../docs/renderware-headers.md)).

## `tools/windows.py`

```bat
python tools\windows.py --arch x86
python tools\windows.py --arch x64
```

It finds Visual Studio with vswhere and takes `vcvarsall.bat`'s environment for the architecture (or the Developer
Command Prompt's, when it's run from one), reads the projects with `tools/project.py` (each unit's defines, include
folders, forced include, `/J`), and compiles every unit with cl at `/O2 /MT /Z7 /EHsc` (x86 with `/arch:SSE2`), in
parallel. Then:

- **The renderers** (`tools/windowsrender.py`, #4688): RWMBR's driver and its render queue backends, GL ES 2's on a
  WGL context and Vulkan's (the Linux port's renderer, `port/linux/renderer`, with `port/windows/renderer`'s Win32
  layer), compiled beside PC's D3D9 driver. Both are RenderWare drivers and define the same names: each set's objects
  get them renamed with a prefix (`d3d9_`, `mbr_`) in their COFF symbol tables, and a dispatcher (MASM, ml or ml64)
  defines the shared names as jumps through a table that the start-up dialog's choice fills.
- **Vulkan's shaders**: the backend looks its SPIR-V up in a table made by `tools/vkspirv.py` with shaderc's glslc.
  Visual Studio hasn't got glslc: with the Vulkan SDK installed it's found there; else make the table on another host
  (`nix-shell nix/ci-shell.nix --run 'python3 tools/vkspirv.py --out vk_spirv_table.cpp'`, as CI's spirv job does)
  and give it as `GTASA_VULKAN_SPIRV_TABLE`. Without either the exe has D3D9 and OpenGL.
- **The resources** (`src/Game/win/gta_sa.rc`: the icon and the device dialog) by rc.
- **The link**: the project's libraries (`d3d9`, `dinput8`, `ddraw` on x86, `dxguid`, `strmiids`, `winmm`, `ws2_32`,
  `d3dx9`, `OpenAL32`, FFmpeg's four) and MSBuild's default ones, the static C runtime, `d3d9.dll` and `dinput8.dll`
  delay-loaded, `/DEBUG` for the PDB and `/MAP` for the symbols file (`tools/linksymbols.py`).

The output is `build/windows-<arch>/`: `gta_sa.exe`, `gta_sa.pdb`, `gta_sa.symbols.txt`, `gta_sa.map`, the DLLs it
loads (`D3DX9_43.dll`, `OpenAL32.dll`, FFmpeg's), `report.tsv` (each unit's result) and `link.log`. Copy the exe and the
DLLs into the game's folder to play.

## `vs2025/gtasa.sln`

One configuration, **Normal**, for **Win32** and **x64**, built by the installed Visual Studio's own toolset and newest
Windows SDK. The source files, include folders, defines and libraries are in the project files, and Visual Studio
compiles and links them itself: no Python at build time, no build events, nothing generated. The DLLs of
`build/windows-libs/` are copied next to the exe (Copy file items). It has PC's D3D9 renderer only: the renderer sets
need `tools/windowsrender.py`'s renaming. The debugger's working folder is `build/game` (set your game's folder in
the project's Debugging properties, or link it there).

`tools/windows.py` reads the same files, so a unit added to `gtasa.vcxproj` or `renderware.vcxproj` is built both
ways.

## What the Windows exes use from the ports

Both architectures take the ports' backends where PC's needed SDKs or DLLs that no longer exist (the user's decisions
of 2026-12-02 and 2026-12-07):

- **Audio**: OpenAL Soft in place of DirectSound and Creative's `EAX.DLL` (`GTASA_PORT_AUDIO_OPENAL`): PC's audio
  units unchanged, on `dsound_openal.cpp`. EAX 4.0's environments are EFX EAX-reverb presets, so PC's zone and
  interior reverbs play on any card (Creative's `EAX.DLL` gives none on Windows Vista and later). The game's `eax.h` is
  sa_modern's own, with only what the audio units use (`src/Game/Audio/eax.h`). `GTASA_PORT_TRACE` prints the device
  and each EAX change; `GTASA_PORT_EAX=0` turns the reverb off; OpenAL Soft's own settings apply.
- **User tracks**: FFmpeg in place of QuickTime 6 and the Windows Media Format SDK (`GTASA_PORT_USERTRACKS_FFMPEG`):
  `usertracks_ffmpeg.cpp` defines PC's `CAudioFileQT` and `CAEWMADecoder`, which decode every track to 16-bit stereo.
- **Movies** stay DirectShow's (`osw.cpp`, the Windows SDK's headers and `strmiids.lib`), as Windows has DirectShow on
  both architectures.
- **64-bit**: `ddrawGetAvailableVidMem` takes `DirectDrawCreateEx` from `DDRAW.DLL` at run time, `GetDirectXVersion`
  leaves out its `D3D8.DLL` test (no 64-bit build exists), and D3DX's `D3DXSHADER_SKIPVALIDATION` is the DLL's value
  (`d3d9vertexshader.c`); pointers go through pointer-sized integers and the file formats through PC's 32-bit layouts,
  as the Linux port's x86-64 build does, so saves move between every build.
