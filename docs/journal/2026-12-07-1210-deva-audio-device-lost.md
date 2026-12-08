# 2026-12-07: the sound comes back when the audio device goes away and returns (devA, #4427)

**Done.** No agent had tested the ports' audio device changing under them. devA ran the x86-64 headless port with
real OpenAL Soft (1.24.3, the nix shell's) on a private PulseAudio of null sinks only (its own socket, runtime folder
and config), fpsF's save, and scripted `pactl` against that server: every sink removed for 10 to 20 s, then one loaded
back. A scratch logger (never committed) wrote every 100 ms from a thread of its own: frames and the longest frame,
CPU and the busiest thread, `ALC_CONNECTED`, the sources playing, the bytes OpenAL's mixer read from the buffers, the
stream thread's track, its play time and the streaming channel's state.

Before, in every situation (the radio in a car, SWEET1's cutscene from its first frame and 5 s in, the safehouse's
ambience, the main menu): OpenAL Soft disconnects the device and stops every source; the game runs on at 30 fps with
no hang, crash or CPU spin, but it stays silent for good, also once a sink is back (the port never reopened the
device), and the stream's play time stands still (the radio's track at 40.5-41.5 s for 45 s, the channel in
`STREAM_STATUS_STARTING`; the cutscene's track stuck 5 s in, while the cutscene ran to its end on the game's clock).

**Fixed** (port code, `port/linux/audio/dsound_openal.cpp`): `Device::Watch`, a thread of the device's, checks
`ALC_CONNECTED` every 20 ms. While the device is lost it plays every buffer silently (its callback run on a clock at its
rate and pitch, the output dropped: cursors, loops, the ends of sounds, the stream's refills and play times go on), and
`GetStatus` says a buffer played and not stopped since is playing, as DirectSound's software buffers would. Once a
second it reopens the device on the default output (`alcReopenDeviceSOFT`; `alcResetDeviceSOFT` before 1.22), plays
the buffers that are playing again, and runs the silent clock on until the new output's mixer starts
(`ALC_DEVICE_CLOCK_SOFT` moving: 1.7 s on a fresh null sink), so the radio's play time doesn't stall.

**Checked** after: in all four situations the device is reopened within a second of a sink coming back (0.1 s in
these runs), the mixer reads again 1.7 to 1.9 s later (the null sink's start), and the sound plays from where it would
have been (the radio's track 20 s on after 20 s without a sink, the cutscene's in step with the cutscene); 12 removals
and returns 1.5 and 2.5 s apart in a car, 12 reopens, nothing stuck; 30 fps throughout, frame times as without the
removal (the longest 75 ms, at the cutscene's load, as in the run before the fix), no hang report.

**Learned.** With another sink left, or the default sink changed, PulseAudio moves the stream itself (OpenAL Soft
opens the default without `PA_STREAM_DONT_MOVE`): the device is never lost, the radio plays on (before and after
alike). PC has no such case to copy: its software buffers have no lost state (`CAEAudioChannel::Lost` waits out
`DSERR_BUFFERLOST`, a lost hardware buffer). The Windows exes compile the same file, so this covers them too (WASAPI's
lost device is the same `ALC_CONNECTED`).

**Next.** No device at all at the start crashes the game, as PC does without DirectSound: the next PR.
