# 2026-12-07: the replay buffers are 4-aligned for their packets (repA, #4427)

Part of #4427: the instant replay on the 64-bit builds, repA. The packet layouts, the run matrix and the other causes are
in repA's results comment on #4427.

**Done.** Each packet's offsets and size were printed from the i386, x86-64 and aarch64 builds. All three match PC's
layout, already held by replay.h's size checks (#4421, #5341). The replay itself ran on each build (record, play, save
`replay.rep`, load it in the others), also under ASan+UBSan and under UBSan's alignment check alone.

**Learned.** `CReplay::Buffers` is a `uint8` array, so it asks for no alignment. The packets are read and written in
place through their classes, which need 4 bytes (floats and 32-bit members), at offsets that are multiples of 4. The
i386 port's linker put the array at an odd address (`0x56babeed`, `0x584191bd`), so every packet access was
misaligned. That is undefined behaviour: UBSan's alignment check reported 416 sites in replay.cpp. x86 forgives it, so
nothing visible went wrong. The 64-bit builds had the array 16-aligned by chance of their ABI. The ASan builds hid it:
ASan aligns globals.

| i386 port, `-fsanitize=alignment` | `Buffers` mod 16 | replay.cpp alignment reports |
|---|---|---|
| main | 13 | 416 |
| this change | 0 | 0 |

The same `replay.rep` files played back position for position as before, at every frame, on i386 and x86-64.

**Decided.** `__declspec(align(4))` on the declaration, as TempColModels.h does for its array (the compat header maps
it for the ports). The bytes of the packets and of `replay.rep` don't change.

**Next.** The other causes are in their own pull requests.
