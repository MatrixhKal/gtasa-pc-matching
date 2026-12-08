# 2026-12-05: (numH) the audio zones', smooth fades', audio utility's and QuickTime decoder's numbers named (#4452)

audiozones.h, AESmoothFadeThread.cpp, AEAudioUtility.cpp and AudioFileQT.cpp, with no #4452 note yet.

## Done

- audiozones.h, invented: `AUDIO_ZONE_NAME_LENGTH` (8), `AUDIO_BOX_COORD_SCALE` (8.0f: CAudioBox keeps its corners as
  Int16 eighths of a unit; the six getters and two setters), `NUM_AUDIO_SPHERES` (3), `NUM_AUDIO_BOXES` (158) and
  `NUM_ACTIVE_AUDIO_ZONES` (10) for CAudioZones' arrays. audiozones.cpp (numI's claim) can use them for its
  definitions and limits.
- AESmoothFadeThread.h, invented (PC only): `SMOOTH_FADE_HARDWARE_TIME` (20), `SMOOTH_FADE_DOWN_TIME` (30) and
  `SMOOTH_FADE_UP_TIME` (28), RequestFade's times for a duration of -1 (down) or -2 (up).
- AEAudioUtility.h, invented: `AE_SCRIPT_SOUND_EVENTS_START` (2000) and `AE_SCRIPT_SOUND_EVENTS_PER_BANK` (200),
  GetBankAndSoundFromScriptSlotAudioEvent's single sounds. The `/ 200.0f` is `/ (float)AE_SCRIPT_SOUND_EVENTS_PER_BANK`,
  the same constant.
- `MIN_STREAM_LENGTH_MS` (7000, Android's AEWaveDecoder.h name) moves from AEWaveDecoder.cpp to AEStreamingDecoder.h:
  the WMA and QuickTime decoders refuse shorter tracks too, and now say so by name.

## Decided

- Left bare, each file's note says so: AEAudioUtility.cpp's 1800 (ScriptAudioEvents.h's `SOUND_BANK_VIDEO_POKER`)
  and 4 (AEScriptAudioEntity.h's `NUM_MISSION_AUDIO_SLOTS`), whose names would need new includes; AudioLog10's floor;
  the bytes-a-millisecond scale; the clock's 1000 ms; AESmoothFadeThread.cpp's DirectSound hundredths of a dB and dB
  conversions; AudioFileQT.cpp's output format, source buffer size, Str255 name and the description's padding.
- `#define`s and existing names only, no new includes. Same bytes.

`tools/bare-literals.py --per-file`: audiozones.h 17 → 0, AESmoothFadeThread.cpp 15 → 11, AEAudioUtility.cpp 15 → 10,
AudioFileQT.cpp 14 → 13, AEWMADecoder.cpp 5 → 4.
