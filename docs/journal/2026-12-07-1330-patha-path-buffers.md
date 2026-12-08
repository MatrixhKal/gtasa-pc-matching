# 2026-12-07: the user folder's and saves' paths fit their buffers (pathA, #4427)

Part of #4427: paths and the user folder, pathA. The other cases are in pathA's results comment on #4427.

**Done.** Read every path buffer the save, settings, gallery, stats and user-track code fills: `CFileMgr`'s root and
current folder (128 bytes), `InitUserDirectories`' three folders (256, Windows), `DefaultPCSaveFileName` and the
slots' names (`MAX_PATH`), `ms_LoadFileName` and `ms_LoadFileNameWithPath` (100). The ports hide the long case: a
folder over 64 bytes reaches the game as `/proc/self/fd/<n>` (#4562). The Windows exes give the game the registry's
documents folder as it is. So a scratch i386 ASan build of the port (headless, `scene-hook.patch` plus a test block
that loads slot 0, saves slots 1 and 8, writes the settings, `stats.html` and a gallery photo) ran with that alias
turned off, on user folders of 90, 120, 200 and 250 bytes.

**Learned.**

| user folder | main | with the change |
|---|---|---|
| 90 bytes | the game aborts at the load (`*** buffer overflow detected ***` in `OpenFileForReading`'s `strcpy`) | loads, saves, settings, stats, photo |
| 120 bytes | the same abort | all work |
| 200 bytes | the same abort | all work |
| 250 bytes | the same abort | no abort; the saves' names don't fit `MAX_PATH`, the saves fail (a Windows documents folder this long now falls back as below) |

A save's full name is the user folder plus `\GTASAsf1.b` (11 bytes), copied into 100 bytes: from a user folder of 89
bytes the `strcpy` and the `sprintf` after it run over `ms_LoadFileNameWithPath` and the slots' names after it. MSVC
has no such check, so on Windows that's silent: the load file's name runs into the next one and the open fails, or
the slots' names are overwritten. "My Documents" in a OneDrive folder of a company with a long name
(`C:\Users\<name>\OneDrive - <company>\Documents\GTA San Andreas User Files`), or a long user name in UTF-8, reaches
89 bytes. `CFileMgr::SetDirMyDocuments` copied the user folder (up to 255 bytes) into 128 with `strcpy`, and
`InitUserDirectories`' `strcat`s ran past 256 from a documents folder of 229 bytes.

**Decided.** `MAX_PATH` buffers (the longest path Windows' A file functions take) and bounded copies everywhere a
folder or save name is built: `CFileMgr` (`Initialise`, `ChangeDir`, `SetDir`, `SetDirMyDocuments`), `C_PcSave`
(`SetSaveDirectory`, `GenerateGameFilename`, `DeleteSlot`), `CGenericGameStorage` (`OpenFileForReading`,
`MakeValidSaveName`). `InitUserDirectories` on Windows takes a documents folder only if it and "\GTA San Andreas User
Files\User Tracks" fit `MAX_PATH`, else it does what PC does without a documents folder ("data"); the registry's value
is ended with a 0. No file format changes.

**Next.** The Windows exes' code page (a user name outside it), and the port's lookup of the user's own folder names.
