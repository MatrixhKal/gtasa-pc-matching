# 2026-12-05: the null audio device reports every channel idle (port, initA, #4427)

A fix of our port's code, found by a fill-byte differential of the Linux port (#4427, initA). Only
port/linux/stubs/audio_null.cpp changes; nothing under src/.

**Found.** The headless null-renderer build with the null audio device (`GTASA_PORT_AUDIO=null`), made deterministic in a
scratch tree, ran the same scene twice with fresh heap memory filled with 0 and then 255. The runs parted 7 s into
fpsF's save on foot: with 255 the weather's wind sound (`CAEWeatherAudioEntity::UpdateParameters`) drew a random number
that it didn't with 0, and from there the rand sequence, the traffic and the peds went apart.

**Cause.** The stub's `CAEAudioHardware::GetChannelPlayTimes` wrote -1 ("stopped") into the first entry only. The
sound manager passes `m_ChannelPosition`, a `new Int16[]` of its 48 channels that nothing clears, and reads every entry
(`CAESoundManager::Service`): each sound on channels 1-47 took the heap's old contents as its play time, and was
dropped, kept or updated by that value.

**Fix.** The stub writes -1 into each of the client's channels (`m_ClientChannelAllocationList[ClientHandle]`). With it,
the 0 and 255 runs stayed the same on foot (5,074 frames).

PC's own `GetChannelPlayTimes` (AEAudioHardwarePC.cpp, the OpenAL build's) writes all but the last channel (its loop
stops at `firstChannel + numChannels - 1`; Android's has the same loop), so the sound manager's last entry is never
written there either. That's PC's bug, noted on #4427; it changed nothing in these runs.
