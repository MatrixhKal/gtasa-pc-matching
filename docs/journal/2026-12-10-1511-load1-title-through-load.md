# 2026-12-10: a game's load shows the loading screens, not the title, however fast the start-up goes (load1, #5617)

**Done.** The user's report: on the x86-64 Linux port (Vulkan, high frame rate), clicking quickly through the start-up
showed the title splash (`title_pc_US`, the "GTA San Andreas" logo with the legal text) through a new game's or a
save's load, instead of the loading screens with the bar.

- **Cause.** `CLoadingScreen::NewChunkLoaded` moves from the title (`m_aSplashes[0]`) to the first `loadscs.txd` splash
  only once `LOADING_FIRST_SPLASH_TIME` (5.5 s) has passed since `CLoadingScreen::Init`, which `WinMain`'s
  `GS_INIT_ONCE` calls before the start-up's load. On PC that time had always gone by a game's load: the title's fade in
  (51 frames), the start-up's load, the title's hold and fade out (250 frames, about 4 s at 60 Hz with the flip waiting
  for the refresh) and the menu. Now the title skips (#5539), and the hold and fades are counted in frames, so a fast
  refresh or a present with no vsync wait shortens them too. The game's load then started inside the 5.5 s. A load
  shorter than what was left (about 0.5 s here) drew the title at every chunk, and its last change
  (`DoPCScreenChange(true)`) faded the title *in* again instead of out, because `m_bFadeInNextSplashFromBlack` was still
  set from `DoPCTitleFadeOut`. The title then stayed on screen through the rest of the load, until the game's first
  frame.
- **Fix.** `DoPCTitleFadeOut` ends with the title's time counted as passed (`m_timeSinceLastScreen` set 5.5 s back), so
  the game's first chunk fades in a loading screen. Everything else is PC's: the splash order and times, the bar, the
  fade out at the 140th chunk and the black after it. Where PC's 5.5 s had already passed (every load on PC at 60 Hz),
  nothing changes.

**Checked.** Headless x86-64 port, Vulkan on lavapipe, 800x600 on a private Xvfb with openbox. Each run had a scratch
`HOME`, `XDG_*` and `GTASA_USER_DIR`, a short `XDG_RUNTIME_DIR`, the test pad only, and bwrap with no `/dev/input` or
udev. XTEST Return presses went through the movies and the title. The menu was driven by keys to New Game or Load Game
(a copy of a save in the scratch folder).
- **Probe (not committed).** main: Init at t, the game's chunk 0 at t + 1.79 s still on splash 0, then 140 chunks on
  splash 0 and only the last change. With the fix: the change to splash 1 at chunk 0, then the last change from splash 1.
- **Frames.** A 30 fps capture of each run, with the frame limiter off and on (`GTASA_PORT_FRAMELIMITER=0/1`), for New
  Game and Load Game. Before the fix, all four runs showed the title all through the load, for about 3 s. With the fix,
  all four showed a loading screen, then black.
- **Bisect.** v0.2.2 (with #5567's skip) shows the title. So does v0.2.1, without the skip: its EAX, Nvidia and title
  screens ran at the unthrottled present rate on Xvfb, about 300 frames a second. So it's not #5567 alone. Any fast
  enough refresh can reach it.
- **Build.** The x86-64 port builds. The gates build the rest.

**Next.** The title's hold and fades stay counted in frames, as PC's are: at 144 Hz the hold is about 1.7 s, not 4 s. It
can be skipped now anyway (#5539). They're left as PC's, and could be timed in a later change if wanted.
