# 2026-12-11: Frame Pacing below the refresh, Vulkan's VK_EXT_present_timing (paceB, #5588)

**Done.** #5588's `VK_EXT_present_timing` part, after #5637's present_wait: with `FramePacing=1` and a frame limit
that is the refresh over a whole number (30 at 60 Hz), each paced present asks to be shown that many refreshes after
the frame before, so frames land on the display's own refresh grid instead of following #4932's CPU timer
([docs/linux-port.md](../linux-port.md#frame-pacing-present-timing)).

- `RQVKDevice.cpp` enables `VK_KHR_get_surface_capabilities2` on the instance where the loader has it, and
  `VK_EXT_present_timing` (with `VK_KHR_present_id2` and `VK_KHR_calibrated_timestamps`) on the device where it has
  the feature with relative times and the window's surface takes them. A FIFO swapchain gets
  `VK_SWAPCHAIN_CREATE_PRESENT_TIMING_BIT_EXT` once a paced present has been seen on screen; a paced present carries
  `VkPresentTimingsInfoEXT` (relative, nearest refresh cycle, `slots * refreshDuration`), with no feedback asked.
- After a timed frame is shown, the render queue's thread holds the next frame back until its slot less half a
  refresh and the slowest of the last 16 frames' work, which keeps the time from a frame's start to its showing
  near #5637's.
- `PortRendererWaitForPresent(on, limit)` now takes the limit (it goes with the next paced swap) and gives 0, 1 or 2
  (2: timed). `WaitForFrameLimit` (`osw_linux.cpp`, `osw.cpp`) then keeps its timer only as a bound 2% short of the
  limit's period.
- Defaults and menu rows are as #5637 left them (`FramePacing` off, no row).

**Learned.**
- **What the driver gives on Xwayland** (Mesa 26.2.4/26.2.8 RADV; read in Mesa's `wsi_common_x11.c`): relative
  times only, the request's dequeue as the only stage past the queue (no first pixel), and the refresh from RandR,
  which was 59.375 Hz here whatever KWin's output mode. A relative target counts from the last frame's completion;
  with NEAREST it's pulled half a refresh early, and Mesa's queue thread sleeps until then (Xwayland has no target
  MSC that works). So on a display that keeps a grid the frame lands on the refresh nearest its target. On one that
  doesn't, it's shown at once: this KWin drew on demand for the first seconds of play, and timed frames then came
  every 25 ms at 30 (40 fps). Hence the timer's 2% bound.
- **Mesa 26.2's X11 swapchain made with the present-timing flag divides by the display's RandR refresh** as it's
  made (`x11_update_present_timing_xrandr_estimate`); Xvfb's is 0, which gives SIGFPE. SDL's refresh there isn't 0,
  so it can't be the guard. The timed swapchain is only made once a present wait has come back; Xvfb never gets one.
- **KWin's virtual output can take another refresh:** `kscreen-doctor output.1.addCustomMode.1024.768.59940.reduced`
  (in the private session) gave a 59.87 Hz mode, and `output.1.mode.3` makes it current. Its software vblank follows
  it. That's what showed the timer drifting past a display a little slower than twice the limit. At exactly 60.00
  Hz the timer and the grid stay in phase, so #5637's path was already even in steady play there.
- **45 at 60 Hz** (and 25) can't be even on the display. A first version timed it as 1 and 2 refreshes in turn
  (a phase accumulator). It was no more even than the timer, and it ran 0.7% fast (25: 2.4%) from RandR's refresh,
  so only whole numbers are timed.
- A first version broke #5637's give-up chain (a new `if` between `if (seen)` and its `else if`), so a successful
  wait read as a failure and turned pacing off. The A/B caught it: the timed swapchain was made, but no swap was
  paced.

**Measured.** x86-64 port, RADV (RX 9060 XT), nix Mesa 26.2.4, a private headless KWin + rootful Xwayland, a new
game, 50 s runs, the last 40 s of play. Two runs each at limit 30, the scratch hooks (frame start, present call,
present-wait return) on the code as committed. present_timing was masked (`GTASA_PORT_VULKAN_TEST_MASK`) for #5637's
path:

| case | #5637 (present_wait only) | present_timing |
| --- | --- | --- |
| 60.00 Hz: intervals not 2 refreshes (of them 1) | 20 (12), 13 (8) | 7 (3), 6 (1) |
| 59.87 Hz | 27 (17), 37 (22) | 4 (1), 6 (1) |
| 59.87 Hz, last 20 s | 11 (7), 11 (7) | 0, 0 |
| frame start to on screen, 60.00 / 59.87 Hz | 13.9-14.0 / 9.0-9.2 ms | 10.8-11.9 / 11.9-12.6 ms |

The clean build gives 29.9 fps at 59.87 Hz (half its refresh) and 30.0 at 60.00. At 25 it gives 25.0, untimed.
`FramePacing` off writes `FramePacing=0` and runs as before. On Xvfb it runs as #5637 does (pacing off after the
software path's failed wait), with no crash. Both Linux builds (i686, x86-64) build.

**Next.** Not measured here: a real monitor's scanout and VRR, Wayland-native WSI (absolute times and first-pixel
stages there), NVIDIA/Windows drivers. Also the pacing loop's other open points (#5588): a refresh measured from the
feedback where the driver's is off, fractional limits on high-refresh displays.
