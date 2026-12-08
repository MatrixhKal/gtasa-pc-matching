# 2026-12-05: the jetpack, swim wake, shirt flap and gym and roulette sounds move as fast at every frame rate (GTA_FIXES, fpsY, #4956)

Part of #4427 and #4956, items X17, X18 and X19 of fpsX's audit of the audio code (the list is on #4956). The
reference for these fixes is 25 fps.

**The sounds.** `CAEPedAudioEntity::UpdateJetPack`, once a frame from `CTaskSimpleJetPack`: the jetpack's roar follows
the thrust by 0.3 dB and 0.031 of pitch a frame, its thrust by 15 / 5 dB and its gas by 6 / 7.1 dB.
`CAEPedAudioEntity::UpdateParameters`: the swim wake comes up and dies away by 0.6 dB a frame.
`CAEPedAudioEntity::Service`: the shirt flap of a fall, a skydive or a fast bike follows its level by 5 / 2 dB a frame.
`CAEScriptAudioEntity::UpdateParameters`, which runs for a mission sound once a frame for each of the four mission
slots it isn't in: the roulette wheel's spin-down by 0.1 dB and 0.001 of pitch, the gym bike's and treadmill's loop in
and out by 0.1 dB. No time step anywhere.

**Measured.** The headless i386 null-renderer port with the scene hook and a scratch test block (not committed),
frames of exactly 1000/R ms of game time; uncapped on the real clock. OpenAL Soft's output was a loopback device
rendered by game time once a frame. CJ's jetpack with full thrust for 4 s: the roar spooling up (2 to 11 dB) and down;
a swim stroke's wake every frame for 4 s: its rise from -46 to -26 dB, and its end after the strokes; the gym bike's
loop (its bank loaded as `LOAD_MISSION_AUDIO` does) started and stopped after 6 s: its rise from -34 to -16 dB and its
end after the stop; a roulette spin: its end after the spin-down starts:

| rate | PC: jet up / down | PC: wake up / end | PC: gym up / end | PC: roulette | fix: jet up / down | fix: wake up / end | fix: gym up / end | fix: roulette |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 25 fps | 1.20 / 1.20 s | 1.36 / 1.48 s | 1.80 / 1.84 s | 3.86 s | 1.20 / 1.20 s | 1.36 / 1.48 s | 1.80 / 1.84 s | 3.86 s |
| 30 fps | 1.00 / 1.00 s | 1.13 / 1.27 s | 1.50 / 1.53 s | 3.23 s | 1.20 / 1.20 s | 1.33 / 1.47 s | 1.80 / 1.83 s | 3.87 s |
| 60 fps | 0.50 / 0.50 s | 0.57 / 0.68 s | 0.75 / 0.77 s | 1.62 s | 1.20 / 1.20 s | 1.33 / 1.45 s | 1.82 / 1.82 s | 3.83 s |
| 140 fps | 0.21 / 0.21 s | 0.24 / 0.35 s | 0.32 / 0.33 s | 0.69 s | 1.20 / 1.20 s | 1.34 / 1.44 s | 1.81 / 1.81 s | 3.81 s |
| 300 fps | 0.10 / 0.10 s | 0.11 / 0.22 s | 0.15 / 0.15 s | 0.32 s | 1.20 / 1.20 s | 1.34 / 1.44 s | 1.80 / 1.80 s | 3.81 s |
| uncapped | 0.01 / 0.01 s | 0.01 / 0.11 s | 0.01 / 0.01 s | 0.03 s | 1.20 / 1.20 s | 1.33 / 1.43 s | 1.80 / 1.80 s | 3.80 s |

At 25 fps the fixed runs' numbers are PC's. (The wake's end includes the 0.1 s it waits after the last stroke.) The
shirt flap wasn't measured; its steps change the same way.

**The change.** Under `#if defined(GTA_FIXES)`, PC's code in the `#else`: each step is times half the time step, so
it's PC's a frame at 25 fps (2.0 of time step) and nothing changes there.
