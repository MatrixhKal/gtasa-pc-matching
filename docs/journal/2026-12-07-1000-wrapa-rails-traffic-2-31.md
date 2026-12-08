# 2026-12-07: traffic on rails keeps its links past 2^31 ms of game clock (wrapA, #4427)

Part of #4427: the game clock's integer limits (wrapA). The script half is #5487; the other families are in their
own pull requests, and the inventory is in wrapA's results comment on #4427.

**Done.** chunk 1 of the inventory flagged `CCarCtrl::UpdateCarOnRails`'s link test as the one 2^31 site with
gameplay effects. Measured it on wrapA's scratch tree (origin/main 9731f5a6a, fixDiff's kit with #5342's hook, the
x86-64 headless null-renderer port, clang 23 -O3, a fixed 30 fps, fpsF's "Los Sepulcros" save). A scratch hook puts
the loaded clock where asked, and a switch gives PC's test or the fix. A logger counts the on-rails link picks and the
explosions, and the fires once a game second.

**Learned.** The test is PC's `(Int64)now >= TimeToLeaveLink + TimeToGetToNextLink`. The two are `Int32`s, so the sum
is a signed 32-bit number widened to 64 bits, against the clock widened as unsigned. `TimeToLeaveLink` holds the
clock. So from 2^31 ms on (24.9 days of play; the clock is saved and a load only resets it past 4140000000, so a save
from then on loads straight into it) the link's end is negative and the test is true on every frame for 24.9 days:

- each car on rails takes a new link every frame and `TimeToLeaveLink` runs ahead of the clock by a link each frame;
- `Interp`'s unsigned `now - TimeToLeaveLink` is then near 2^32, so the car is put far along or past its curve;
- cars jump about, pile up and burn: chains of car explosions and fires around the player in free roam.

How it showed: a save made just after 2^31, loaded again with its clock moved, had a pile of exploding cars and a
spreading fire near the player in every run with the clock past 2^31 (2147544714 up to 4000000000) and in none
below it (2000000000 up to 2146496138). The explosions' backtraces were `CAutomobile::ProcessCarOnFireAndExplode`.

Measured, 9000 frames (300 s) of free roam each:

| loaded clock | test | drive: link picks / explosions | foot: link picks / explosions / most fires |
|---|---|---|---|
| 99426658 (the save's) | PC | 584 / 1 | 633 / 0 / 0 |
| 2^31 - 30 min | PC | 506 / 1 | 714 / 0 / 0 |
| 2^31 - 60 s (crossing) | PC | 2699 / 5 | 1583 / 27 / 36 |
| 2^31 - 60 s (crossing) | fix | 449 / 0 | 472 / 3 / 14 |
| 2^31 + 1 h | PC | 1133 / 9 | 1961 / 32 / 27 |
| 2^31 + 1 h | fix | 378 / 0 | 592 / 0 / 0 |
| 3500000000 | PC | 425 / 10 | 8687 / 34 / 17 |
| 3500000000 | fix | 866 / 0 | 698 / 0 / 0 |

(The fix's crossing foot run had one car fire of its own, as runs below 2^31 sometimes do.)

fixDiff's 68 missions, two seeds each, 240 s from the trigger, loaded at 2^31 + 1 h: PC's test had explosions in 61 of
138 runs, 542 in all; the fix 22 runs, 32 in all; PC's test at the save's own 27.6 h 23 runs, 34 in all. The
missions' outcomes were about the same in all three (their own cars aren't on rails).

**The change.** The link's end is compared as the clock's signed difference from the unsigned sum, PC's answer below
2^31 and right across 2^31 and 2^32. Every way onto the rails sets `TimeToLeaveLink` from the clock (the generation,
`CAutoPilot::ModifySpeed`), so the end is never more than 24.8 days behind. A car that falls behind still takes one
link a frame until it catches up, as on PC.

**Next.** None from this.
