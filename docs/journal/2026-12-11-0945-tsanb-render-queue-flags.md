# 2026-12-11: the render queue's thread reads its flush and finish requests atomically (tsanB, #4427)

**Done.** tsanB's ThreadSanitizer sweep (#4427) ran the Vulkan renderer for the first time under ThreadSanitizer, in a
private headless KWin (RADV), for Frame Pacing's present waits (#5637, #5646). tsanA's runs used the null renderer, so
the render queue hadn't been under ThreadSanitizer before. One three-minute run made 235 reports in 3 buckets, all
from one pattern in RWMBR's `RenderQueue.cpp`:
- **The main side is atomic.** Since #4654, the main thread stores `flushQueue` and `finishQueue` atomically
  (`Flush`, `Finish`), and the queue thread's sleep test (`GraphicsThreadHasWork`) loads them atomically.
- **The thread's loop was plain.** `GraphicsThread`'s own loop read them plainly, cleared them with plain stores, and
  read `KillGraphicsThread` plainly.
- **What ThreadSanitizer then reports.** With no atomic load on the thread's side, it sees no hand-over from the main
  thread. It reports each flag (`GraphicsThread` against `Flush` and `Finish`, 99 and 88 reports), and
  `ApplyQueued`'s read of `mainPointer` against the flush's `Reset` (48).

**Fix.** The loop loads and clears the three flags with the same `__atomic` calls the rest of the file uses. The
semaphores that end `Flush` and `Finish` are unchanged.

**Checked.** The same Vulkan run (30 fps limit, FramePacing on, free roam with SDL's virtual pad plugged in and out):
235 reports in the 3 buckets before, none after. LA1FIN2 and a five-minute free roam (5,400 paced present waits, all
timed by VK_EXT_present_timing) had none either. Both ran at 30.6 fps with ThreadSanitizer, the same as before.

**Left.** `TraceRate`'s counters (GTASA_PORT_RATE's per-second line), which the main thread adds to and the queue's
thread prints and clears, are listed in `tsan.supp` as a trace line's off-by-one.
