# 2026-12-07: the null renderer survives Xlib's exit(1); the shipped renderers already did (lifeB, #4427)

Part of #4427: the game's lifecycle on the ports, the cases lifeA left (its results comment on #4427). lifeB.

**Done.** lifeA found that when the X server goes (killed, or a session's end), Xlib's default I/O error handler calls
`exit(1)` with the game still running. The C++ static destructors then run with RenderWare still open. On the
null-renderer build that crashed: `~CRealTimeShadowManager` destroys its two `CShadowCamera`s, whose
`RwRasterDestroy` reached render_null.cpp's `rasterMemory` map, already destroyed. lifeB looked for the same order on
the renderers that ship, and ran the X server's death in play (a new game, a few seconds into state 9, on a private
Xvfb that was then killed) on scratch i386 builds:

| build | runs | result |
|---|---|---|
| null renderer, main | 1 | SIGABRT (heap corruption in `_Rb_tree_rebalance_for_erase`), exit 134 |
| null renderer + ASan, main | 1 | SIGSEGV, 4 heap-use-after-free in `RasterDestroy` under `~CRealTimeShadowManager` under `exit` under `_XDefaultIOError` |
| null renderer, with the change | 2 | exit 1, nothing else |
| null renderer + ASan, with the change | 2 | exit 1, no ASan report |
| GL (gles2), Vulkan (lavapipe) | 1 each | exit 1 |
| GL, Vulkan + ASan (`detect_odr_violation=0`) | 2 each | exit 1, no ASan or UBSan report from the exit |

**Learned.**
- Nothing in the game or the ports calls `exit()` while the game runs. `CNetworkPC::InitNetwork`'s two `exit(1)`s
  are in a unit the ports leave out, and nothing calls it on Windows either.
- The ports' crash handler ends with `_exit`, and `abort()` runs no destructors.
- On Windows, D3D9's exit is WinMain's return, after `CGame::Shutdown` has run `g_realTimeShadowMan.Exit()`. That
  leaves the cameras' pointers NULL, so their destructors do nothing.
- That leaves Xlib's I/O error handler, on any renderer under X11 (an X server killed or crashed, an `ssh -X` link
  dropped, Xwayland gone).
- There, GL's and Vulkan's raster destroy (`_rwOpenGLRasterDestroy`) hands the texture or target to the render
  thread's queue (`RQTexture`/`RQRenderTarget::Delete`), and Vulkan defers the memory's release to a later frame
  (`DestroyImage`'s `Defer`). So the destructor's call returns without reaching a container with a static destructor.
  Only the null renderer's map was reached. The render thread can still run while `exit()` destroys objects; six
  runs (four under ASan) didn't hit it.

**Decided.** render_null.cpp's map is made on first use and never destroyed (`RasterMemory()`, as win32.cpp's
`LiveHandles()` is). The null renderer is the CI's and the agents' headless build, so its exit should be as clean as
the shipped ones'. The game's own order (`CRealTimeShadowManager` destroying RenderWare objects from a static
destructor) is PC's, and harmless on the shipped renderers as far as these runs and the code show, so it's left alone.

**Next.** Nothing for this case.
