# 2026-12-05: aircraft engines' sound changes pitch and fades at the same speed at every frame rate (GTA_FIXES, fpsX, #4956)

Part of #4427 and #4956, from fpsX's audit of the audio and HUD code (the list is on #4956). The reference for these
fixes is 25 fps.

**The sound.** Every aircraft engine function in `CAEVehicleAudioEntity` (`ProcessPlayerJet`, `ProcessPlayerProp`,
`ProcessPlayerHeli`, their dummy, AI, sea plane and RC versions, and `ProcessGenericJet`) works out the engine's pitch
for this frame (throttle +10%, brake -5%, the climb, roll or tilt, the rotor's or engine's speed) and moves
`m_CurrentRotorFrequency` towards it by at most 0.0053333323 (a heli whose rotor is still under 63% of its speed: 0.03).
`ProcessGenericJet` (the Hydra, the other jets) also takes the thrust roar's volume `m_CurrentDummyEngineVolume` down by
1 dB once the throttle is let go. All of these are once a frame, with no time step.

**Measured.** The headless i386 null-renderer port with the scene hook and a scratch test block (not committed), frames
of exactly 1000/R ms of game time; uncapped on the real clock (about 3,000-6,000 fps here). CJ in a Maverick and a
Hydra on LS airport's runway, engine on; throttle and brake by the pad from the test. The time for the pitch to cover
90% of its change, and for the Hydra's thrust to fall 20 dB:

| rate | PC: Maverick throttle on / off | PC: brake on / off | PC: Hydra throttle on / off | PC: Hydra thrust -20 dB | fix: Maverick | fix: Hydra | fix: thrust |
| --- | --- | --- | --- | --- | --- | --- | --- |
| 25 fps | 0.68 / 0.68 s | 0.36 / 0.38 s | 0.72 / 0.72 s | 0.80 s | 0.68 / 0.68, 0.36 / 0.38 s | 0.72 / 0.72 s | 0.80 s |
| 30 fps | 0.57 / 0.57 s | 0.30 / 0.30 s | 0.60 / 0.60 s | 0.67 s | 0.70 / 0.70, 0.37 / 0.37 s | 0.73 / 0.70 s | 0.80 s |
| 60 fps | 0.30 / 0.30 s | 0.17 / 0.17 s | 0.30 / 0.30 s | 0.33 s | 0.70 / 0.70, 0.37 / 0.37 s | 0.73 / 0.70 s | 0.80 s |
| 140 fps | 0.12 / 0.14 s | 0.08 / 0.08 s | 0.14 / 0.14 s | 0.14 s | 0.68 / 0.69, 0.36 / 0.36 s | 0.72 / 0.70 s | 0.81 s |
| 300 fps | 0.06 / 0.06 s | 0.04 / 0.04 s | 0.06 / 0.06 s | 0.08 s | 0.68 / 0.68, 0.34 / 0.34 s | 0.72 / 0.70 s | 0.80 s |
| uncapped | 0.03 / 0.01 s | 0.01 / 0.01 s | 0.01 / 0.01 s | 0.01 s | 0.68 / 0.68, 0.34 / 0.34 s | 0.72 / 0.69 s | 0.81 s |

At 25 fps the fixed runs' logs are the same as PC's, line for line.

**The change.** Under `#if defined(GTA_FIXES)` the three steps are macros worked out a time step:
`AE_AIRCRAFT_FREQ_STEP` 0.0026666662 (half of 0.0053333323, exactly), `AE_HELI_SPIN_UP_FREQ_STEP` 0.015 and
`AE_JET_THRUST_VOLUME_DEC` 0.5, each times the time step. The `#else` defines them as PC's 0.0053333323f, 0.03 and 1.0,
so the matching build's code is the same tokens. At 25 fps (2.0 of time step) nothing changes.
