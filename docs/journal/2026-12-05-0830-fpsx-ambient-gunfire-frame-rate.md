# 2026-12-05: LA's distant gunfire and SF's fog horn come as often at every frame rate (GTA_FIXES, fpsX, #4956)

Part of #4427 and #4956, from fpsX's audit of the audio and HUD code (the list is on #4956). The reference for these
fixes is 25 fps.

**The sounds.** `CAEGlobalWeaponAudioEntity::ServiceAmbientGunFire` runs once a frame from `CAudioEngine::Service`.
Idle (its state 0), it starts a burst of distant gunfire somewhere 40-80 m from the camera in LA, or SF's fog horn in
thick fog within 2 km of it, only on a frame that's a multiple of 1024 (`EVERY_N_FRAMES(1024)`). The burst and the horns
then run on millisecond timers and the state goes back to 0. So the gap between them is 1024 frames: 41 s at 25 fps,
7.3 s at 140, 3.4 s at 300.

**Measured.** The headless i386 null-renderer port with the scene hook and a scratch test block (not committed), frames
of exactly 1000/R ms of game time; uncapped on the real clock. CJ standing at LS airport for 246 s of game time,
counting the bursts started (state 0 to 1):

| rate | PC | fix |
| --- | --- | --- |
| 25 fps | 6 | 6 |
| 30 fps | 7 | 6 |
| 60 fps | 14 | 6 |
| 140 fps | 31 | 6 |
| 300 fps | 45 | 6 |
| uncapped | 61 | 6 |

At 300 fps and above the count is held down only by the bursts' own length (up to 14 shots 90-450 ms apart): the
gunfire is nearly continuous. The fog horn wasn't measured (it needs SF's fog); it waits on the same test.

**The change.** Under `#if defined(GTA_FIXES)` the test is `AE_AMBIENT_SOUND_DUE()`: a frame that starts a new
`AE_AMBIENT_SOUND_INTERVAL_MS` (40960, 1024 frames of 40 ms) of the game clock; the `#else` defines it as PC's
`EVERY_N_FRAMES(1024)`. At 25 fps the gap is PC's (its phase follows the clock instead of the frame count).
