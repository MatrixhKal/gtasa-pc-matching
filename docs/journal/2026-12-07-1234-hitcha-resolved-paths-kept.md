# 2026-12-07: the port keeps its case-insensitive path matches (hitchA, #4427)

**Done.** hitchA logged every frame's wall time on the x86-64 Linux port (Vulkan on RADV, GL on radeonsi, an
uncommitted recorder with zone timers on the main loop's phases and counters in the port's layers) to find the frame-time
hitches players feel. One cause of steady cost in the port's own file layer is fixed here.

`ResolvePath` (`port/linux/platform/win32.cpp`) turns the game's `DATA\...` paths into the files on disk. A path whose
case differs from the disk's is matched one folder at a time, each a full directory listing (`MatchComponent`). The game
asks for some of those paths over and over:

- with the frame limit off or above 30, `FrameLimitInUse` (osw_linux.cpp, osw.cpp) calls `AudioEngine.IsBeatInfoPresent`,
  which reads the playing stream's track header from its pack (`CAETrackLoader::ReadTrackHeader`, PC's own per-frame
  read when its limiter is off). It's called twice a frame (the limit's wait and the flip's flags), and
  `AUDIO\STREAMS\AMBIENCE` is `audio/streams/AMBIENCE` in the user's install: 2 opens and 6 directory listings every
  frame, 57 us a frame on the drive below (3% of a 1.7 ms frame);
- `CFileMgr::SetDir` goes into `DATA`, `TEXT` and `data\decision\allowed` for each load.

**Fixed** (port code): `ResolvePath` keeps what each such path was found as (a relative one with the current folder in its
key), and gives it again after one `access()`. A file that's gone is matched again, and a path that wasn't found isn't
kept, so nothing the game sees changes. The cache is cleared past 4,096 paths.

**Measured** (x86-64 RelWithDebInfo, RX 5700, Vulkan on RADV on a private Xvfb with `MESA_VK_WSI_DEBUG=sw`, uncapped,
fpsF's day-22 save, a scripted drive LS -> SF -> LV at 55 m/s, 14 km):

| the drive's frames | frames | mean ms | median | p99 | max | ResolvePath a frame | folder listings a frame |
|---|---|---|---|---|---|---|---|
| before | 129,383 | 1.963 | 1.74 | 4.29 | 82.5 | 2 calls, 57.5 us | 6 |
| after | 127,090 | 1.999 | 1.74 | 4.93 | 20.2 | 2 calls, 8.5 us | 0 |

"After" also has hitchA's shaderc warm-up (the 82.5 ms frame's fix), which touches no file. The 49 us a frame saved is
the counters' measure. Mean and p99 are within the noise of a machine shared with other runs, so this is a steady cost
removed, not a hitch. GL (radeonsi) had the same 6 listings a frame before (53.2 us).

**Learned.** The rest of the hitch survey (Vulkan, GL, drive, flight, interiors, explosions, weapons, a mission and its
cutscene) is in #4427's results comment. PC's own streaming didn't hitch on the drive (`CStreaming::Update` 0.01 ms a frame on
average, no long `LoadAllRequestedModels` frame).

**Next.** `FrameLimitInUse` still reads the track header twice a frame (now one `open` and a small read each). Reading it
once a frame, or only when the track changes, would be a change to PC's limiter test (#4932's), left as it is.
