# 2026-12-05: (numI) the small audio files' numbers named (#4452)

Five audio files with no #4452 note yet, 7-13 counted literals each: AEAudioEnvironment.cpp, AEAudioChannel.cpp,
AudioEngineInit_overlay.cpp, AESoundManager.cpp and AEDoorAudioEntity.cpp. num1's #4970 named Audio's slot and list
sizes and num6's #5060 used eax.h's names in AEAudioHardwarePC.cpp; this extends both.

## Done

- AEAudioEnvironment.h, invented (Android has the literals): `AE_SPEED_OF_SOUND` (340 m/s) and `AE_MAX_DOPPLER_SPEED`
  (35 m/s) for GetDopplerRelativeFrequency, `AE_PATH_LOSS_MAX_DISTANCE` (128 m) and `AE_PATH_LOSS_STEPS_PER_METRE` (10)
  for GetDistanceAttenuation's table. GetReverbEnvironmentAndDepth's interior zone 14 is audiozones.h's `AZ_ROOM`.
- AEAudioChannel.cpp: the EAX 4.0 SDK's own names, as AEAudioHardwarePC.cpp has them: `EAXREVERB_ENVIRONMENT` (2),
  `EAXREVERB_ROOM` (5), `EAXSOURCE_ROOM` (7), `EAXSOURCE_MINROOM` (-10000) and `EAXSOURCE_DEFAULTROOM` (0), and the
  properties' sizes as `sizeof`.
- AESoundManager.cpp: the PlaySound flags as AEAudioHardware.h's `AE_CHANNEL_*` (each getter's 0 or 1 times its bit),
  with `AE_CHANNEL_FORCED_FRONT` (0x100) added to the block, which already listed it as GetForcedFront's.
- AEDoorAudioEntity.h, invented (Android has the literals): `GARAGE_DOOR_CLANK_GAP_MS` (300),
  `GARAGE_DOOR_MAX_MOVE_MS` (10000), `ENTRY_EXIT_DOOR_SOUND_GAP_MS` (4000), `GARAGE_DOOR_CLANK_FREQUENCY` (0.79f);
  PlayDoorSound's flags as AESoundManager.h's `SOUND_REQUEST_UPDATES` and `SOUND_FRONT_END`.
- Each file got the note saying what stays bare and why.

## Decided

- Left bare: the doppler's 1000.0 ms a second; the path loss table's dB values and the reverb map's depths (-12, -20,
  -30, -100); the 60 dB fade step, the dB to hundredths of a dB `* 100`s and Lost's 10 ms wait; the sound manager's
  more-than-10-channels test, the log lookup's 1.2 steps (the `49 - i` num1 kept), the speech contexts' 3-7 s and the
  loading tracks' pick; the start percentage's 100.0f and the GTA_FIXES Doppler clock's numbers; the door sounds'
  roll-off and frequencies.
- audiozones.cpp is left for later: its array sizes are declared in audiozones.h, which numH's claim has.
- `#define`s and existing names only, no new includes. Same bytes.

`tools/bare-literals.py --per-file`: AEAudioEnvironment.cpp 13 → 3, AEAudioChannel.cpp 10 → 4,
AudioEngineInit_overlay.cpp 9 → 9 (note only), AESoundManager.cpp 9 → 2, AEDoorAudioEntity.cpp 8 → 0.
