# 2026-12-07: shaders and GL programs built before play, not at their first draw (pipeA, #4427)

**Done.** A shader flag set (the RWMBR driver's `EmuShader`) was built at the first draw that asked for it, on the
render queue's thread, with the game's thread waiting. With no driver cache yet (the first start, or the first after a
driver update) that put GL's compiles and links into play: frames of 20-40 ms on radeonsi where a kind of scene first
appears. Android had a list for this (`scache.txt`: `UpdateShaderCache` wrote it, `ProcessShaderCache` built its sets
at `InitialiseGame`, drawing a degenerate strip with each); the port had kept the list's functions but not the list.

- `gl2toes2/ImplShaderCache.cpp`: `RegisterShader` (empty on Android's side) now keeps the port's own list in the cache
  folder, `PortCacheDirectory()/shader-flags.txt` (a header line, then a set a line, appended when a set is first
  built), plus a compiled-in list, `ImplShaderDefaults.h`: the 114 sets met in a play-through (SWEET1's start and its
  cutscene, a drive LS -> SF -> LV, a flight, explosions, weapons).
- `gl2toes2/ImplShader.cpp`'s `emu_ShaderListPrebuild`, from `glue/rwmbr_os.cpp`'s `PortRendererOpen`: every listed
  set not yet in the shader closet is made there (which queues its build to the render queue's thread). Nothing is
  selected or drawn, unlike Android's. The Metal backend compiles every set in the background itself (#5171) and is
  left out. `$GTASA_PORT_SHADER_PREBUILD=0` turns it off.
- `rq/es2/RQES2Shader.cpp`: GL's linked programs are kept as program binaries (`glGetProgramBinary`, ES 3.0 or
  `GL_OES_get_program_binary`) in `gl/<driver>/<key>.bin`, the folder named by a hash of the vendor, renderer, version
  strings and binary formats, the key by the two sources and the attributes' bindings. `$GTASA_PORT_GL_CACHE=0` turns
  it off; a binary the driver refuses is deleted and the program built from source.

**Measured** (hitchA's recorder, x86-64, RX 5700, radeonsi through EGL, uncapped, fpsF's save, cold: no user folder and
no Mesa cache; the full table is in the PR). GL's compiles in play, before -> after: SWEET1's start 36 (54.5 ms) -> 0,
its cutscene 3 -> 0, the drive 38 (111 ms) -> 6 (9.9 ms), the interiors, held out of the compiled-in list, 28 (43 ms) ->
19 (10 ms); the worst frame's shader work 23.3 -> 0 ms on SWEET1. A warm start with the port's binaries and Mesa's cache
cold built nothing in play; before, a warm start (Mesa's cache warm) still compiled and linked 36 in play (54 ms).

Start-up: the list's build runs on the render queue's thread while the game's thread loads. A measuring build that
waited for it (not committed) timed the 114 sets at 203.6 ms with every cache cold, 41.5 ms from the program binaries
with Mesa's cache cold, and 43.0 ms from Mesa's cache without the binaries. Screenshots of fixed scenes (a car close
up, the restaurant interior; cold, and warm from the binaries) differ from main's only where two runs of main differ
from each other: foliage in the wind, the car's reflection, CJ's idle pose.

**Learned.**
- On radeonsi a program binary loads in about the time Mesa's own cache gives (above), and radeonsi still compiles the
  GPU's code from it on its own threads (Mesa's cache filled to 2.5 MB in the binaries' run). The binaries are for a
  driver whose cache is missing, off or evicted. The first draft of the docs guessed the binary held only GLSL's front
  end and gained little; the measurement corrected it before it landed.
- A frame-time log on a shared machine (load 25-40 on 32 threads) moves median and p99 by 10-20% between identical runs;
  counting the shader work in play (hitchA's counters) is what tells before from after.

**Next.** The Vulkan side (pipelines, not only shaders) is the stacked PR. The compiled-in list comes from one
machine's play-through; a set it misses is built where it's met, once, then the cache folder's list has it.
