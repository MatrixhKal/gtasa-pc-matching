# 2026-12-10: SET_SEQUENCE_TO_REPEAT sets the script's sequence (fixA, #4427)

**Done.** `COMMAND_SET_SEQUENCE_TO_REPEAT` (script9.cpp) checked the script's sequence id but set the repeat mode of
`CTaskSequences::ms_taskSequence[ms_iActiveSequence]`, the sequence open for adding tasks. It now sets
`ms_taskSequence[iSequenceTaskID]`.

**Learned.**
- **No change for the stock scripts.** All 154 live calls in sa_scm_sources, in 37 scripts (the three gyms, the
  lowrider and pool games, the race tour, and missions from SWEET1 to FINALEB: STRAP1-3, RIOT2, HEIST2/4/9, CASINO2/4/10,
  SYN2/4/5/7, WUZI1/2/4...), sit between their own sequence's `OPEN_SEQUENCE_TASK` and `CLOSE_SEQUENCE_TASK`, with no
  WAIT and no other sequence opened between, so the open sequence is the script's and the two indexes are the same. Six
  more calls are commented out.
- **After `CLOSE_SEQUENCE_TASK`** (which sets `ms_iActiveSequence` to -1) PC wrote `ms_taskSequence[-1]`, 16 bytes
  before the array in the x86-64 build (ASan: global-buffer-overflow, a 4-byte write), and the script's sequence
  didn't repeat. A script written that way (a mod, or a later change to main.scm) gets what it asked for now.

**Checked.** A scratch test block on the x86-64 headless ASan+UBSan port (detA's measuring tree, fpsF's save): a script
of the hook's runs `OPEN_SEQUENCE_TASK`, then `CLOSE_SEQUENCE_TASK` and `SET_SEQUENCE_TO_REPEAT ... 1` through their
handlers. Before: the ASan report, and the sequence's repeat mode 0. After: no report, repeat mode 1. Called while open
(SET then CLOSE), both give repeat mode 1 with no report. With the stock data the 119 missions of msnSan's kit and
180 s of free roam at three places play frame for frame the same before and after (together with the pick-up fix).
