# 2026-12-05: the rain's sound fades and the wind gusts at the same speed at every frame rate (GTA_FIXES, fpsX, #4956)

Part of #4427 and #4956, from fpsX's audit of the audio and HUD code (the list is on #4956). The reference for these
fixes is 25 fps.

**The sounds.** `CAEWeatherAudioEntity::Service` (once a frame from `CWeather::Update`) moves the rain sound's volume
`m_sfRainVolume` towards the rain's by 0.5 dB a frame: going under cover, into a tunnel or an interior, or out again,
it fades. `CAEWeatherAudioEntity::UpdateParameters` runs once a frame for each of the two wind sounds; each draws a 7%
chance (`AE_SWITCH_PROBABILITY`) of the gust (`sbWindOffset`) toggling, and moves the sound's volume by 0.6 dB and the
shared pitch by 0.1 towards it. All once a frame, with no time step.

**Measured.** The headless i386 null-renderer port with the scene hook and a scratch test block (not committed), frames
of exactly 1000/R ms of game time; uncapped on the real clock. CJ in weather 8 (rain and wind) at LS airport; from 10 to
16 s the measuring tree treats him as under cover (as `CCullZones::PlayerNoRain`). Rain: the time from -13 dB to off,
and back to its level; wind: gust toggles a second (2-30 s) and the wind sound's volume:

| rate | PC: rain out / in | PC: gusts a second | fix: rain out / in | fix: gusts a second |
| --- | --- | --- | --- | --- |
| 25 fps | 2.96 / 2.92 s | 3.4 | 2.96 / 2.92 s | 3.2 |
| 30 fps | 2.47 / 2.43 s | 4.1 | 2.97 / 2.90 s | 3.9 |
| 60 fps | 1.23 / 1.22 s | 8.9 | 2.95 / 2.92 s | 3.4 |
| 140 fps | 0.53 / 0.53 s | 20.8 | 2.96 / 2.91 s | 3.6 |
| 300 fps | 0.25 / 0.25 s | 41.8 | 2.95 / 2.91 s | 3.5 |
| uncapped | 0.04 / 0.04 s | 261 | 2.95 / 2.91 s | 3.3 |

The wind's volume swing stayed at a standard deviation of about 4 dB (3.3-4.6) at every rate in both builds: what
changes is how fast it toggles, a slow swell at 25 fps against a 40 Hz warble at 300. The audio's random draws aren't
the same from run to run (two PC runs at 25 fps differ), so the 25 fps gust rates differ by run; the rain's columns are
the same line for line.

**The change.** Under `#if defined(GTA_FIXES)`: the rain's step is `AE_RAIN_VOLUME_STEP_PER_TIME_STEP` (0.25) times the
time step; the gust is drawn only in a frame that starts a new `AE_WIND_FRAME_MS` (40) of the game clock (as #5206's
SWAT chance), and the wind's volume and pitch steps are times half the time step. At 25 fps nothing changes.

**Left.** The same file's other steps a frame (the wind and city noise fading as CJ leaves the main map, the city noise's
±0.3 dB, a passing car's boost residue) are X20 on fpsX's list.
