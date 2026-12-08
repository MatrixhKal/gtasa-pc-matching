# 2026-12-05: gunshot tails, weapon loops, fire and explosion sounds fade as fast at every frame rate (GTA_FIXES, fpsY, #4956)

Part of #4427 and #4956, items X13, X14, X15 and X16 of fpsX's audit of the audio code (the list is on #4956). The
reference for these fixes is 25 fps.

**The sounds.** `CAEWeaponAudioEntity::UpdateParameters`, once a frame for each weapon sound: a gunshot's tail indoors
fades 1 dB a frame and a shot's layers above 0 dB 2.5 dB a frame, the flamethrower's roar comes up 2 dB a frame, the
minigun's spin-down tail fades 1.5 dB, the chainsaw's pitch drops 0.15 into a cut and comes back 0.03, and the
extinguisher's pitch rises 0.01, all a frame. `CAEFireAudioEntity::UpdateParameters`: a fire's ignition whoosh comes
up 2 dB a frame, then fades 0.75 dB a frame to its end, and the hiss of a fire put out fades 1 dB a frame.
`CAEExplosionAudioEntity::UpdateParameters`: an explosion's layers start above 0 dB and come down to it 1 dB a frame.
No time step anywhere.

**Measured.** The headless i386 null-renderer port with the scene hook and a scratch test block (not committed),
frames of exactly 1000/R ms of game time; uncapped on the real clock. OpenAL Soft's output was a loopback device
rendered by game time once a frame. CJ in an interior's area (`CGame::currArea` 1) firing a pistol once: the tail 20 dB
down; firing a flamethrower: its roar from -20 to 0 dB; a minigun fired for 3 s: its tail's end after the trigger;
an extinguisher: its pitch from 0.79 to 0.85; a fire started 6 m away: the whoosh from start to end; a grenade's
explosion 12 m away: the time its loudest layer stays above 0 dB:

| rate | PC: tail | PC: flame | PC: minigun | PC: ext. | PC: fire | PC: boom | fix: tail | fix: flame | fix: minigun | fix: ext. | fix: fire | fix: boom |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 25 fps | 0.80 s | 0.40 s | 0.96 s | 0.24 s | 1.16 s | 0.84 s | 0.80 s | 0.40 s | 0.96 s | 0.24 s | 1.16 s | 0.84 s |
| 30 fps | 0.67 s | 0.33 s | 0.87 s | 0.20 s | 0.97 s | 0.70 s | 0.80 s | 0.40 s | 1.00 s | 0.23 s | 1.20 s | 0.83 s |
| 60 fps | 0.33 s | 0.17 s | 0.58 s | 0.10 s | 0.48 s | 0.35 s | 0.82 s | 0.40 s | 0.97 s | 0.23 s | 1.10 s | 0.83 s |
| 140 fps | 0.14 s | 0.07 s | 0.42 s | 0.04 s | 0.21 s | 0.15 s | 0.80 s | 0.41 s | 0.95 s | 0.23 s | 1.06 s | 0.81 s |
| 300 fps | 0.07 s | 0.03 s | 0.36 s | 0.02 s | 0.10 s | 0.07 s | 0.80 s | 0.40 s | 0.94 s | 0.23 s | 1.05 s | 0.80 s |
| uncapped | 0.02 s | <0.01 s | 0.31 s | <0.01 s | 0.01 s | 0.01 s | 0.80 s | 0.40 s | 0.94 s | 0.23 s | 1.04 s | 0.80 s |

At 25 fps the fixed runs' numbers are PC's (the explosion's, 0.84 to 0.92 s run to run, as PC's own).

**The change.** Under `#if defined(GTA_FIXES)`, PC's code in the `#else`: each step is times half the time step, so
it's PC's a frame at 25 fps (2.0 of time step) and nothing changes there.
