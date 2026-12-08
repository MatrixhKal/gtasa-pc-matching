# 2026-12-07: quitting while the game is in the background no longer hangs (lifeA, #4427)

Part of #4427: the game's lifecycle on the ports, lifeA. The other cases are in lifeA's results comment on #4427.

**Done.** lifeA's scratch build of the i386 port (SDL2 window, null renderer, `scene-hook.patch`) ran on a private Xvfb
with openbox, fpsF's day-22 save loaded (CJ in an interior, area 3). Once in play, another window (`xmessage`) was
given the focus, and a second later the game was sent SIGTERM, SIGINT or the window's close (WM_DELETE_WINDOW).

**Learned.** On main every such quit hung: the process never exited, its main thread at 100% CPU. The hang watchdog's
report (`hang-*.txt`) had the main thread in `CAEAudioHardware::Service` called from `CAudioEngine::Shutdown`, which
is `StopAmbienceTrack(true)`'s loop: it services the audio until the ambience track has stopped. Only the stream
thread stops a track, and `CAEStreamThread::MainLoop` does nothing while `IsForeground()` is false (it pauses the
stream on the way out and sleeps). So the wait never ends while the window is away. The same quits with the window
focused exit at once. lifeA's first matrix hit it by chance too: the runs that hung were the ones where another run's
window had just taken the focus.

| quit with another window focused | main (PC's code) | with the change |
|---|---|---|
| SIGTERM, SIGINT, window close | hung, 6 of 6 (100% CPU, killed after 20-30 s) | exit 0 in 0.07-0.21 s, 12 of 12 |

On a desktop this is a game closed from a task bar or a dock while another window is in front, killed from a
terminal (the terminal has the focus), or ended by a logout's SIGTERM. PC has the same code (WinMain's
`AudioEngine.Shutdown` after `WM_CLOSE`, and `WM_ACTIVATE` clears `ForegroundApp`); it wasn't run on Windows.

**Decided.** `CAudioEngine::Shutdown` waits for the ambience track only when the game is in the foreground
(`StopAmbienceTrack(IsForeground())`). In the background it only tells the track to stop: `AEAudioHardware.Terminate`,
a few lines later, stops the stream thread either way. In the foreground nothing changes.

**Next.** The rest of lifeA's cases.

*Note (lifeB, 2026-12-07):* this entry was merged saying "3 of 3", lifeA's first count. Its final measurement, in
#5505's body, is 6 of 6, and the table now says so.
