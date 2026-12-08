# 2026-12-07: a damaged replay.rep no longer hangs the game or overruns the replay buffers (repA, #4427)

Part of #4427: the instant replay on the 64-bit builds, repA. The run matrix and the other causes are in repA's results
comment on #4427.

**Done.** `replay.rep` files written by the i386, x86-64 and aarch64 ports were loaded in each of the others
(`PlayReplayFromHD`). They played back position for position the same at every frame on every build. Then damaged
copies of an i386 file were loaded on the i386 and x86-64 ASan builds. These were cut after the header, cut in the
third buffer, padded to 9 and 12 buffers, and made of random bytes after the header or after the first buffer.

**Learned.** `PlayReplayFromHD` reads 100,000-byte buffers for as long as `CFileMgr::Read` returns any bytes, with no
limit. It marks every buffer full, then marks the last one read, whole or not, as the one being recorded. Its walks
(`StreamAllNecessaryCarsAndPeds`, `NumberFramesAvailableToPlay`, the playback) step by `FindSizeOfPacket`, which is 0
for a byte that isn't a packet type.

| file (both builds alike) | main | this change |
|---|---|---|
| whole, from any build | plays | plays, the same frames |
| header only (a save cut short) | writes `aBufferStates[-1]` (ASan global-buffer-overflow), then hangs in `TriggerPlayback`'s search for a buffer in use | nothing plays; the game goes on |
| cut in its third buffer | plays 166 frames: the cut buffer's bytes after the cut are what it held before (zeros in a fresh game) | plays the 134 frames of its 2 whole buffers |
| 9 or 12 buffers | reads past `Buffers` over the replay's other globals (ASan), then hangs | plays the first 8 buffers (457 frames) |
| random bytes after the header | hangs in `PlayReplayFromHD` (a 0-byte step) | nothing plays |
| a whole buffer, then random bytes | hangs in `PlayReplayFromHD` | plays the whole buffer (63 frames) |

A cut-short file is what a full disk, or a crash while F2 writes, leaves behind.

**Decided.** Read at most `REPLAY_NUM_BUFFERS` buffers. Keep each one only if it is whole and walks packet by packet
to its end packet inside its 100,000 bytes. Play the buffers kept before the first one that isn't. When none is kept,
play nothing and start the recording again (the buffers the file was read into hold none of it now). A file PC's
`SaveReplayToHD` wrote whole reads as before.

**Next.** The other causes are in their own pull requests.
