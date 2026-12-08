# 2026-12-05: (numL) the last task, audio and animation files' numbers named (#4452)

The final sweep of #4452, third part: TaskCollisionResponse.h, TaskCar.h, taskallocator.cpp, cover.cpp,
AETwinLoopSoundManager.cpp, AESoundManager.h, AEPedSpeechAudioEntity.h, AECutsceneTrackManager.cpp,
AnimBlendSequence.cpp and AnimBlendNode.cpp had 2-3 counted literals each and no #4452 note.

## Done

- AESoundManager.h: the virtual channels' lengths and loop starts are `MAX_VIRTUAL_SOUNDS` long, as Android's header
  has them.
- AECutsceneTrackManager.cpp: the cutscene stream's channel flags 0x27 are AEAudioHardware.h's
  `AE_CHANNEL_FRONT_END | AE_CHANNEL_UNCOMPRESSABLE | AE_CHANNEL_UNDUCKABLE | AE_CHANNEL_STREAM`, as
  AERadioTrackManager.cpp writes its own. AEAmbienceTrackManager.cpp's 0x21, which its note didn't cover, is
  `AE_CHANNEL_FRONT_END | AE_CHANNEL_STREAM` the same way.

## Decided

- Notes for the rest: TaskCollisionResponse.h's 4-bit directions, TaskCar.h's cruise speed (40.0f),
  taskallocator.cpp's stand still that never runs out (script.h's `SCRIPT_STAND_STILL_FOREVER`, which isn't
  included there) and its blend delta 8, cover.cpp's byte wrap-around at 255 and far-away search start,
  AETwinLoopSoundManager.cpp's random start percentages, AEPedSpeechAudioEntity.h's five unread sound pointers,
  AECutsceneTrackManager.cpp's 14 beat tracks and -3 dB.
- No note for the obvious arithmetic: AnimBlendSequence.cpp's and AnimBlendNode.cpp's quaternion w as v[3].
- `#define`s and existing names only, no new includes. Same bytes.

`tools/bare-literals.py --per-file`: AESoundManager.h 2 → 0, AECutsceneTrackManager.cpp 2 → 1 (its 14 counts as a
data table), AEAmbienceTrackManager.cpp 37 → 36; the others keep their counts (notes only).
