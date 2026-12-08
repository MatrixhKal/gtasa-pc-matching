# 2026-12-05: the replay's look-around camera stays as long at every frame rate (GTA_FIXES, fpsAG, #4956)

Part of #4956, from fpsAD's third static audit (D23 in its list on #4956). The reference for these fixes is 25 fps.
fpsAE has the replay's playback speed (D6); this is only the look-around camera's 60-frame counter.

**How it was measured.** A measuring tree of main with the scene hook and a scratch test block (not committed):
headless i386 with the null renderer and null audio, address randomisation off, every frame exactly 1000/R ms of game
time ("uncapped" is the real clock, about 2,000 fps here). A runtime switch put the fix on and off in one binary. The test
calls `CReplay::ProcessLookAroundCam` once a frame, as `CReplay::PlayBackThisFrame` does in a replay, with
`bAllowLookAroundCam` set; the mouse moves 10 counts on one frame (the test sets `NewMouseControllerState.m_AmountMoved`
in `CPad::UpdatePads`), then not at all. The time the camera stays round (`LookAroundCamCounter` non-zero):

| look-around camera held after the mouse stops | 25 fps | 30 | 60 | 140 | 300 | uncapped |
| --- | --- | --- | --- | --- | --- | --- |
| PC | 2.36 s | 1.97 | 0.98 | 0.42 | 0.20 | 0.02 |
| fix | 2.36 s | 2.40 | 2.38 | 2.40 | 2.40 | 2.40 |

(At 25 fps the 60th frame is 2.36 s after the first.)

**Cause.** `ProcessLookAroundCam` sets `LookAroundCamCounter` to `REPLAY_LOOK_AROUND_FRAMES` (60) when the mouse moves
and takes 1 off it a frame; at 0 the replay's own camera comes back. So the look-around lasts 2.4 s at 25 fps, 0.42 s at
140 and 0.2 s at 300, where the camera snaps back between two movements of the mouse.

**The change.** Under `GTA_FIXES` (replay.cpp) the 60 are frames of PC's 25 fps counted in time steps: a new
`LookAroundCamTimeLeft` starts at 60 x `REPLAY_LOOK_AROUND_FRAME_TIME_STEP` (2.0, PC's 25 fps time step) and loses each
frame's time step, and `LookAroundCamCounter` goes to 0 when it runs out. The time step, not the game clock's 40 ms
(#5193's form), because in a replay the game clock is the recording's (`CPacketTimer` sets it as each recorded frame
plays) while the time step stays the real frame's. At 25 fps the 120 run out on the 60th frame, as the counter did, so
nothing changes.
