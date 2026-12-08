# 2026-12-07: the ports end with _exit(1) when the X server goes away (edgeA, #4427)

Part of #4427. lifeB (its results comment on #4427, #5513) left this one: the only `exit()` mid-game is Xlib's default
I/O error handler, when the X server's connection breaks. It runs the game's static destructors without
`CGame::Shutdown`. hitchA once saw a GL x86-64 build abort in `CColModel::~CColModel` ("free(): invalid size") in
that kind of exit.

**Done.**
- **SDL's handler.** A probe built against the nix shell's SDL (sdl2-compat 2.32.72 over SDL 3.4.16) asked Xlib which
  I/O error handler was installed. Before and after `SDL_Init`, after making a GL window and a Vulkan window, and after
  `SDL_PumpEvents`, it was always libX11's own `_XDefaultIOError`, so SDL installs none.
- **Where it fires.** It's SDL's event pump on the main thread (`X11_PumpEvents` -> `XCheckIfEvent` -> `_XIOError`), with
  libX11 1.8.13, which has `XSetIOErrorExitHandler`.
- **XWayland.** SDL 3 picks its Wayland driver only when the compositor has `fifo-v1`, and otherwise falls back to X11
  (XWayland). So on a Wayland desktop the game is often an X11 client. On SDL's Wayland driver, a lost compositor is
  logged ("Wayland display connection closed by server (fatal)") and becomes a quit event, the game's normal quit.
- **Measured.** I used the x86-64 port on a private Xvfb. A new game was played for 15 s, then the Xvfb was killed,
  5 times each for GL (gles2, llvmpipe) and Vulkan (lavapipe), plain and ASan+UBSan:

| build | renderer | runs | exit | ASan reports | reports from the exit path (ASan or UBSan, stack through exit()) |
|---|---|---|---|---|---|
| main, plain | GL (gles2) | 5 | exit 1 (5) | 0 | - |
| main, plain | Vulkan | 5 | exit 1 (5) | 0 | - |
| main, ASan+UBSan | GL (gles2) | 5 | exit 1 (5) | 0 | 38 per run |
| main, ASan+UBSan | Vulkan | 5 | exit 1 (5) | 0 | 38 per run |
| this PR, plain | GL (gles2) | 5 | exit 1 (5) | 0 | - |
| this PR, plain | Vulkan | 5 | exit 1 (5) | 0 | - |
| this PR, ASan+UBSan | GL (gles2) | 5 | exit 1 (5) | 0 | 0 per run |
| this PR, ASan+UBSan | Vulkan | 5 | exit 1 (5) | 0 | 0 per run |

  No run had a signal or a hang. Every run on main printed Xlib's "X connection to :N broken", and every run with the
  change printed the port's line, with the buffered stdout written before it. The 38 reports per ASan run on main
  are UBSan's, from `~CRealTimeShadowManager` (`CShadowCamera::Destroy`, RenderWare's `baworobj.c` and `batypehf.c`)
  under `exit` <- `_XDefaultIOError` <- SDL's `X11_PumpEvents`.

**Learned.**
- The ASan runs show what the exit did. `exit` from `_XDefaultIOError` ran `~CRealTimeShadowManager`, which destroyed
  its shadow cameras' RenderWare cameras, rasters and world objects mid-play. Those destructors gave UBSan reports
  (misaligned members on x86-64). The process still ended with exit 1. These runs didn't crash, and neither did
  lifeB's. Whether `exit` crashes depends on what the game's statics hold at the time, as hitchA's
  `CColModel::~CColModel` abort showed. Ending with `_exit` runs none of them.
- **Saves.** The handler runs on the main thread inside SDL's event pump, which is between frames or in a wait on the
  render queue, and a save is written within one frame. Saves are also written to a `.tmp` and renamed over the slot's
  file only once whole (#5504), so even a save cut short leaves the old one.

**Decided.** window_sdl2.cpp installs `XServerGone` as Xlib's I/O error handler when SDL's video driver is `x11`:
- after `SDL_Init`, and again after each window is made, since StartGL may switch the driver;
- through `dlopen("libX11.so.6", RTLD_NOLOAD)` and `dlsym`, so the port still doesn't link libX11;
- it flushes stdout, prints one line (`port: the X server's connection (:N) is gone: the game ends here (exit 1)`) and
  calls `_exit(1)`, Xlib's own exit code.

macOS has none of this. docs/linux-port.md has a line on it.

**Next.** Nothing.
