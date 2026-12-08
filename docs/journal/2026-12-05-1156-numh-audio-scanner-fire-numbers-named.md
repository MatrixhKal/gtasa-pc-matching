# 2026-12-05: (numH) the police scanner's, fire's and explosion's audio numbers named (#4452)

AEPoliceScannerAudioEntity.cpp, AEFireAudioEntity.cpp and AEExplosionAudioEntity.cpp, with no #4452 note yet. The
#4956 GTA_FIXES blocks in them (the scanner's fade, the fire's AE_FIRE_SOUND_STEP, the explosion's decay, the scanner's
"????" zone) are untouched.

## Done

- AEPoliceScannerAudioEntity.h, invented: `AE_PS_NUM_SLOTS` (5), a report's slots, each played from a scanner bank
  slot of its own: the static slot lists, the local crime and last seen lists and every loop over them.
- AEPoliceScannerAudioEntity.cpp, invented, next to their users: `AE_PS_LAST_SEEN_SLOT`, `AE_PS_IN_A_SLOT`,
  `AE_PS_COLOUR_SLOT` and `AE_PS_VEHICLE_SLOT` (0, 1, 3 and 4: the "suspect last seen" report's slots; 2 is never
  used), beside the existing crime report slots' enum; `AE_PS_NUM_CRIME_INSTRUCTIONS` (3), `AE_PS_NUM_CRIME_AREAS` (194)
  and `AE_PS_NUM_COLOURS` (127) for the tables' sizes, the random pick, the zone search and the colour test.
- AESoundManager.h's `SOUND_*` environment flags for CAESound::Initialise's flags: `SOUND_REQUEST_UPDATES` for the 4s,
  and the explosion's distant layers' 0x1405 as `SOUND_FRONT_END | SOUND_REQUEST_UPDATES | SOUND_ROLLED_OFF |
  SOUND_FORCED_FRONT`.
- AEFireAudioEntity.h, invented: `AE_FIRE_NUM_FREQUENCY_VARIATIONS` (5) and `AE_FIRE_EVENT_IGNITION_RISE`/`_FADE`,
  `AE_FIRE_EVENT_WATER`/`_WATER_NOISE` (1 to 4: what each fire sound does, as its audio event, which UpdateParameters
  reads). AEExplosionAudioEntity.h, invented: `AE_EXPLOSION_NUM_FREQUENCY_VARIATIONS` (3).

## Decided

- Left bare, each file's note says so (Android has them as literals): the scanner's zone quarters (0.25f), the zones'
  8-character labels and the two players; the volumes in dB, roll-offs, pitches and 0.06 frequency variances; the
  explosion's 1.18921f pitch, which is three semitones near enough but a different float from
  AEBasicDefinitions.h's `AE_SEMITONES_UP_3` (0x3f983809 against 0x3f9837f0), so the name can't stand for it.
- `#define`s and existing names only, no new includes. Same bytes.

`tools/bare-literals.py --per-file`: AEPoliceScannerAudioEntity.cpp 26 → 2, AEFireAudioEntity.cpp 21 → 12,
AEExplosionAudioEntity.cpp 18 → 12.
