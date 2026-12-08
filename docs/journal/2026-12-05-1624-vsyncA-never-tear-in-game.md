# 2026-12-05: the ports never tear in game: vsync chosen from the frame limit and the refresh (GTA_FIXES, vsyncA)

**The report** (the user, 2026-12-05): the Linux port tears in game (Vulkan on RADV, RX 5700 XT, `GTA_FIXES` on, the
default); `MESA_VK_WSI_PRESENT_MODE=fifo` stopped it.

**Cause:** #4932 paces frames with `WaitForFrameLimit` and passes `rwRASTERFLIPWAITVSYNC` only on loading screens
(`osw_linux.cpp`'s and osw.cpp's `psCameraShowRaster`). PC's limiter had its vsync from that flag (D3D9's
`D3DPRESENT_INTERVAL_ONE`). Without it, Vulkan's `MakeSwapchain` chose IMMEDIATE over MAILBOX and GL swapped with
interval 0. The port's movie player presented with no flag too, so the intro movies tore as well.

**Done** (the user's "Automatic" design: no new setting):
- `PlayFlipFlags` (osw_linux.cpp; osw.cpp for the Windows `GTA_FIXES` builds) gives the flip in play. It always has
  `rwRASTERFLIPWAITVSYNC`. It adds the port's `PORT_RASTERFLIPMAILBOX` (0x100, platform.h; osw.cpp has a copy) when the
  frame limit in use is above the refresh rate of the window's display, or uncapped.
- The refresh rate: `PortWindowRefreshRate` (SDL's current mode of the window's display, read each frame; SDL keeps it
  up to date) on Linux and macOS; on Windows, `EnumDisplaySettings` of the window's monitor, read again once a second.
  0 or unknown counts as 60.
- Vulkan (`PortRendererSetSwapFlags` in the glue, `MakeSwapchain`): vsync is FIFO_RELAXED where there, else FIFO. With
  the mailbox flag it's MAILBOX where there, else the same FIFO. Without vsync (only without `GTA_FIXES`, or with
  `GTASA_PORT_VSYNC=0`) it's PC's old choice: IMMEDIATE, else MAILBOX.
- GL: the swap's vsync is unchanged on Linux (-1 where there, else 1). Windows' GL now takes -1 where
  `WGL_EXT_swap_control_tear` is listed (it was 1). Metal keeps `displaySyncEnabled` on. D3D9 sees
  `rwRASTERFLIPWAITVSYNC` (`D3DPRESENT_INTERVAL_ONE`), and the bit it doesn't know changes nothing there. None of them
  has a mailbox, so above the refresh they run at the refresh.
- Movie frames (`movie/dshow_ffmpeg.cpp`) wait for the refresh under `GTA_FIXES`.
- `$GTASA_PORT_VSYNC`: `0` is PC's flip with no vsync (it tears), `1` always waits for the refresh, anything else is
  automatic. `$GTASA_PORT_TRACE` prints the choice (`port: the flip in play, frame limit N, refresh N Hz: vsync[,
  mailbox]`), Vulkan's `present mode X (the flip: ...; the driver's: ...)` and Windows GL's `swap interval N`.
- Without `GTA_FIXES`, `psCameraShowRaster` is PC's (the `#else` branches), as is the movie's flip.

**Measured** on a private Xvfb (1024x768; SDL reports 60 Hz), in bwrap, with `GTASA_PORT_PLAY` into the intro and a
scratch per-frame log: the time between presents, the timer's frame starts, and `CTimer::ms_fTimeStep`.

