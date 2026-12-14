# 2026-12-11: the stream thread is waited for before its track loader is deleted (tsanC, #4427)

**Done.** tsanB's ThreadSanitizer sweep (#4427) found by reading the code that `CAEStreamThread::Stop` deletes
`m_pTrackLoader` and only then does `CAEAudioHardware::Terminate` call `WaitForExit`. This is PC's own order: the
function is PC's, matched byte for byte before the split, and Android's `Stop` and `Terminate` have it too.
`MainLoop` runs until it next sees `m_bActive` false. A game quit while the thread was in `Service`, loading a radio
track (`GetDataStream` reads the loader's track and pack tables), read the deleted loader and its freed tables. User
tracks don't use the loader.

tsanC reproduced it in the x86-64 headless port (null renderer, OpenAL Soft), using a scratch tree's hooks that widen
the window. After fpsF's save loaded, the first `PlayTrack` in play (track 174) asked the game to quit in that frame
(`RsGlobal.quit`, as a closed window does), and `GetDataStream` slept 2 s on the stream thread before it read its
loader:
- **AddressSanitizer:** heap-use-after-free in `CAETrackLoader::GetDataStream` (AEPCTrackLoader.cpp, `TrackID >=
  m_numTracks`) on the stream thread. The memory was freed by `CAEStreamThread::Stop` from `CAEAudioHardware::Terminate`
  and `CAudioEngine::Shutdown`. 3 of 3 runs.
- **ThreadSanitizer:** 6 heap-use-after-free reports in `GetDataStream` and `lstrlenA` (the freed pack table's name).
  The thread went on to open the stream and `PrepareStream` it on a channel being shut down.

Without the sleep, the load has to overlap the shutdown: a track that starts as the game quits and is still being read
(from a slow disc or a busy drive) when `AudioEngine.Shutdown` runs. tsanB's 95 runs never caught it.

**Fix.** `Stop` waits for the thread (`WaitForExit`) after clearing `m_bActive` and before deleting the loader.
`Terminate`'s own `WaitForExit` then returns at once. The thread ends within one turn of its loop (a 100 ms sleep, plus
a load under way), and the smooth-fade thread is told to stop that much later.

**Checked.** Same hooks after the fix: 0 AddressSanitizer reports in 3 of 3 runs, and the log shows `Stop`'s wait, then
the loader's last read, and only then `Terminate`'s wait. ThreadSanitizer has no `GetDataStream` reports, only tsanA's
two PC audio hand-overs (`PlayTrack`, `PrepareStream`). The plain i386 builds with OpenAL and with the null audio device
(audio off) quit cleanly (exit 0), as does the OpenAL build with no audio device (`ALSOFT_DRIVERS=none`). Both pass
their 4 ctests.
