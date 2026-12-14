# 2026-12-10: the acquaintance scan asks only the four event types it fills (fixA, #4427)

**Done.** `CPedAcquaintanceScanner::FindClosestAcquaintance` (PedIntelligence.cpp) builds a list of the acquaintance
events (hate, dislike, respect, ignore) and asks `CDecisionMakerTypes::HasResponse` whether the ped's decision maker
responds to any. PC's array had room for `MAX_NUM_ACQUAINTANCE_TYPES` (5) and passed 5, with four filled. When none of
the four had a response, `HasResponse` read the fifth from the stack as an event type and indexed `m_eventIndices[96]`
with it. It now passes the four.

**Learned.**
- **The game's own data never reaches the fifth.** `CDecision::HasResponse` counts any choice that isn't `TASK_NONE` as
  a response, and the empty choices hold -1 (`SetDefault`, and the files' unused columns), the "original bug" at
  `CDecision::HasResponse`. Every decision maker in `data/decision/allowed/` (and the defaults for events a file
  doesn't list) answers yes to hate already. msanA's MSan sweep (119 missions twice, free roam) never reported it, and
  a probe at the fifth read printed nothing in 119 missions and 9 minutes of free roam.
- **It's reached with a decision maker that answers none of the four**, e.g. a changed `.ped` file with six
  `TASK_NONE` choices for events 36, 37, 39 and 7 (ignore isn't in `PedEvent.txt`, so it reads index 0, event 7's
  decision). Then MSan reports `use-of-uninitialized-value` in `HasResponse`, the value from `acquaintanceEvents` in
  `FindClosestAcquaintance`'s frame, and the x86-64 build crashes (SIGSEGV) on SWEET2 and GROVE2 at once.
- Filling the fifth with `EVENT_ACQUAINTANCE_PED_LIKE` would change which peds are scanned wherever the four have no
  response, so it isn't done: four is PC's answer wherever PC didn't read garbage.

**Checked.** The x86-64 headless null port, detA's measuring tree with `$GTASA_SCENE_REPEATABLE`, fpsF's save, exact
30 fps: with the changed `.ped` files, MSan before (the report, then the crash) and after (no report, both missions
run 60 s); with the stock files, the 119 missions of msnSan's kit (75 s each) and 180 s of free roam at three places in
Los Santos play frame for frame the same before and after (positions, speeds, `rand()` state, mission variables).

**Next.** Nothing. The `-1` choices counting as responses (`CDecision::HasResponse`) is a separate behaviour question
(bugInv's F list).
