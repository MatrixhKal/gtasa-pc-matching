# 2026-12-10: six loaders and checks hardened against bad data (fixG, #4427)

**Done.** The hardening half of bugInv's "low-value B items" (#4427 comment 7585480566), one sweep PR. None is reached
with the stock files; each crashes, hangs or reads garbage on a damaged or modded one.
- `_rpSkinSplitDataStreamRead` (bsplit.c): when a skinned DFF's split data couldn't be read, PC freed the split data's
  address inside the skin (a free-list block) instead of its buffer. Now `_rpSkinSplitDataDestroy`; the load fails as
  before.
- `CDecisionMakerTypes::LoadEventIndices` (Init_overlay.cpp): PedEvent.txt's event number was used unchecked, so a line
  with no number (the last line's number again, or unset) or a number outside the table wrote anywhere. Such a line is
  skipped and keeps its index, so the lines after it keep theirs.
- `CPedGeometryAnalyser::ComputePedHitSide`: `iDir` was unset when every dot test fails (a NaN hit velocity). Android's
  `= 0`.
- `CRadar::DrawLegend`: `pText` was unset for sprites 0-2, 4 and 56, and PC printed it. Now NULL, and no name is printed.
- `CVehicleModelInfo::LoadVehicleColours` (FileLoader_overlay.cpp): the colour line's '#' scan had no end test.
- `CMenuManager::ProcessMissionPackNewGame` (Frontend_PC.cpp): a uint8 counter never reached a pack file's size over 255
  bytes, so "New Game" hung. Now an int32.

**Checked.** A scratch tree of origin/main with the scene hook, detA's measuring tree and env-gated test blocks; x86-64
headless null port, clang -O1 (plain, ASan+UBSan, MSan); fpsF's save; corrupt files only in symlink shadows of the
install.
- A skinned ped (bmydj.dff in a reflink copy of gta3.img) with numMeshes 1, numRLE -17: a 0-byte split block. Before:
  `free(): invalid pointer` abort (ASan: attempting free on address which was not malloc()-ed, bsplit.c:122). After: the
  model fails to load and is asked for again, 300 frames, no report. (male01.dff was no good: CreateAnimAssocGroups
  loads it at start-up and doesn't test the clump.)
- PedEvent.txt with `EVENT_FIXG_BAD 1000000000`: before, SIGSEGV in LoadEventIndices at start-up; after, plays.
- A NaN hit velocity: before, MSan use-of-uninitialized-value and side -2147481675; after, 0 and no report.
- Legend entries 0, 1, 2, 4, 56: before, MSan in CFont::PrintString from DrawLegend, then SIGSEGV; after, all drawn.
- carcols.dat's colour 1 line padded to 1020 characters with no '#': before, ASan stack-buffer-overflow
  (FileLoader_overlay.cpp:2655); after, no report, plays.
- A 307-byte MPACK.DAT: before, the scan never returns (killed at 200 s); after, it returns at once.
- Stock data: 25 of msnSan's missions, 75 s each, REPEATABLE at exact 30 fps: 25 of 25 identical before and after.
