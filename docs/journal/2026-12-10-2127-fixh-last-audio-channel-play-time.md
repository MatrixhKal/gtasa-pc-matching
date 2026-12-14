# 2026-12-10: the sound manager's last audio channel gets its play time (fixH, #4427)

**Done.** initA's note (#4427 comment 7445637244) and bugInv's low-value list.
`CAEAudioHardware::GetChannelPlayTimes` (AEAudioHardwarePC.cpp) looped to `first + num - 1`, so it never wrote the
client's last channel. Android's loop is the same. It now writes every channel.

**The callers.**
- `CAESoundManager::Service` passes `m_ChannelPosition`, a `new Int16[]` that nothing clears. The sound manager holds
  every channel but the stream's: 47 of PC's 48 with software mixing, up to 56 with hardware mixing. So its local
  channel 46 (hardware channel 47) was never written.
- That channel is used only when all the others are busy: `NextPotentialPhysicalSlot` gives the lowest free channel.
- A sound on it then read the stale entry every frame, in three places: `SetPlayTime` (so `UpdateParameters` and
  `SoundHasFinished` got it), the `== -1` test that frees the channel, and the `PlayTime == -1` test that ends the sound.
  - A stale -1: the sound manager dropped the sound after one frame, while the hardware went on playing it.
  - Anything else: the sound and the channel stayed "playing" until the priority pass pushed them out.
- `CAudioEngine::Service` passes the stream client's single channel with NULL: nothing is written either way.
- The port's null device (`audio_null.cpp`) already wrote every channel (#5347).

**Checked** in a scratch tree with the scene hook, `$FIXH_PC` switching PC's bound back on, and a per-frame log of the
sound manager's sounds, channels and a world hash.
- **The real code** (the i386 OpenAL port, OpenAL's null device, CRASH1 from fpsF's save, 134 s):
  - PC: the last channel was taken 7 times. Each time its entry read -1 (this heap's value) while the channel's own
    time was 0-32 ms, and the sound manager let go of it after one frame.
  - Fixed: it was taken 5 times, for 0.03-0.30 s each. Its entry matched the channel's time on every frame but the
    first (the time is read before PlaySound).
- **A/B of the audio decisions.** The null device, with its channels given a scratch play clock on the pause-mode clock
  (each sound 1 s, as its virtual lengths). `GTASA_SCENE_REPEATABLE`, exact 30 fps, 154 s of SWEET1, SMOKE2, CRASH1,
  CESAR1 and GUNS1.
  - Two PC runs of CRASH1 gave identical logs.
  - In every mission, PC's and the fix's logs (each sound started, ended and given a channel, plus the sound state's
    hash) are identical up to the frame the last channel was first taken: 0.1-41 s in, after 198-4118 events. They
    first differ on the next frame, in that sound's play time: 2380, the heap's, against the channel's 0.
  - After that, PC held the channel with one sound for 38-153 s. With the fix every sound on it ended with its 1 s,
    like the other channels'.
  - The world hash (every ped's and vehicle's position) stayed the same in SWEET1, SMOKE2 and GUNS1. In CRASH1 and
    CESAR1 it parted 57 and 87 s after the audio did: the audio entities draw from the shared `rand()`.
- **The Linux port** (i386, nix shell, GL ES and OpenAL) builds.
