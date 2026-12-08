# 2026-12-07: an empty save file is corrupted, not a save (pathA, #4427)

Part of #4427: paths and the user folder (non-ASCII and long paths, a full disk, a read-only or missing user folder),
pathA. The other cases are in pathA's results comment on #4427.

**Done.** A scratch i386 ASan build of the port (headless, null renderer, OpenAL's null driver, `scene-hook.patch` and a
test block that saves to every slot, lists the slots as the menu does and loads slot 0) on the user's install through
a symlink shadow. A full disk was injected into the save's writes with an `LD_PRELOAD` library: `fwrite` to a
`GTASAsf*` file fails with ENOSPC after N bytes. Slot files were also cut by hand to 0, 100, 101 and 100,000 bytes.

**Learned.**

| case | main before (lifeA's #5504 in) | with the change |
|---|---|---|
| slot file of 0 bytes | listed as a save (name empty), `CheckDataNotCorrupt` true; loading it starts a new game (day 1, $0) | listed as corrupted (FEC_SLC); loading it gives the load error |
| slot file of 100 or 101 bytes | corrupted | corrupted |
| slot file of 100,000 bytes (a save cut short) | corrupted | corrupted |
| ENOSPC during a save over a slot (100,000 bytes, 0, 202,700) | PC's code: the slot's file cut there (the old save lost); since #5504 the old save is kept, no `.tmp` left, the menu says the save failed | the same as #5504 |

An empty file is what PC's exe (and this game before #5504) leaves after a save on a full disk: `OpenFileForWriting`
empties the slot's file and the first write fails. Saves move between PC's exe and the ports, so such files exist.
`CheckDataNotCorrupt` reads the file in work buffers and compares the sum with the last four bytes of the last buffer
read. `OpenFileForReading` sets `ms_WorkBufferSize` to a whole buffer, so with no buffer read the test of its size passed
and the "checksum" was the fresh work buffer's bytes 0xc7fc-0xc7ff. On this build that memory is zero, and the sum of
nothing is zero: a match. `PopulateSlotInfo`, before that, took the slot's name and date from `slotData` whatever
`Read` returned.

**Decided.** A file of which no buffer was read fails the check (`ms_FilePos == 0`). A short header read leaves `slotData`
zeroed, so the slot is listed (an empty name) and the check marks it corrupted, as any damaged file is. Nothing else
changes: a valid save checks the same, and the file format is PC's.

**Next.** pathA's other cases: the paths' buffers on Windows, the port's lookup of the user's own folder names, and the
Windows exes' code page.
