# 2026-12-07: the ports' screenshots and shader log by full paths on the render thread (port, dirA, #4427)

Part of #4427: the ports' own share of dirA's audit of what depends on the process's current folder off the game's
thread (the game's share is #5463 and dirA's user-tracks and audio-waits PRs). Two files are written on the render
queue's thread by the name they were given:
- the screenshots: `$GTASA_PORT_SCREENSHOT`'s and a test pad file's `screenshot` line, through
  `PortRendererWriteScreenshot` (GL ES 2, Vulkan and Metal);
- `$GTASA_PORT_VULKAN_SHADER_LOG`, which `RQ_Command_rqBuildShader` appends to.

A relative name was taken from the current folder at the moment of the write. The game's thread moves that folder for
its own loads (`CFileMgr::SetDir`: `TEXT`, `DATA`, `MODELS\TXD`, the user folder). So a shot taken during a load
landed in that load's folder.

**Measured.** An x86-64 SDL2 port with Vulkan on lavapipe ran on a private Xvfb, in the front end's menu. The data
folder was a symlink copy of the install. A scratch harness made the game's thread read `TEXT\american.gxt` every frame
(`SetDir("TEXT")`, open, read, `SetDir("")`) and stay in `TEXT` for a while first, as a long load does. 32 shots
(`GTASA_PORT_SCREENSHOT=1000,1010,...,1310:shot-%d.ppm`):

| game thread in `TEXT` each frame | before | after |
| --- | --- | --- |
| 20 ms | all 32 in `text/` | all 32 in the data folder |
| 2 ms | all 32 in the data folder | all 32 in the data folder |

The shot goes wherever the game's thread is when the render thread swaps. With short stays it's the data folder;
with long ones, the load's folder.

**Fix** (port code, plain). `PortRendererOpen` takes the folder the game started in (its data folder: main changes
to it before RenderWare opens, and the Windows exe's working folder is its own), on the game's thread, before the render
queue's thread starts. `PortRendererFullPath` puts it in front of a relative name, and the screenshot writer and the
shader log use it. A full name is used as given. The log line now names the full path written.
