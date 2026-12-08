# 2026-12-05: the car's cruise sound builds up as slowly at every frame rate (GTA_FIXES, fpsY, #4956)

Part of #4427 and #4956, item X7 of fpsX's audit of the audio code (the list is on #4956). The reference for these
fixes is 25 fps.

**The sound.** `CAEVehicleAudioEntity::ProcessPlayerVehicleEngine`: in top gear at full throttle the player's car
moves from the acceleration loop to the cruise loop (`AE_STATE_PLAYER_CRZ`), whose pitch and volume then build up with
`m_CrzCount`, +1 a frame (-0.25 a frame while the car slows hard) up to `AE_CRZ_MODE_FRAMES_TO_MAX_OUT` (150). The
tests that move between the two loops on a hill compare the speed's change in one frame (`fSpeed - fPrevSpeed`, in
units of 1/50 s) with `AE_ACC_TO_CRZ_SPEED_CHANGE` (0.001), `AE_CRZ_TO_ACC_SPEED_CHANGE` (0.0015) and
`AE_ACC_FOR_CRZ_COUNT` (0.05). A frame's change is smaller the shorter the frame, so these thresholds are accelerations
that grow with the frame rate: 0.001 a frame is 1.25 m/s² at 25 fps, 3 at 60, 7 at 140 and 15 at 300. So at high
rates a car climbing a hill still gaining speed counts as not gaining it, goes to the cruise loop, and seldom leaves it.

**Measured.** The headless i386 null-renderer port with the scene hook and a scratch test block (not committed),
frames of exactly 1000/R ms of game time; uncapped on the real clock. The null audio device mixes on the real clock,
so in the headless port (about ten times faster than real time) play positions lagged and the acceleration loop never
ended; OpenAL Soft's output was made a loopback device rendered by game time once a frame (48 samples a game
millisecond). CJ in an Infernus at full throttle on the LS airport's runway (a teleport treadmill keeps it on the
flat): the time from entering the cruise state until `m_CrzCount` reaches 150:

| rate | PC | fix |
| --- | --- | --- |
| 25 fps | 6.00 s | 6.00 s |
| 30 fps | 5.00 s | 6.00 s |
| 60 fps | 2.50 s | 6.02 s |
| 140 fps | 1.07 s | 6.00 s |
| 300 fps | 0.50 s | 6.00 s |
| uncapped | 0.07 s | 6.00 s |

At 25 fps the fixed run's log is PC's line for line. The hill tests weren't reproduced reliably: a hill entry to the
cruise loop needs the 2 s window after a cruise-to-acceleration switch (`IsCrzInhibitedForTime`), and runs differ; the
thresholds above are worked out from the constants.

**The change.** Under `#if defined(GTA_FIXES)`, PC's code in the `#else`: the count's steps and the three speed
changes are times half the time step, so they're PC's a frame at 25 fps (2.0 of time step) and nothing changes there.
