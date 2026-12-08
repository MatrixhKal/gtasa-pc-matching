# 2026-12-07: saving a replay where replay.rep can't be written no longer crashes (repA, #4427)

Part of #4427: the instant replay on the 64-bit builds, repA. The run matrix and the other causes are in repA's results
comment on #4427.

**Done.** `CReplay::SaveReplayToHD` (F2) ran on the i386 and x86-64 ASan builds with a folder named `replay.rep` in the
user folder. A folder of that name makes the open fail, as a read-only `replay.rep` or user folder would.

**Learned.** `SaveReplayToHD` tests the file id with `fid >= 0`. A failed open is 0 (fopen's NULL; CFileMgr's id is
the `FILE` pointer shifted, never negative), so it passes. The game then wrote the header and the buffers through a
NULL `FILE` and crashed in `fwrite`. PC's code has the same test, with the same NULL. CFileMgr's other callers test
`fid > 0`, or test for 0.

| `replay.rep` can't be opened | i386 | x86-64 |
|---|---|---|
| main | SIGSEGV in `fwrite` at the save | the same |
| this change | no file written; the replay plays, and 10 s of play follow | the same |

**Decided.** `if (fid > 0)`, as CFileMgr's other callers. Nothing is written when the file can't be opened.

**Next.** The other causes are in their own pull requests.
