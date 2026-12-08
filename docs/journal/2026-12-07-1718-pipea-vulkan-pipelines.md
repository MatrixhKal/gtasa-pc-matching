# 2026-12-07: Vulkan pipelines made before play, not on first use (pipeA, #4427)

**Done.** The Vulkan backend made a pipeline (a shader with a draw's topology, blend, depth, samples, colour mask and
vertex layout) at the first draw that needed it, on the render queue's thread. The pipeline cache on disk (#4717) makes
a second start cheap, but a cold one (the first start, or the first after a driver update, which changes the cache's
UUID) paid 2-9 ms a pipeline on RADV in play, in bunches where a kind of scene is first met: up to 400 ms on SWEET1's
first frame of play on a loaded machine (hitchA's 100 ms on a quiet one), 150 ms on the drive.

- `rq/vulkan/RQVKState.cpp`: a draw's pipeline state is a `PipelineState`; each pipeline a draw makes is noted
  (`CacheNotePipeline`) as a line of text that holds between starts and devices: the shader's flag set (or, for the
  custom shaders, the hashes of its two GLSL sources, `SPIRVKey`), then the states and each attribute's format and
  stride. When a shader is built (`rqBuildShader`; the shader list of the GL PR builds them all as the renderer opens),
  `WarmPipelines` queues the listed pipelines of that shader to a thread of its own, which makes them with
  `vkCreateGraphicsPipelines` into the same `VkPipelineCache` (both may be used from any thread; the cache is
  internally synchronised). The render queue's thread takes the made ones into its map (`WarmDrain`) at a draw that
  misses, and at each frame's end; one it made itself meanwhile wins, the thread's is destroyed. `WarmStop` ends the
  thread at the renderer's shutdown, and its state is never destroyed, so an `exit()` without the shutdown doesn't hang
  (a first version's condition variable was destroyed by the static destructors under its waiting thread).
- `rq/vulkan/RQVKCache.cpp`: the list is `vulkan/pipelines.txt` in the port's cache folder, plus a compiled-in one,
  `RQVKPipelineDefaults.h`, the 194 pipelines of the same play-through as the GL PR's shader list. A sample count other
  than 1 or the back buffer's is skipped.

**Measured** (hitchA's recorder, x86-64, RX 5700, RADV on a private Xvfb, uncapped, fpsF's save; cold: no user folder
and no Mesa cache; the full table is in the PR). Pipelines made in play, before -> after: SWEET1's start 69 (154 ms, a
94.9 ms frame) -> 0 (max 34.3 ms, the first frame of play's, which has no shader work), its cutscene 12 -> 0, the
flight 21 -> 0 (max 31.0 -> 15.5 ms), the drive 115 (364 ms) -> 9 (33 ms; max 59.2 -> 15.7 ms), the interiors, held
out of the compiled-in list, 55 (146 ms) -> 16 (43 ms; max 31.3 -> 15.7 ms). Warm, before: 68 pipelines in play still
(12.5 ms, from the pipeline cache); after: 2.

Start-up: the 114 shaders' SPIR-V (#5521's list) took 143.6 ms on the render queue's thread cold, 23.4 ms warm; the 194
listed pipelines took 504 ms on their own thread, while the game's thread loads, and were all made before play.
Screenshots of fixed scenes (a car close up, the restaurant interior; cold and warm) differ from main's only where two
runs of main differ from each other: foliage in the wind, the car's reflection, CJ's idle pose.

**Learned.**
- A static `std::condition_variable` waited on by a thread that is never joined hangs `exit()`: the static destructors
  destroy it under the waiter (glibc's `pthread_cond_destroy` waits for its waiters; the hang watchdog's stack showed
  it). The scene hook's runs end with `exit(0)` without the renderer's shutdown, and the first version's runs waited
  until their timeout killed them. The shared state is now allocated once and never destroyed.
- The pipelines' text keys hold across devices except for the sample count, which follows the back buffer; entries of
  another count are skipped, not made.

**Next.** `VK_EXT_vertex_input_dynamic_state` or graphics pipeline libraries would cut the variants (a pipeline per
vertex layout); the list makes that less pressing.
