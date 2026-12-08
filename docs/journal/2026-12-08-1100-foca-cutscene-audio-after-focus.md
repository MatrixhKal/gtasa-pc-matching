# 2026-12-08: a cutscene stays in step with its audio after a focus loss (focA, #4427)

The user, on main's x86-64 Linux build (Vulkan): "when the audio is paused in a cutscene, the cutscene itself keeps
playing, so when the focus to the window comes back the audio is waaaay behind".

**Done.**

- **What PC does.** `MainWndProc`'s `WM_ACTIVATE` (inactive) calls `AudioEngine.PauseAllSounds()` and clears
  `ForegroundApp`. WinMain's loop then plays no frames (`Sleep(100)` a turn) and clears `bWindowActive`. The stream
  thread stops servicing (`IsForeground`). On return, `ResumeAllSounds` runs, `WM_SETFOCUS` calls
  `CGame::InitAfterLostFocus` (the pause menu, which waits for the cutscene's end), and the loop plays again. Nothing
  stops `CTimer`, so the first frame back measures its time from the last frame before the loss. `m_snTimeInMilliseconds`
  is clamped to 300 ms and the time step to 3. But the non-clipped step and clock, and the pause-mode clock, hold all
  the time away. In that frame `isForegroundWindow()` (`bWindowActive`) is still false, so a flyby cutscene's
  `IsCutsceneSkipButtonBeingPressed` is true: PC skips the cutscene on an alt-tab (cutA noted this).
- **What the port did.** `osw_linux.cpp`'s focus event does the same as `WM_ACTIVATE`, and the loop sleeps the same
  way. But `isForegroundWindow()` returns `ForegroundApp`, so the cutscene isn't skipped. `CCutsceneMgr::Update_overlay`
  adds `GetTimeStepInSecondsNonClipped()` to the cutscene's clock (and `CCutsceneCamera` its camera time), so the
  cutscene leapt ahead by the whole time away. Its track, paused by `PauseAllSounds` (OpenAL's `alSourcePause` keeps
  the cursor), went on from where it stopped.
- **Reproduced headless.** A scratch build of the x86-64 SDL2 port (Vulkan on lavapipe, OpenAL Soft's wave backend,
  a private Xvfb, the host's pads hidden with bwrap) started a new game (`GTASA_PORT_PLAY`), so the intro's first
  cutscene played. A logger wrote each frame's cutscene time and `AEAudioHardware.GetTrackPlayTime()`. Once the
  cutscene passed 8 s, `xdotool windowfocus` gave the focus to the root window for 10 s, then back.

  | | cutscene minus track, before the loss | first frame back: step, cutscene, track | cutscene minus track, after | first cutscene's end |
  |---|---|---|---|---|
  | before | +15 ms | 10.010 s, 18,243 ms, 8,265 ms | **+9,998 ms** to the end | at 22.4 s with the track at 12.4 s: the last 10 s of speech never heard |
  | after | +8 ms | 0.001 s, 8,234 ms, 8,285 ms | -31 to -51 ms | the track ends at 18.5 s, as without a focus loss |

  The -31 to -51 ms is the paused stream's fade-out, which plays on for a frame or two after the game stops.
- **Fix.** `CTimer::StartWindowAway` and `EndWindowAway`, next to `PauseAllSounds` and `ResumeAllSounds` in both
  `osw_linux.cpp`'s focus event and `osw.cpp`'s `WM_ACTIVATE`. These leave the time away out of every clock, as
  `CTimer::Suspend` does for a long load. A frame that runs while away (a load) counts only up to its own time, so
  the clock is never pushed past now. PC stops its game loop while away, and now its clocks stop with it.
- **Play and the menus.** The same build, after the intro, went 10 s away in play, came back, then went 10 s away with
  the pause menu open. Before the fix, the first frame back had a step of 3 (clamped) and a non-clipped step of 501
  (10 s): the clock jumped 300 ms, and the non-clipped and pause-mode clocks jumped 10 s each time. After the fix,
  the first step is 0.234, and no clock jumps. The pause menu opens on return in both, and the game's user pause holds.
  The non-clipped step also drives the script's `TIMERA`/`TIMERB` (`script.cpp`), which used to jump by the time away
  in the frame before the menu opened.

**Learned.**

- **Other clocks it touches.** The radio's station tracking and the menu's fades go by the pause-mode clock, which
  now leaves out the time away. That matches the paused stream. A user track is on the same stream, paused and resumed
  by the same calls. A replay keeps its own copy of the clocks (`CReplay::StoreStuffInMem`), not `oldTimerValue`, so it is
  unaffected.
- **Windows builds no longer skip either (the user's choice: "Yes, keep the cutscene").** `osw.cpp`'s
  `isForegroundWindow` returns `ForegroundApp`, as the ports' does, instead of `bWindowActive`. Its only caller is
  `CCutsceneMgr::IsCutsceneSkipButtonBeingPressed`. `bWindowActive` itself is unchanged, and so is
  `IsForegroundAndInactive`. The pause on focus, the mouse capture and the pads don't read `isForegroundWindow`, so
  none of them changes. An alt-tab now carries on with the cutscene on every build, in step with its audio. Checked by
  the CI builds of the Windows exes only. A run on the laptop needs an exe of this branch built there or by a release
  workflow, so it wasn't done.

**Next.** Nothing.
