# 2026-12-10: Frame Pacing, Vulkan's present_wait before each frame (paceA, #5588)

**Done.** #5588's first part, the widely supported Vulkan path: with `FramePacing=1` (settings.ini's `[GTA:San
Andreas]`, the Windows registry; off by default, since the issue doesn't name a default; no menu row), a frame whose
flip waits for the refresh in a queue (FIFO, FIFO_RELAXED: a frame limit at or below the refresh) starts only once
the one before it is on screen.

- `RQVKDevice.cpp` opens the device with `VK_KHR_present_id` and `VK_KHR_present_wait` where it has both, with their
  features, gives every present an id, and for a paced swap calls `vkWaitForPresentKHR` on the render queue's thread
  right after the present (the swapchain is externally synchronised: only that thread touches it). A wait gives up
  after 100 ms; three in a row turn pacing off until the next swapchain.
- `glue/rwmbr_os.cpp` decides at each flip whether the swap is paced (the setting, vsync without mailbox, the backend
  able to wait) and counts paced swaps; the backend posts a semaphore once for each; the main thread's
  `PortRendererWaitForPresent` takes every post before the frame (through `OS_SemaphoreWait`, which keeps the window
  answering on both platforms).
- `WaitForFrameLimit` (`osw_linux.cpp`, `osw.cpp` under `GTASA_RENDER_SETS`) waits there first. At a limit of the
  refresh (or above, with `GTASA_PORT_VSYNC=1`) the display is the clock and #4932's timer doesn't also wait; below
  it the timer keeps the limit.
- Off, or without the extensions, or with a mailbox/IMMEDIATE present, everything is as before (the present ids are
  the one difference: an id on each present where the device has them).

**Learned.**
- **What the drivers here offer** (Mesa 26.2.8): RADV (the machine's GPU is an RX 9060 XT, GFX1200, not the RX 5700 XT
  of earlier entries) has `VK_KHR_present_id`/`present_wait`, `present_id2`/`present_wait2` and `VK_EXT_present_timing`
  (revision 3), but no `VK_GOOGLE_display_timing`. lavapipe has none of them. (vulkaninfo, system Mesa 26.2.8; the
  game ran on nix's 26.2.4.)
- **On Xvfb** RADV's surface says it supports present_timing (stages: queue operations end, first pixel out) and
  present_wait2, but the DRI3 path fails (`VK_ERROR_SURFACE_LOST_KHR` at the first acquire: Xvfb has no DRI3), and
  with `MESA_VK_WSI_DEBUG=sw` FIFO never blocks and no present wait comes back: a probe on system Mesa saw every wait
  time out at 100 ms, and the game on nix's Mesa got `VK_ERROR_DEVICE_LOST` from it (the device was fine). So Xvfb
  can't measure pacing, and both the give-up and the failure have to turn pacing off rather than stop the game.
- **A display with a real clock, privately:** KWin's virtual backend (`kwin_wayland --virtual`, headless, a 60 Hz
  software vblank) under `dbus-run-session` with its own runtime dir, HOME and XDG folders, and a rootful Xwayland
  `:387` on it (`-fullscreen`). There RADV's DRI3 path works, FIFO blocks at the refresh, and present_wait comes back
  at each frame's present. present_timing is offered there too, but only with relative times and the queue/dequeue
  stages (no first-pixel time). SDL reads that Xwayland's refresh as 59 Hz, so the 60 limit counts as above it
  (MAILBOX); the 60 cases ran with `GTASA_PORT_VSYNC=1`.
- A second thread can't watch the presents here: its waits (blocking or polled) on Mesa's X11 swapchain stopped coming
  back once the FIFO swapchain was made, so the measurement stayed on the render thread (as the code does: the
  swapchain is externally synchronised anyway).

**Measured.** The x86-64 port, Vulkan on RADV (RX 9060 XT), Mesa 26.2.4 (nix), a new game
(`GTASA_PORT_PLAY`), 45 s a run, the last 15 s of play; on the private KWin/Xwayland (60 Hz). A scratch build (not
committed) logged each frame's start (after `WaitForFrameLimit`), each present's id and time, and when each was
reported on screen: the paced wait's own return with the setting on; with it off, the render thread's polls
(`vkWaitForPresentKHR` with a timeout of 0) after each acquire and present, which are at the vblank when FIFO's queue
is full (the acquire waits for it). At 30 fps the queue doesn't fill, so those polls run once a frame and the "off"
time to screen there (37 ms) is only an upper bound.

| case | frame time mean / sd / p1 / p99 ms, off | on | start to on screen mean / p99 ms, off | on |
| --- | --- | --- | --- | --- |
| limit 60, `GTASA_PORT_VSYNC=1` (FIFO_RELAXED) | 16.67 / 0.44 / 16.67 / 16.67 | 16.66 / 0.13 / 16.40 / 16.94 | 61.1 / 73.2 | 16.6 / 16.9 |
| limit 30 (FIFO_RELAXED) | 33.33 / 0.00 / 33.33 / 33.33 | 33.33 / 0.00 / 33.33 / 33.34 | (upper bound 37.0) | 16.7 / 17.1 |
| uncapped, `GTASA_PORT_VSYNC=1` (FIFO) | 16.67 / 0.45 / 15.54 / 17.91 | 16.67 / 0.11 / 16.38 / 17.08 | 97.6 / 98.2 | 16.6 / 17.0 |
| uncapped (MAILBOX, not paced) | 2.85 / 0.44 (365 fps) | 2.53 / 0.52 (407 fps) | | |

- The display intervals (one on-screen report to the next) were 16.66-16.69 ms in every FIFO case.
- The uncapped MAILBOX pair runs the same code (not paced). Its difference is the machine's load and the scratch
  build's polls.
- The clean build: off (and no key, which wrote `FramePacing=0`) gives the same trace lines and 60.0 fps as origin/main
  at limit 60, apart from the new `present_wait` line. On Xvfb (`MESA_VK_WSI_DEBUG=sw`) with the setting on, the first
  wait failed with `VK_ERROR_DEVICE_LOST`, and the game went on unpaced at 30.0 fps. The first build aborted there, in
  `Check`: fixed before the PR.

**Not done / next.**
- A real monitor: a Radeon on a desktop session, the GTX 1050 laptop (Windows Vulkan), a VRR display. The
  compositor here is a software 60 Hz clock with no scanout, so "on screen" is Xwayland's present-complete, not a
  photon.
- `VK_EXT_present_timing` (RADV has it): scheduled presents and first-pixel times, the issue's third step.
- Metal's timed presents (`presentDrawable:atTime:`, `CAMetalDisplayLink`), for a macOS agent; GL and D3D9 stay as
  they are.
- A menu row, if wanted, can read `GetFramePacing`.
