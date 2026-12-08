# 2026-12-05: a bicycle's bell rings out and the nitro's sound follows the throttle as fast at every frame rate (GTA_FIXES, fpsX, #4956)

Part of #4427 and #4956, from fpsX's audit of the audio and HUD code (the list is on #4956). The reference for these
fixes is 25 fps.

**The sounds.** `CAEVehicleAudioEntity::PlayHornOrSiren`: a bicycle's horn is a bell (`SND_GENRL_HORN_BIKEBELL`) that
rings once and fades out, `m_HornVolume` going down by `AE_BIKE_BELL_VOLUME_DEC` (1.5 dB) a frame.
`CAEVehicleAudioEntity::ProcessNitro`: while a car's nitro fires, its gas hiss and thrust roar follow the throttle by
at most `AE_NITRO_RATIO_MAX_INC` (0.075) up and `AE_NITRO_RATIO_MAX_DEC` (0.085) down a frame. Both once a frame, with
no time step.

**Measured.** The headless i386 null-renderer port with the scene hook and a scratch test block (not committed), frames
of exactly 1000/R ms of game time; uncapped on the real clock. CJ on a BMX with the horn pressed for 0.1 s (the time
for the bell to fall 20 dB below its -9 dB start); CJ in an Infernus with NOS fitted and firing, held on the brake,
throttle on at 3 s and off at 5 s (the time for the nitro's ratio to go from none to full and back):

| rate | PC: bell -20 dB | PC: nitro up / down | fix: bell | fix: nitro up / down |
| --- | --- | --- | --- | --- |
| 25 fps | 0.56 s | 0.48 / 0.44 s | 0.56 s | 0.48 / 0.44 s |
| 30 fps | 0.47 s | 0.40 / 0.37 s | 0.53 s | 0.50 / 0.43 s |
| 60 fps | 0.23 s | 0.20 / 0.18 s | 0.53 s | 0.48 / 0.43 s |
| 140 fps | 0.10 s | 0.09 / 0.09 s | 0.54 s | 0.49 / 0.43 s |
| 300 fps | 0.05 s | 0.04 / 0.04 s | 0.54 s | 0.48 / 0.43 s |
| uncapped | 0.01 s | <0.01 / <0.01 s | 0.54 s | 0.49 / 0.43 s |

At 25 fps the fixed runs' logs are PC's line for line.

**The change.** Under `#if defined(GTA_FIXES)`, PC's code in the `#else`: the three steps are times half the time step,
so they're PC's a frame at 25 fps (2.0 of time step) and nothing changes there.
