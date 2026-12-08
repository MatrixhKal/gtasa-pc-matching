# 2026-12-07: the game starts silently when there's no audio device, and plays once one appears (devA, #4427)

**Done.** With no output device at all at the start (a headless box, a sound server with no sinks: devA's private
PulseAudio with every null sink unloaded), the x86-64 port crashed before the menu: SIGSEGV in game state 7, in
`CAEFrontendAudioEntity::AddAudioEvent` from `CMenuManager::SwitchMenuOnAndOff` (FrontendIdle). `alcOpenDevice(NULL)`
fails with no sink, so `EAXDirectSoundCreate8` failed, `CAEAudioHardware::Initialise` failed and
`CAudioEngine::Initialise` returned before `m_pAudioEventVolumes` was made. WinMain doesn't read
`InitialiseCoreDataAfterRW`'s result (PC's own code, osw.cpp and osw_linux.cpp alike), so the game went on into the
menu and its first sound read the missing volumes. PC crashes the same way without DirectSound, and so do the Windows
exes on OpenAL Soft with no endpoint (d3dR saw the Windows exe refuse to start without a sound device under Wine).

**Fixed** (port code, `port/linux/audio/dsound_openal.cpp`): the game's device opens without an output. Its buffers
are made without OpenAL sources: they keep their memory, `Lock`, cursors, `Play` and `Stop` as before, and play
silently on #5500's watcher clock. EAX is given to the game as with a device (`efx.OpenLater`), so `InitialiseEAX`
keeps `m_nDA8` at 1; the reverb and each source's Room are kept. Once a second the watcher tries `alcOpenDevice(NULL)`
again; when it opens, the context is made with the same attributes, every buffer gets its source (volume, pitch, EAX
send), those that are playing play, EFX's slot is made with the kept reverb, and the silent clock runs until the
mixer starts. The movies' device (`DirectSoundCreate8`) still fails without an output, as before (the movies then
follow the monotonic clock).

**Checked** (x86-64 headless, OpenAL Soft 1.24.3, fpsF's save, put in a car with the radio): no sink at the start, one
loaded 40 s in. Before: the crash above, every time. After: the save loads, 30 fps in silence with the radio's track
running (play time 84.6 s at 40 s), then "an audio device is there: sinkA (23 buffers)" 0.3 s after the sink, sound
from the mixer within 2 s, the track in step; the main menu the same with no save. A normal start (sinks there) and
every #5500 scenario (sinks removed and back mid-radio, mid-cutscene, ambience, menu, 12 flaps) behave as with #5500.

**Next.** Windows' default device changes (WASAPI doesn't follow them): the next PR.
