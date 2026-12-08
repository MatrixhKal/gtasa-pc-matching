# 2026-12-07: the ports pan 3D sounds among surround speakers (surA, #4427)

Part of #4427: the ports' sound on multichannel outputs and headphones, which nobody had checked. The ports' sound is
OpenAL Soft behind PC's DirectSound units (`port/linux/audio/dsound_openal.cpp`, also in both Windows exes).

**Done.** Read the port's OpenAL setup: the context asked for 48000 Hz, `ALC_HRTF_SOFT` false and
`ALC_STEREO_BASIC_SOFT`. Every source is listener-relative at the origin on direct channels. The port pans the 3D
buffers itself with DirectSound's measured stereo law (`PanGains`, #4771), and OpenAL Soft pans nothing. Then measured,
with OpenAL Soft 1.24.3 from the nix shell, on a private PulseAudio 17 with null sinks only (stereo, quad, 5.1 with
rear and with side channels, 7.1, mono, and a stereo sink with `device.form_factor=headphones`):
- a probe that makes the port's context and one without its attributes, reading back `ALC_OUTPUT_MODE_SOFT` and
  `ALC_HRTF_STATUS_SOFT`;
- `port/linux/tools/dslevels.cpp` on the port's `dsound_openal.cpp`, with each sink made the default sink and its
  monitor recorded with `parec` in the sink's own channel map, giving per-speaker levels for its 29 cases (ahead,
  left, right, behind, above, and the azimuths, elevations and distances between them);
- the headless x86-64 game on the 5.1, 7.1 and stereo sinks (the sink input's channel count and per-speaker levels).

**Learned.**
- **Surround: everything was in front.** The port's context is always stereo, whatever the device. OpenAL Soft
  takes an application's `ALC_OUTPUT_MODE_SOFT` over the sink's channel map and its own `channels` setting.
  PulseAudio copies that stereo to every speaker: on 5.1, a sound behind is -7.8 dB in all five speakers, the same as
  one ahead. OpenAL Soft's WASAPI and CoreAudio backends write it into the front pair of a wider output (read in the
  1.24.3 source). On PC, `DS3DALG_DEFAULT`, the algorithm of the game's software 3D buffers, "pans the sound among the
  available directional speakers" when Windows' speaker setup is a surround one (Microsoft's DSBUFFERDESC page), and
  is plain left/right panning on stereo speakers. So on surround speakers the ports lost front and back.
- **HRTF is off, as on PC, and stays off.** OpenAL Soft would turn HRTF on by itself for headphones (`DirectEar`:
  PulseAudio's `analog-output-headphones` port, PipeWire's and WASAPI's headphone form factor, CoreAudio's headphone
  port; emulated with `stereo-mode = headphones`). It would also turn it on for `stereo-encoding = hrtf` in alsoft.conf.
  A context without the port's attributes then gets `stereo-hrtf` with HRTF on. The port's context gets `stereo-basic`
  with HRTF off in both cases. The headphone sink plays exactly what the stereo sink plays.
- **No silent or swapped channel.** The LFE gets nothing, before and after. On 5.1 before, PulseAudio's upmix put a
  sound at the side into the centre at -10.8 dB. A mono sink gets PulseAudio's average of the two channels, in phase:
  a sound at 90° is at -10.8 dB, nothing cancels.
- The stereo output is win1's Windows law to 0.1 dB in all 29 cases, before and after.

**Decided.** Plain port code in `dsound_openal.cpp`. `Device::Open` makes a context in `ALC_ANY_SOFT` mode first,
which gives OpenAL Soft's layout for the device. If that's quad, 5.1, 6.1 or 7.1, the real context keeps it;
otherwise it's basic stereo as before. A mono buffer is spread into the layout's channels
(`AL_FORMAT_51CHN32`... on direct channels, `AL_REMIX_UNMATCHED_SOFT` for a device reopened on fewer speakers).
- A 2D buffer, and the stereo streams, go to the front pair, as DirectSound plays them.
- A 3D buffer goes through `SurroundGains`. That's the stereo law (`PanGains`) between the two speakers either side
  of the sound, at the usual ITU angles. On a stereo pair at ±90° it is `PanGains` (within 0.004 dB at 200,000
  random positions). The power stays at -4.8 dB. What the law takes off the pan above, below and within 2.5 m is
  shared by every directional speaker, as the stereo law gives it to both channels.
- DirectSound's own surround law couldn't be measured here (no Windows), so this is the measured stereo law carried
  over, and said so at the code.
- `GetSpeakerConfig` reports the layout (PC stores it, unused).
- `GTASA_PORT_SURROUND=0`, or OpenAL Soft's `channels = stereo`, keeps stereo.
- HRTF stays off with no opt-in. The port's sounds reach OpenAL Soft already panned, on direct channels, which HRTF
  doesn't place, so an opt-in would only make the reverb binaural.

**Next.** `dslevels.exe` on a Windows machine with 5.1 speakers set up would give
DirectSound's own surround law, which `SurroundGains` could then be fitted to, as `PanGains` was for stereo (#4771).
