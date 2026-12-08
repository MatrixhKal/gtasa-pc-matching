# 2026-12-07: sa_modern without the deps zip (nozip, #4427, #5484)

The user's decisions (2026-12-07):
- sa_modern stops needing `gtasa-buildtools.zip`. The matching repository keeps it.
- The Windows exes, x86 and x64, are built with current MSVC and the Windows SDK.
- The 32-bit exe uses the ports' backends: OpenAL audio and FFmpeg user tracks. The movies stay DirectShow (the
  user's answer to nozip's question).
- RenderWare's public headers are written now, in this PR, from src/RenderWare and the Android decompilation's RWMBR
  headers, with nothing copied from the SDK (the user's "A").

**What the zip gave, and what takes its place**

| Zip part | Now |
|---|---|
| `rw36` (RenderWare 3.6 SDK headers) | `src/RenderWare/include`: 16 headers, about 2,500 names ([renderware-headers.md](../renderware-headers.md)). `src/RenderWare/tool/anim/rtanim.h` was a copy of the SDK's header and is gone |
| `vc7` (VS.NET 2002's CRT, headers, `rc.exe`), `PLATFORMSDK` | Visual Studio's MSVC and the Windows SDK |
| `dx90bsdk` | the Windows SDK. The includes name the headers (`<d3d9.h>`, not `deps/` paths). `dplay.h`, `dplobby.h` and `d3d8.h` are dropped: the SDK lacks them, and they were only read for where the GUIDs went. Linux and macOS use the stand-ins in `port/linux/include` (`dinput.h` added) |
| `dxsdk-d3dx` | the Microsoft.DXSDK.D3DX NuGet package, headers included, for both architectures |
| `qt6sdk`, `wmfsdk9` | FFmpeg user tracks everywhere (`AudioFileQT.cpp` and `AEWMADecoder.cpp` deleted) |
| `oggvorbis-win32sdk` | `thirdparty/`'s libogg and libvorbis (vs2025's projects already used them) |
| `eax40`, `eax-unified` | `src/Game/Audio/eax.h`, our own: three GUIDs, four property ids, the room limits, the environments, `EAXDirectSoundCreate8` |
| `openal-soft/build`, `ffmpeg-win64/build` | `tools/windows_libs.py` downloads them into `build/windows-libs/` and checks each sha256 |

**The downloads** (`tools/windows_libs.py`, docs/third-party.md):

| Library | URL | sha256 |
|---|---|---|
| D3DX9 9.29.952.8 | `https://api.nuget.org/v3-flatcontainer/microsoft.dxsdk.d3dx/9.29.952.8/microsoft.dxsdk.d3dx.9.29.952.8.nupkg` | `ead0906ae8a26c18a7525da7490127a2110f7c58f18293738283e30e97c6ea4b` |
| OpenAL Soft 1.25.2 | `https://openal-soft.org/openal-binaries/openal-soft-1.25.2-bin.zip` | `67a0c4b800bd860c93c04f38caf8cbe4875f9c84700ac430efc451f70e265434` |
| FFmpeg 8.1.4, x64 (BtbN) | `https://github.com/FFmpeg-Builds/FFmpeg-Builds/releases/download/autobuild-2026-12-02-15-56/ffmpeg-n8.1.4-win64-lgpl-shared-8.1.zip` | `0bb240b7edbdc115c647ae84164180412c0efa47fadffd2ba4ab70119f7d8bbd` |
| FFmpeg 6.0, x86 (sudo-nautilus/FFmpeg-Builds-Win32, BtbN's scripts) | `https://github.com/sudo-nautilus/FFmpeg-Builds-Win32/releases/download/latest/ffmpeg-n6.0-latest-win32-lgpl-shared-6.0.zip` | `acb272b24862f938aebcca6c8e51b9739ea619e96cba5da89b831b1e64442552` |

BtbN publishes no 32-bit Windows build. The sudo-nautilus fork's last build (2023-05-29, FFmpeg 6.0) is the only
public LGPL shared win32 one found. Its release tag is `latest` and could move, but the sha256 check would catch that.
If it goes, vcpkg's `ffmpeg:x86-windows` can build the same four libraries in CI.

**The RenderWare headers: how they were made and checked**
- `needed.py` (scratch) found the names to write: SDK names used by src/ and port/, plus what their definitions
  need. These are only names, kinds (macro or declaration) and which header each is in.
- Prototypes came from clang's AST of our own definitions. Types, enums and macros came from Android's
  `src/RWMBR/SDK` and `build/dwarf-headers/RWMBR`, then hand-written parts for PC's differences:
  - structs: `RwRaster`, `RpGeometry`, `RpMeshHeader`, `RpMesh`, `RpWorldSector` (`triangles`), `RpClump`,
    `RpLight`, `RwCamera`, `RwVideoMode`, `RwStringFunctions`, `RwMemoryFunctions` (with hints),
    `RpBuildMeshTriangle`, `RxObjSpace3DVertex`;
  - the D3D9 driver's types and its inline device-call macros (used where `d3d9.h` came first);
  - the vertex shader descriptor, as byte-wide bitfields;
  - `#pragma function` for acos, pow and the rest under MSVC.
- Checks, run locally against the SDK. The checker isn't committed:
  - Sizes, offsets, enumerator and macro values: 1,722 agree. The exceptions are `RtAnimInterpolatorInfo`'s
    `animKeyFrameSize` (deliberate) and a few fields the SDK names differently.
  - Linux i386, -O2, all objects: 604 of 605 are identical. The exception is `RtQuatSetupSlerpCache`'s acos, the
    same fdlibm form written another way; its results are identical over 35 million inputs.
  - 32-bit Windows (clang, VC7 headers, -O2): 464 of 470 are identical. The six others differ only where the SDK used
    x87 inline asm for float-to-int truncation (`RwInt32FromRealMacro`, `RwFastRealToUInt32`) and we use a C cast,
    which truncates the same way.
- Things the comparison caught that would otherwise have gone in wrong:
  - `rwSqrt`/`rwInvSqrt` go through RW's own `_rwSqrt`/`_rwInvSqrt` (tables), not libm;
  - `RWERROR` takes the plugin's id from the folder's `rpplugin.h`;
  - `rwLLLinkAttached` tests only `next`;
  - `RwRealMax2` is `>=`;
  - `RpTriangle.matIndex` is unsigned;
  - `RWD9DOBJECTISWORLDSECTOR` compares a byte with 0xff;
  - `RtQuatConvertToMatrix` marks the result orthonormal;
  - the palette quantiser's nodes are a struct, not a union.

**The Windows build**
- `tools/windows.py --arch x86|x64` takes vcvarsall's environment (via vswhere) and compiles ide/vs2025's Normal units
  with cl (`/O2 /MT /Z7 /EHsc`, x86 with `/arch:SSE2`).
- The renderer sets come from `windowsrender.py`, formerly `modernrender.py`:
  - each set's shared names are renamed in its objects' COFF symbol tables by Python, plain and /bigobj objects alike;
  - a symbol counts as strong unless its COMDAT can be duplicated, since cl's `/Gy` gives every function a COMDAT of
    its own;
  - the dispatcher is MASM (ml or ml64).
- The renderer's units needed gcc's atomics on MSVC (`win32_compat.h`).
- All units are defined with `GTASA_RENDER_SETS`, so the dialog offers all three renderers.
- `vkspirv.py` builds its host program with cl, or takes CI's table through `GTASA_VULKAN_SPIRV_TABLE`.
- Resources are built by rc, the link by link.
- Every unit compiled first time with MSVC 19.52 (VS 2026, the laptop) for both architectures: 554 units, 147
  functions dispatched, 2,858 SPIR-V modules.
- ide/vs2025 reads `build/windows-libs/` and builds in Visual Studio without `deps/` (D3D9 only, as before).

**CI**
- verify.yml and release.yml build Windows as one x86/x64 matrix on windows-2025, about 2-3 minutes each.
- linux-port.yml, macos-port.yml and the release's Linux jobs no longer download anything.
- `.github/actions/toolchain` is gone. `nix/ci-shell.nix` is only the spirv job's now.
- Retired: modern.py, modernlink.py, modernx64.py, vc7.py, fetch-deps.py/.sh, extract-deps.sh, extract-psdk.py,
  mdf-to-iso.py, package-deps.py and deps-zip.sha256. libsource.py stays: the Linux port's thirdparty.py uses it.

**VC7 C runtime behaviour.** The ports already handle all of this in src/, so the MSVC builds get the same:
- `rand()`: the UCRT's generator is VC7's (214013, 2531011, `>>16 & 0x7fff`, a seed per thread). The Linux port has
  its own copy (crt.c).
- `_ftol`: PC's `__ftol2` results are kept where it matters. `dma.h`'s `ClFtol` handles out-of-range values and
  float-to-unsigned goes through `(uint32)(Int64)`, both unconditional now.
- `qsort`: only RenderWare's mesh building and D3D9 instancing sort, and only ties move. That affects draw order,
  never game state. glibc's merge sort differs the same way.
- printf of floats: the UCRT rounds exact halves to even, where VC7 rounded them away from zero. This shows only at
  exact `.5` cases of a printed float, and glibc behaves like the UCRT.
- x87 versus SSE: the x86 exe does its float maths in SSE2, as the clang release did.

**Tested**
- CI: green (#5484).
- Release dry run: v0.0.0-nozip had every asset. The Windows zips have the exe, PDB, symbols file, the D3DX9_43,
  OpenAL32 and FFmpeg DLLs, and their licences. The draft was deleted.
- The laptop (GTX 1050), from `C:\gtasa-test` only, exes built there by `tools/windows.py`. A scratch copy of the tree
  had the scene hook plus a scratch switch that scans the user tracks and retunes the car to the MP3 player. Saves
  load from a seed folder.
  - D3D9, x86 and x64:
    - the device dialog;
    - Logo.mpg and GTAtitles.mpg rendered (DirectShow);
    - the main menu;
    - the save loaded (Grove Street, day 2);
    - a Rancher spawned by its cheat, entered and driven.
  - Audio, from OpenAL Soft's wave writer:
    - street ambience before the car;
    - in the car on the MP3 player, the user track's 440 Hz tone dominates for its 12 s: x86 played `c_440.mp3`
      then a `.wma`, x64 played `a_440.m4a`, then the others.
    - with no user tracks, the car's radio station plays (about -19 dB RMS, no tone).
  - OpenGL (WGL, OpenGL 4.6) and Vulkan (1.4.312), x86 and x64: the same save loaded and the Rancher was driven on
    each.
  - A test harness detail, not a bug: with `ALSOFT_DRIVERS=wave` and no `ALSOFT_CONF` naming a file, the game never
    got past its start. The first OpenGL and Vulkan runs failed that way, and passed once the file was named.
- Linux: the i386 port built with no `deps/` (SDL2, GL ES 2, Vulkan, OpenAL, FFmpeg) and an x86-64 build. Both
  played to game state 9 (in a game) under Xvfb on llvmpipe with `GTASA_PORT_PLAY`, and exited 0.

**Not done**
- The demangled third column of the symbols files. CI's Windows and Linux runners have no `llvm-undname` on the PATH,
  as before.
- QuickTime-only files (`.mov`) and the x86 `.aac` path weren't played. FFmpeg 6.0 takes them, as 8.1 does on x64.
