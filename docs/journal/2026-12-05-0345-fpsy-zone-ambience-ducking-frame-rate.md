# 2026-12-05: zone ambience, the radio's ducking and the global ducking fade as fast at every frame rate (GTA_FIXES, fpsY, #4956)

Part of #4427 and #4956, items X10, X11, X12 and half of X22 of fpsX's audit of the audio code (the list is on #4956).
The reference for these fixes is 25 fps.

**The sounds.** `CAEAmbienceTrackManager::UpdateAmbienceTrackAndVolume`, once a frame: a zone's ambience track (a
club, the casino, Ammu-Nation, the riots, a sand storm) fades out 0.4 dB a frame to -40 dB before it stops and fades in
1 dB a frame, and the water's ambience follows the camera by 1 dB and 0.25 of pitch a frame.
`CAERadioTrackManager::UpdateRadioVolumes`: after mission dialogue the radio comes back up by 2% of its duck a frame.
`CAEAudioHardware::RescaleChannelVolumes`: every sound is ducked under the loudest one above 0 dB, and the duck lets go
by 1.2 dB a frame (0.5 dB for smooth ducking). All once a frame, with no time step.

**Measured.** The headless i386 null-renderer port with the scene hook and a scratch test block (not committed),
frames of exactly 1000/R ms of game time; uncapped on the real clock. OpenAL Soft's output was a loopback device
rendered by game time once a frame. A sand storm's ambience (weather 19) with CJ taken out of it (the zone's no-rain
test forced) and back: the fade from its -6 dB to -40 dB, and from the restart's -34 dB to its level; CJ in a car with
the radio on and mission dialogue forced for 2 s: the radio's release from its -9 dB duck; the loudest sound's level
set to 12 dB for one frame: the ducking's release to 0 dB, plain and smooth:

| rate | PC: ambience out / in | PC: radio | PC: ducking plain / smooth | fix: ambience out / in | fix: radio | fix: ducking plain / smooth |
| --- | --- | --- | --- | --- | --- | --- |
| 25 fps | 3.32 / 1.12 s | 2.04 s | 0.44 / 0.96 s | 3.32 / 1.12 s | 2.04 s | 0.44 / 0.96 s |
| 30 fps | 2.77 / 1.13 s | 1.70 s | 0.37 / 0.80 s | 3.33 / 1.13 s | 2.00 s | 0.40 / 0.97 s |
| 60 fps | 1.38 / 0.47 s | 0.85 s | 0.18 / 0.40 s | 3.32 / 1.08 s | 2.02 s | 0.40 / 0.97 s |
| 140 fps | 0.59 / 0.20 s | 0.37 s | 0.08 / 0.17 s | 3.31 / 1.09 s | 2.01 s | 0.40 / 0.96 s |
| 300 fps | 0.28 / 0.09 s | 0.17 s | 0.04 / 0.08 s | 3.31 / 1.08 s | 2.00 s | 0.40 / 0.96 s |
| uncapped | 0.03 / 0.01 s | 0.02 s | <0.01 / 0.01 s | 3.31 / 1.08 s | 2.00 s | 0.40 / 0.96 s |

At 25 fps the fixed runs' numbers are PC's. (The 30 fps fade-in ran at the storm's growing level, so it's 1.13 s for
both.)

**The change.** Under `#if defined(GTA_FIXES)`, PC's code in the `#else`: each step is times half the time step, so
it's PC's a frame at 25 fps (2.0 of time step) and nothing changes there.
