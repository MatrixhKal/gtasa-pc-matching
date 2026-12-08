# 2026-12-07: an Allow tearing setting chooses the immediate present mode (tearA, #5486)

**Done.** ZantetsukenGT asked (#5486) for the present mode to be the player's choice: #5322 never tears in play
(vsync, or MAILBOX above the refresh), and a player who wants the least input latency at a high frame rate should be
able to have IMMEDIATE, tearing and all. The default stays #5322's.

- `AllowTearing` beside the other values the game keeps in the registry: settings.ini's `[GTA:San Andreas]` on Linux
  and macOS, `HKCU\SOFTWARE\Rockstar North Ltd\GTA:San Andreas` on Windows (a string, or a DWORD there). `1` is on;
  no key, `0` or anything else is off. A user folder or registry without it gets `AllowTearing=0` written at the start,
  so it's there to find.
- On, `PlayFlipFlags` (`osw_linux.cpp`, and `osw.cpp` for the Windows builds) passes no `rwRASTERFLIPWAITVSYNC` in play
  at any frame limit and refresh rate. The backends already did the rest for a flip without vsync: GL's swap interval
  0 (`window_sdl2.cpp`, `window_win32.cpp`), Metal's `displaySyncEnabled` NO, D3D9's `D3DPRESENT_INTERVAL_IMMEDIATE`
  (`_rwD3D9RasterShowRaster`'s reset), and Vulkan's IMMEDIATE, else MAILBOX. Vulkan's list gets FIFO_RELAXED before
  FIFO (`RQVKDevice.cpp`'s `MakeSwapchain`), as the request asked: the one change a flip with vsync never reaches.
- Off is #5322's code path unchanged. `$GTASA_PORT_VSYNC` (0 or 1) still goes first. The frame limiter, the loading
  screens and the movies are unchanged: they keep their vsync, so D3D9 resets its device and Vulkan makes a swapchain
  where a loading screen ends, as PC did with its limiter off.

**Decided.** A settings.ini (registry) key, not a menu entry. The request asked for a pause-menu entry, and Display
Setup > Advanced is where it would go, but every entry there is PC's own: the ports' choices so far are values of PC's
entries (the Frame Limiter's limits, Antialiasing's 8x, 16x and FXAA, whose texts are the same in every language). A
new entry would need its label in each language's GXT, or an English label in every language, and gta_sa.set stays at
PC's 2900 bytes either way. So this PR says `Refs #5486`: the menu entry is left for the maintainer's call.
`VK_EXT_present_timing` (pacing from the display's own timing, the request's future work) isn't done.

**Checked** (the x86-64 port, CMake's default build type; a private Xvfb 1024x768, which SDL reports as 60 Hz;
Vulkan on RADV, RX 5700, with `MESA_VK_WSI_DEBUG=sw`; GL ES 2 on llvmpipe; `GTASA_PORT_PLAY` into a new game, Return
skipping the movies; 40-50 s a run; `GTASA_PORT_TRACE`). "main" is origin/main 69140948e built the same way; the
choice in play is the last flip and present-mode line of each run:

| renderer | frame limit | main | `AllowTearing=0` | `AllowTearing=1` |
| --- | --- | --- | --- | --- |
| Vulkan (RADV) | 30 | vsync: FIFO_RELAXED, 30.0 fps | vsync: FIFO_RELAXED, 30.0 fps | no vsync: IMMEDIATE, 30.0 fps |
| Vulkan (RADV) | 60 | vsync: FIFO_RELAXED, 60.0 fps | vsync: FIFO_RELAXED, 60.0 fps | no vsync: IMMEDIATE, 60.1 fps |
| Vulkan (RADV) | 300 | vsync, mailbox: MAILBOX, 286 fps | vsync, mailbox: MAILBOX, 298 fps | no vsync: IMMEDIATE, 300 fps |
| Vulkan (RADV) | uncapped | vsync, mailbox: MAILBOX, 389 fps | vsync, mailbox: MAILBOX, 310 fps | no vsync: IMMEDIATE, 325 fps |
| GL ES 2 (llvmpipe) | 30 | vsync: interval 1 | vsync: interval 1 | no vsync: interval 0 |
| GL ES 2 (llvmpipe) | 60 | vsync: interval 1 | vsync: interval 1 | no vsync: interval 0 |
| GL ES 2 (llvmpipe) | 300 | vsync, mailbox: interval 1 | vsync, mailbox: interval 1 | no vsync: interval 0 |
| GL ES 2 (llvmpipe) | uncapped | vsync, mailbox: interval 1 | vsync, mailbox: interval 1 | no vsync: interval 0 |

llvmpipe draws only about 20 fps here, so GL's runs say nothing about the limit. llvmpipe's EGL has no adaptive
interval, so vsync is 1 there, as in #5322. The uncapped rates differ with the machine's load (other agents' runs), not
the mode.

- **Off is #5322's, line for line:** every trace line that says a choice (the flip, each present mode with the driver's
  modes, each swapchain, each swap interval), in order, is the same with `AllowTearing=0` (and with no key) as on main,
  for every renderer and limit.
- **On:** IMMEDIATE (Vulkan) and swap interval 0 (GL) in play at every limit, the limiter still keeping 30, 60 and
  300. The movies before play still wait for the refresh (FIFO_RELAXED), so Vulkan makes one more swapchain as play
  starts.
- **No key:** the run wrote `AllowTearing=0` into settings.ini, and chose as main did.
- **A mode change in play** (the test pad's `mode 2`, 1024x768, then `mode 1`, as the menu's resolution): on, Vulkan
  made a swapchain for each new size with IMMEDIATE (`Vulkan swapchain 1024x768, 4 images, present mode 0`, then
  800x600 again) and GL kept its interval 0 (the window keeps its context, and nothing set another); off, each new
  swapchain was FIFO_RELAXED, as on main.
- Not seen here: tearing itself. Xvfb shows nothing, and Mesa's software WSI on Xvfb never blocks for FIFO. The
  Windows builds (D3D9, GL, Vulkan) were built by CI only; the D3D9 path is the one PC's own flip took with its
  limiter off. Whether a window tears is also the window system's: a composited window may still show whole frames.

**Next.** The menu entry, if wanted (with its GXT labels); `VK_EXT_present_timing` where drivers have it.
