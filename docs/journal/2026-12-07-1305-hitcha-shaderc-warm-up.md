# 2026-12-07: Vulkan pays shaderc's first compile at start-up, not in play (hitchA, #4427)

**Done.** hitchA's frame-time survey of the x86-64 port (every frame's wall time, with zone timers on the main loop and
counters in the renderers) found one long frame on a Vulkan start whose caches were warm, and its cause is fixed here.

The Vulkan backend compiles each shader's GLSL to SPIR-V with shaderc, and keeps the SPIR-V on disk (`RQVKCache.cpp`,
#4717): a second start compiles only the flag sets it hasn't met before. The first compile in a process is slow, though:
glslang builds its built-in symbol tables then, and keeps them while a shaderc compiler lives. Measured on its own (shaderc 2026.1, the nix
shell's), two small shaders: 69.5 ms for the first, 0.36 ms for the second, 0.33 ms each after. On a start with warm
caches every shader came from the cache, so the first new flag set, met in play, paid the 70 ms on the render queue's
thread while the main thread waited: an 82.5 ms frame on the drive below, where two compiles took 76.3 ms.

**Fixed** (`RQVKDevice.cpp`, port code): the backend's compiler is made as the device opens, and a thread of its own
compiles two small shaders with it (a vertex and a fragment one, GLSL 450 for Vulkan 1.3, as the backend's), which
builds glslang's tables at start-up. shaderc's compiles may run on several threads at once. A compile that
comes sooner waits inside glslang for them, as it would have built them itself. The thread is joined at the renderer's
shutdown. The Windows exe (no shaderc, SPIR-V from its table) has none of this.

**Measured** (x86-64 RelWithDebInfo, RX 5700, Vulkan on RADV on a private Xvfb with `MESA_VK_WSI_DEBUG=sw`, uncapped,
fpsF's day-22 save, the scripted drive LS -> SF -> LV at 55 m/s, 14 km, a second start on the first drive's caches;
"after" also has hitchA's path fix, which changes no compile):

| the drive's frames | frames | median ms | p99 | max | >33 ms | the session's first compile in play |
|---|---|---|---|---|---|---|
| before | 129,383 | 1.74 | 4.29 | 82.5 | 1 | drive leg 1: 2 shaders, 76.3 ms (an 82.5 ms frame) |
| after | 127,090 | 1.74 | 4.93 | 20.2 | 0 | drive leg 12: 4 shaders, 3.8 ms (a 14.7 ms frame) |

The longest frame left (20.2 ms) is one of the main loop's 12-15 ms stalls, not a compile. p99 is within the noise of
a machine shared with other runs (the frames over 2x the median, 8 ms and more: 71 before, 64 after).

**Learned.** The tables go with the last compiler: glslang's process-wide init is counted, and releasing the only
compiler finalizes it. A first try made a compiler of its own on the thread and released it, and the in-play compile
paid the 70 ms again (79.6 ms; a test program shows it: thread A's compiler released, B's first compile 70.7 ms; A
kept, B's 0.56 ms).

A cold start (no caches: the first start, or the pipeline cache after a driver update changes its UUID)
still hitches on Vulkan where new pipelines are made: on the cold drive, frames up to 48.5 ms where 9-10 pipelines
come at once (RADV about 3.4 ms a pipeline, shaderc 0.8 ms a shader), in new parts of the map; see #4427's results
comment. Making the pipelines of the last session at start
(docs/linux-port.md's "Not yet") would cover the driver update.
