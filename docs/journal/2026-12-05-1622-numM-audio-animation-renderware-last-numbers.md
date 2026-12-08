# 2026-12-05: (numM) the last audio, animation and RenderWare files' numbers named (#4452)

numL's closing summary left the files with ONE counted literal and no #4452 note. This part takes the animation,
audio, effects and RenderWare ones (25 files).

## Done

- AnimManager.h: `aStdAnimDescs` is `ANIM_STD_NUM` long (AnimManagerData.h, which it includes).
- AEVehicleAudioEntity.h: `m_EngineSounds` is `AE_SOUND_ENGINE_MAX` long, its own enum of the indices.
- AEUserRadioTrackManager.h: GetScanResult's 2 and 3 are `USER_TRACKS_SCAN_DONE` and `USER_TRACKS_SCAN_FAILED`.
- AEStreamTransformer.h/.cpp: the 16-byte key is `AE_STREAM_KEY_SIZE` (real name unknown), with the offset's `& 0xf`
  as `& (AE_STREAM_KEY_SIZE - 1)`.
- p2resort.c: the minimum search's `i = 4` is `RXRADIXSORTMINPARTITION - 1`: partitions shorter than 5 are left
  unsorted, so the smallest key is among the first five.

## Decided

- One-line notes: CutsceneMgr.cpp's -1000.0f (ANIM_INSTANT_BLEND_DELTA, not included there), CutsceneMgr.h's three
  CUTS_ATTACH_* columns, AECutsceneTrackManager.h's 14 beat tracks, AEDataStream.cpp's 0xbad from Release, and
  AEWaterCannonAudioEntity.cpp's second splash (an octave down, 6 dB quieter).
- Already explained by a comment: AnimManagerData_overlay.cpp, AEAudioChannel.h, AEAudioHardware.h, AEWMADecoder.h,
  fxSystem.h (the type's name, FxName32_t), and the RenderWare free list sizes and stream sizes (bsplit.c, rpuvanim.c,
  baimras.c, baraster.c, bastream.c, batkreg.c, rwgrp.c, balight.c).
- Obvious arithmetic: resmem.c's `pad[3]`, which takes the block header to 32 bytes.
- `#define`s and existing names only, no new includes. Same bytes.
