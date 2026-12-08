# 2026-12-05: the replay's catch-up frames turn the look-around camera by the mouse only once (GTA_FIXES, fpsAud3, #4956)

**Done.** fpsAud3's third audit of the landed frame-rate fixes (#5227 onward) found that #5328 (the replay plays back at
its recorded speed) and #5329 (the look-around camera stays 2.4 s at every rate) don't fit together. #5328's
`CReplay::Update` plays every recorded frame its playback clock has passed, so a playback frame longer than the
recording's plays two of them, and `CReplay::PlayBackThisFrame` runs `CReplay::ProcessLookAroundCam` for each. Each of
those calls added the frame's mouse movement to the camera's heading and pitch (or distance), and took the frame's time
step off #5329's `LookAroundCamTimeLeft`. Under `GTA_FIXES` a new `bLookAroundCamFrameTaken` now lets only the frame's
first call take them: `Update` clears it at the start of a playback frame, `ProcessLookAroundCam` sets it on its way
out, and a later call in the same frame turns the camera by nothing and leaves the time alone. It still sets the camera
from the latest recorded frame's target, as the last call has to.

**Measured.** A measuring tree of main with the scene hook and a scratch test block (not committed): headless i386 with
the null renderer and null audio, address randomisation off, every frame exactly 1000/R ms of game time. The test
records 3 s at R fps, then plays it back at 30 fps (the playback's frame limit, osw.cpp) with the mouse moving 4 counts
a frame for the first second, and counts `ProcessLookAroundCam`'s calls each frame.

| recorded at | frames with 2 calls (of 135) | look-around held after the mouse stops: PC / main / this | heading turned in the first second: main / this, against PC |
| --- | --- | --- | --- |
| 25 fps | 0 | 1.93 s / 2.37 / 2.37 | same / same |
| 60 fps | 0 | 1.93 s / 2.37 / 2.37 | same / same |
| 140 fps | 23 | 1.93 s / 2.03 / 2.37 | +0.10 rad (5 extra steps, 17%) / same |
| 300 fps | 15 | 1.93 s / 2.13 / 2.37 | +0.08 rad / same |

(PC's 1.93 s is its 60 frames at 30 fps. #5329 makes it 2.4 s at every rate; 2.37 is that to the nearest 30 fps frame.)

**Learned.** A playback frame plays more than one recorded frame only when the recording's frames are shorter than the
playback's: recorded above about 38 fps, since a frame is recorded once more than 26 ms have passed, and played at 30.
With the limiter on, PC's 25 fps records 40 ms frames and plays them at 25 fps, one a frame, so nothing changes there.

**Next.** None for this.
