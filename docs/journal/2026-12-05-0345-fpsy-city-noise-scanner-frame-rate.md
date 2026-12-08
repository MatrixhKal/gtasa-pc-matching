# 2026-12-05: the city noise and the police scanner fade as fast at every frame rate (GTA_FIXES, fpsY, #4956)

Part of #4427 and #4956, item X20 and half of X22 of fpsX's audit of the audio code (the list is on #4956). The
reference for these fixes is 25 fps. #5227 fixed the rain and the wind gusts in the same file.

**The sounds.** `CAEWeatherAudioEntity::UpdateParameters`, once a frame for each weather sound: the city noise follows
its level by 0.3 dB a frame and lets a passing car's boost go by up to 1.3 dB more a frame, and once CJ leaves the main
map (an interior) the wind and the city noise fade out by `AE_WIND_VOLUME_STEP_DOWN_SIZE` (0.6 dB) a frame to their
stop. `CAEPoliceScannerAudioEntity::UpdateParameters`: a scanner report cut off fades by `AE_PS_VOL_FADE_STEP` (6 dB)
a frame. No time step anywhere.

**Measured.** The headless i386 null-renderer port with the scene hook and a scratch test block (not committed),
frames of exactly 1000/R ms of game time; uncapped on the real clock. OpenAL Soft's output was a loopback device
rendered by game time once a frame. CJ outdoors in LS, then `CGame::currArea` set to an interior's (1): the time until
the city noise's sound stops:

| rate | PC: city noise out | fix |
| --- | --- | --- |
| 25 fps | 2.12 s | 2.12 s |
| 30 fps | 1.77 s | 2.10 s |
| 60 fps | 0.88 s | 2.08 s |
| 140 fps | 0.39 s | 2.08 s |
| 300 fps | 0.18 s | 2.08 s |
| uncapped | 0.05 s | 2.07 s |

At 25 fps the fixed runs' logs are PC's line for line. The scanner's fade wasn't measured: 30 dB in 0.2 s at 25 fps
worked out from the step, 0.04 s at 140.

**The change.** Under `#if defined(GTA_FIXES)`, PC's code in the `#else`: each step is times half the time step, so
it's PC's a frame at 25 fps (2.0 of time step) and nothing changes there.
