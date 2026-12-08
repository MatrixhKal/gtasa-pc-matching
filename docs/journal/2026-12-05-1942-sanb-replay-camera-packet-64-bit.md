# 2026-12-05: the replay's camera packet keeps PC's 0x58 bytes on 64-bit (#4421, sanB)

Found by the first sanitizer run of the x86-64 build (sanB; #5333's `GTASA_PORT_SANITIZE`, the headless null
renderer). The matching builds don't define `GTA_PORT`, so their bytes are unchanged.

**Done.** `CPacketCamera` (replay.h) holds the camera's matrix as a `CMatrix`, whose `RwMatrix` pointer makes it 0x50
bytes and 8-aligned on 64-bit targets (0x48 and 4 on PC). The packet's `m_vecPlayerCoors` moved from 0x4c to 0x58,
past the 0x58 bytes the recording gives the packet (`REPLAY_PACKET_CAMERA_SIZE`), and the clock and weather packets
recorded next overwrote it. On playback, the replay camera's target (`PlaybackCamTarget*`, which the look-around camera
and the fixed and top-down camera modes use) and `FindFirstFocusCoordinate`'s point, around which `TriggerPlayback`
loads the scene, were made of those packets' bytes. Measured with a scratch probe while driving from fpsF's save on
Grove Street: on x86-64 the focus was (2545, -568, 0.5) with the player at (2499, -1645, 13.5); on i386, and on x86-64
with the fix, it is the player's position. Under `GTA_PORT` the packet's matrix is `CMatrixSerialize` (PC's 32-bit
layout, Arch64Serialize.h, as the saves use), written with `CopyToMatrixSerialize` and read with
`CopyFromMatrixSerialize`. The packet is PC's 0x58 bytes on every target, so a replay buffer has PC's layout too.
`static_assert`s check each packet class's size against the size the recording and playback step over; only the camera
packet's differed.

**Learned.** UBSan's `-fsanitize=alignment` report (`CPacketCamera` at an address that isn't 8-aligned) is what pointed
at it: of the ~900 64-bit-only misalignment sites the run reported, the rest are PC's and RenderWare's 4-byte
alignment of memory that 64-bit types live in (RW's free lists, the FX memory pool, 2dfx blocks), harmless on x86-64
and arm64. This one was a layout bug.
