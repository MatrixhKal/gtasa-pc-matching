# 2026-12-05: (numK) the audio engine's, streams' and decoders' numbers named (#4452)

Twelve audio files had 3-7 counted literals each and no #4452 note: AEStaticChannel_PC.cpp, AERadioTrackManager.h,
ModelToVoice.h, AudioEngine.cpp, AEUserRadioTrackManager.cpp, AEPCTrackLoader.cpp, AEVorbisDecoder.cpp,
AEStreamThread.cpp, AEBankLoader.h and the WMA and wave decoders (after numH's #5280, which moved
MIN_STREAM_LENGTH_MS to AEStreamingDecoder.h).

## Done

- AudioEngine.cpp: AEStreamingChannel.h's `STREAM_STATUS_STARVED` and `STREAM_STATUS_STOPPED` for Service's -4 and
  -6. GetTrackPlayTime returns the streaming channel's GetPlayTime, which is a stream status when no time plays.
- AEVorbisDecoder.cpp: AEStreamingDecoder.h's `MIN_STREAM_LENGTH_MS` for Initialise's 7000, as the other decoders.
- AEUserRadioTrackManager.cpp, invented and marked `real name unknown` (Android has no user tracks):
  `NUM_USER_TRACK_FILE_TYPES` (audioFileTypes and getAudioFileTypeByName's loop) and `USER_TRACKS_MAX_FOLDER_DEPTH`
  (writeSaUtraxDat's 15).

## Decided

- Notes for what stays bare: the static channel's 16-bit samples, 24000-byte looped buffer, -100 dB and hundredths of
  a dB; the effects fader's step and the menu volumes' 64 (Frontend.h's VOLUME_MAX, not included); the user tracks'
  extension size and path room; the track loader's file name room; the 1000 ms a second of the Vorbis and wave
  decoders; the WMA decoder's stereo 16-bit format and 100 ns units; the stream thread's 5 ms and 100 ms; the wave
  header's 4-character tags; AEBankLoader.h's name and sector sizes; ModelToVoice.h's table shapes. AERadioTrackManager.h's
  existing comment on its 14s is tagged (#4452).
- `#define`s and existing names only, no new includes. Same bytes.

`tools/bare-literals.py --per-file`: AudioEngine.cpp 5 → 3, AEUserRadioTrackManager.cpp 5 → 3, AEVorbisDecoder.cpp
4 → 3; the others keep their counts (notes only).
