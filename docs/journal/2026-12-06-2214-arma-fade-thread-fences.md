# 2026-12-06: the smooth-fade thread's requests cross threads in PC's order on arm64 (GTA_PORT, armA, #4427)

**Done.** armA ran a deterministic aarch64-against-x86-64 differential of the Linux port (#4427): two headless
null-renderer ports of one tree with clang 23 at -O2, aarch64 under qemu-aarch64. Every scenario was frame-identical
(see the #4427 results comment). qemu-user on an x86 host can't show arm64's memory ordering, so the port's threads
were read instead. The CD stream (a mutex and conditions), the stream thread (its critical section) and the renderer's
queue (its mutex) hand their data over under locks. The smooth-fade thread doesn't: `RequestFade` stores a request's
fields and then its `state`, and `Service`, on the fade thread, tests `state` and then reads the fields. The thread
hands a slot back the same way: a NULL source, then `IDLE`.

**Learned.** x86 keeps both orders (stores reach other cores in program order, loads aren't reordered with loads), and
clang keeps the source order of the stores (`timeRequested`, then `state`, in the aarch64 code without the fences). arm64 needn't, which is
the message-passing case its memory model allows. Possible results on Apple Silicon: an `ACTIVE` request read with the
slot's previous duration, time and finishing volume, which finishes at once and stops the new source if the old request
stopped its own. Or the thread's NULL source landing after the next request's source, so the slot never ends and its
`AddRef` and `g_numSoundChannelsUsed` leak. Android's thread (on ARM) has the same code and no barrier.

**Decided.** Under `GTA_PORT` with a GNU compiler, release fences before each `state` store that hands data over and
acquire fences after the reads that take it. On x86 these emit no instruction. On arm64 they're `dmb ish`/`dmb ishld`.
The MSVC Normal build (x86 and x64 only) and the matching builds are unchanged. docs/linux-port.md's arm64 table says
so.

**Next.** Nothing measured needs more. The stream thread's unlocked status reads (play time, track ids) are single
words with no data behind them.