| run | flip in play | Vulkan mode | fps |
| --- | --- | --- | --- |
| lavapipe, 25 / 30 / 60 | vsync | FIFO_RELAXED | 25 / 27.5 / 29.9 (lavapipe can't draw faster) |
| lavapipe, 300 / uncapped | vsync, mailbox | MAILBOX | 34 / 41 |
| RADV (`MESA_VK_WSI_DEBUG=sw`), 25 / 30 / 60 | vsync | FIFO_RELAXED | 25.0 / 30.0 / 59.9 |
| RADV, 300 / uncapped | vsync, mailbox | MAILBOX | 254 / 243 (the scene's own ceiling: uncapped with PC's old IMMEDIATE was 257) |
| either, `GTASA_PORT_VSYNC=0` | no vsync | IMMEDIATE | (the old behaviour) |
| intro movies (Logo, GTAtitles) | vsync | FIFO_RELAXED | (was IMMEDIATE) |

GL ES 2 (llvmpipe on Xvfb, 41-44 fps): `SDL2: swap interval 1` at 30, 60, 300 and uncapped, set once (llvmpipe's EGL
has no adaptive interval). Before, it went to 0 at the end of the loading screens.

**Learned (the timer against FIFO).** Mesa's software WSI on Xvfb never blocks for FIFO: RADV uncapped with `GTASA_PORT_VSYNC=1` ran
at 262 fps. So the scratch build emulated a FIFO display in the Vulkan backend: a present gets the next vblank of a
display of `$GTASA_FAKE_VBLANK_HZ`, and the acquire blocks while images-1 presents wait for theirs, as a real FIFO
swapchain does. RADV, the time step per frame (what the camera's trail follows, #4933):

| display, limit | time step mean / sd | within 0.5 ms of the period | short/long pairs |
| --- | --- | --- | --- |
| 60 Hz, 25 | 39.92 / 2.03 ms | 99.4% | 0.1% |
| 60 Hz, 30 | 33.26 / 1.50 ms | 99.6% | 0.1% |
| 60 Hz, 60 | 16.65 / 0.72 ms | 99.7% | 0.1% |
| 59.94 Hz, 60 | 16.66 / 0.81 ms | 99.8% | 0.0% |
| 60.05 Hz, 60 | 16.69 / 0.97 ms | 95.3% | 0.4% |
| 144 Hz, 60 | 16.69 / 1.08 ms | 99.7% | 0.1% |
| 144 Hz, 140 | 7.16 / 0.74 ms | 99.8% | 0.0% |
| 60 Hz, no vsync (old), 25 / 30 | 39.90 / 1.93, 33.26 / 1.60 ms | 99.5%, 99.4% | 0.1%, 0.1% |
| 60 Hz, uncapped, vsync only (`GTASA_PORT_VSYNC=1`) | 16.60 / 1.51 ms | | present-to-present p1 0.6 ms, p99 32.7 ms |

At a limit equal to the refresh, the timer and FIFO don't fight: the time steps are as even as with no vsync. Pacing by
the vsync alone (no timer) is the worse choice: the main loop runs ahead into the swapchain and blocks in bursts, with
presents 0.6 ms and 33 ms apart. So #4932's timer stays at every limit. With the display a little slower than the
limit (59.94 Hz at 60), FIFO sets the pace (59.9 fps) and the timer no longer waits. With it a little faster
(60.05 Hz), the timer sets the pace and a refresh now and then shows a frame twice. The sd's extra above the
"within 0.5 ms" share comes from a few frames: the machine ran other agents' builds (load 15-20), which delay the
timer's own wake-ups. A 144 Hz, 30 fps run whose time steps spread out was traced to those wake-ups: the timer's own
frame starts spread, and the main thread's wait on the render queue didn't change. Its rerun had time steps from
33.31 to 33.35 ms (p1 to p99).

**Decided:** #4932's timer paces at every limit, the limit equal to the refresh included: the timer and FIFO together
are as even as the timer alone, and the vsync alone isn't.

**Not changed:** the D3D9 device's own `D3DPRESENT_INTERVAL_ONE` reset (RenderWare's, matching code). A limit that
doesn't divide the refresh (30 on 144 Hz) shows frames for 4 and 5 refreshes in turn with any present that doesn't
tear, MAILBOX too. Only tearing avoids that. FIFO with 4 images can queue up to 3 frames when the display is slower
than the limit (59.94 Hz at 60): a little more latency, no unevenness.
