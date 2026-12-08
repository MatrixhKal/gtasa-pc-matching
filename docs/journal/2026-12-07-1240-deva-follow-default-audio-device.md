# 2026-12-07: the sound follows a new default audio device on Windows and macOS (devA, #4427)

**Done.** A headset plugged in becomes the default output. devA checked where the game's sound goes then.

- **Linux** (PulseAudio, measured): OpenAL Soft opens the default device without `PA_STREAM_DONT_MOVE`, so the server
  moves the game's stream to each new default sink (`pactl set-default-sink` to sinkB and back: the stream followed
  both times, no gap in the mixer's reads, the radio on). It also moves it off a removed sink when another is left.
  Nothing to fix.
- **Windows** (read in OpenAL Soft 1.25.2's `alc/backends/wasapi.cpp`, the version tools/windows_libs.py fetches): the
  WASAPI backend resolves the default endpoint once at open and keeps that `IMMDevice`; `OnDefaultDeviceChanged` only
  records the new default and sends `ALC_SOFT_system_events`' event. So the game stays on the old output (a headset
  plugged in, the sound stays on the speakers) until that one goes away (#5500 then reopens on the default). PC's
  DirectSound follows the default since Windows 7 (Microsoft's "Automatic Stream Routing" page: high-level APIs move
  the stream; WASAPI clients must do it themselves, or activate through `DEVINTERFACE_AUDIO_RENDER` since 1607).
- **macOS** (read in 1.25.2's `alc/backends/coreaudio.cpp`): the same. With no name it reads the default output's
  device id and binds a HAL output unit to it (`kAudioOutputUnitProperty_CurrentDevice`); its device helper only
  raises the default-changed event. A macOS app on the default output unit follows the new default.

**Fixed** (port code, `port/linux/audio/dsound_openal.cpp`): the game's device listens for the default playback device
change (`alcEventControlSOFT`, `alcEventCallbackSOFT`, OpenAL Soft 1.24; declared in the file for older headers), and
the watcher reopens it on the new default (`alcReopenDeviceSOFT`): the sources play on, and the silent clock covers the
new output's start. On by default on Windows and macOS; `GTASA_PORT_AUDIO_FOLLOW=1` turns it on elsewhere, `0` off.

**Checked** on Linux with `GTASA_PORT_AUDIO_FOLLOW=1` (x86-64, OpenAL Soft 1.24.3 has PulseAudio's default-change
events since 1.24.2): radio in a car, `set-default-sink` to sinkB and back. Both events reopened the device on the new
default ("now on sinkB", "now on sinkA"), the stream on that sink; the first with no gap, the second with 1.9 s of
silence while the null sink started, the track running on through it (play time smooth). 30 fps, no hang. The Windows
exes build it in CI's gates; it wasn't run on Windows or under Wine.

**Decided.** Off by default where the sound server follows the default itself (Linux), because a reopen costs a
start-up gap the server's move doesn't.
