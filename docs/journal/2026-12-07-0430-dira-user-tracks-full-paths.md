# 2026-12-07: user tracks' files and decoders opened without the shared current folder (GTA_FIXES, dirA, #4427)

Part of #4427, the follow-up #5463's "Not changed" named. #5463 took the stream packs' open off the process's current
folder. The user track player had the same pattern on two threads that aren't the game's:

- the stream thread: `CUserTracksStuff::GetTrackPath` (from `CreateDecoder`) did `CFileMgr::SetDirMyDocuments()`,
  opened `sa-ufiles.dat` by its bare name and did `SetDir("")`; `CreateDecoder` wrapped the track's
  `CAEDataStream::Initialise` in another `SetDirMyDocuments`/`SetDir("")` pair;
- the scan's thread (`writeUtraxThread`, from the menu's "Scan user tracks" or the start-up media scan): it did
  `SetDirMyDocuments()`, opened `sa-ufiles.dat`, built the "User Tracks" path from `CFileMgr::GetCurrentDirectory()`
  (`ms_dirName`), scanned, opened `sa-utrax.dat`, and ended with `SetDir("")`.

The current folder belongs to the whole process (Windows' `SetCurrentDirectory`, like `chdir`), and the game's thread
moves it for its own loads. `ms_dirName` is one buffer too, which every `SetDir` rewrites.

**What went wrong (PC's code, measured).** A headless x86-64 port (null renderer, OpenAL Soft's null output, FFmpeg
user tracks) with a scratch harness in the front end's menu. The data folder was a symlink copy of the install, so a
file written into it lands in the run's own folders. Seven generated 8-second tracks (.ogg, .wav and one .mp3 in a
subfolder) were in "User Tracks". `DIRA_MOVE` made the game's thread read `TEXT\american.gxt`'s header every frame, as
`LOAD_MISSION_TEXT` does (`SetDir("TEXT")`, open, read, close, `SetDir("")`). Two binaries from one tree, PC's code
and the fix:

| stress | runs | PC's code | fix |
| --- | --- | --- | --- |
| scans back to back, game thread in `TEXT` each frame (60 s) | 4 + 4 | all 4 crashed within 0.6-3.7 s (`free(): invalid size` in the scan thread's `FindFirstFileA`); 597 of 1,113 scans found no tracks; 0-byte `sa-ufiles.dat`/`sa-utrax.dat` in the data folder in all 4 | 83,344 scans, 0 bad, nothing written to the data folder; 0 of 166,698 game-thread reads failed |
| scans back to back, no stress (60 s) | 2 + 2 | the first scan of each run (started as the menu opened) found no tracks and wrote both files, 0 bytes, into the data folder; 0 of the next 199,998 | 200,000 scans, 0 bad |
| user-track plays on the stream thread, game thread in `TEXT` each frame (60 s) | 4 + 4 | 1 of 1,141 tracks failed to open; 4 of 83,242 game-thread reads failed | 0 of 1,140; 0 of 83,235 |
| the same with the game thread held 2 ms in `TEXT` before its open (120 s) | 6 + 6 | 15 of 3,432 tracks failed; 2,401 of 242,270 game-thread reads failed | 0 of 3,426; 0 of 242,248 |
| user-track plays, no stress (60 s) | 2 + 2 | 0 of 568 | 0 of 568 |

The crash is the scan building its "User Tracks" path: `new char[lstrlenA(GetCurrentDirectory()) + 15]`, then
`lstrcpyA` from the same buffer. When the game's thread's `SetDir("TEXT")` lands between the two, the copy is longer
than the block and runs past it. A bad scan's own path was the game's folder (so it found nothing), and its files
were opened in whatever folder was current. A failed user-track open makes the radio skip to an advert
(`RADIO_WAITING_TO_PLAY`'s `NO_TRACK` case). A failed game-thread read is the reverse: the stream thread's `SetDir("")`
took the game's thread out of `TEXT` before its open.

The install itself had one such file: a 0-byte `sa-utrax.dat` in the game's folder, dated 2026-12-06 10:44 local time,
in the middle of audA's user-track soaks, which scanned in play. It was left alone (the install is read-only to us).

**Fix** (`GTA_FIXES`, PC's code in `#else`). The user's folder is taken once, on the game's thread, into a fixes-only
buffer: by `InitializeUtrax`, which the audio's start-up calls before it starts the stream thread, or by
`startUtraxThread` before it starts the scan. If `InitUserDirectories` gives a relative folder (its `"data"` with no
documents folder in the registry), the game's folder is put in front, as PC's `SetDirMyDocuments` took it from there.
`GetTrackPath` opens `sa-ufiles.dat` by its full path, and `CreateDecoder` opens the track with no folder move (the scan
writes full paths). `writeUtraxThread` opens both files by their full paths and builds the "User Tracks" path from that
folder, with PC's separators, so `sa-ufiles.dat` holds the same bytes as PC's (checked against a PC scan). Neither
thread moves the current folder now. `readSaUtraxDat` and `CancelScan` run on the game's thread and keep PC's code.

**Rest of the audit.** No other thread depends on the current folder or moves it: the smooth-fade thread opens
nothing; the CD stream thread reads handles that `CdStreamOpen` opened on the game's thread (also on the Linux port);
the movie player's file is opened by `RenderFile` on the game's thread; RenderWare's file callbacks run on the game's
thread; `CAETrackLoader::ReadTrackHeader` (the beat minigames' `GetBeatInfo`) and `CAETrackLoader::Initialise` are the
game's thread's. The port's hang watchdog, settings and caches use full paths; its screenshots and Vulkan shader log,
written on the render thread by the name given, are a separate port change. With #5463 and this change, the
game's thread's own bare-name opens after a `SetDir` (all its loads) have no other mover left to race.
