# 2026-12-07: the Windows exes keep the user files in a writable folder when Documents can't be used (wdatA, #4427)

Part of #4427: what roA left on Windows (the ports' side is roA's #5518). wdatA.

**Done.** Read `InitUserDirectories` (osw.cpp), `CFileMgr::SetDirMyDocuments` (#5518's bool), `C_PcSave`'s save
names, the user tracks' `UserFilesFolder`, and how the exes are linked (`tools/windows.py`, ide/vs2025). Then built a
probe with MinGW (x64) of the function's own text, cut from osw.cpp, with stubs for `CFileMgr::GetRootDirectory` and
`psWarningMessage`, doing what the writers do with the folder (a save by its full name, `SetDirMyDocuments`' `chdir`
and `gta_sa.set` by its bare name), once from origin/main's osw.cpp and once from the fix's. It ran under Wine 11.0 in
a private prefix (a private HOME, so its Documents was a real folder there) with the game folder a read-only
"C:\Program Files\Rockstar Games\GTA San Andreas" (Unix permissions, which Wine reports as access denied).

**Learned.** A Windows player gets the user files in `<game>\data` when the registry's "Shell Folders" key has no
"Personal" value, or (since #5507) one too long for the user folder's paths. `data` is relative: it's the current
folder's, the game's at start. In Program Files without administrator rights that can't be written by the x64 exe
(UAC's VirtualStore is for 32-bit processes only), nor by an exe with a manifest giving an execution level (Visual
Studio's build embeds asInvoker; #5511 embeds one in `tools/windows.py`'s too). PC also gave the documents' user
folder when it couldn't be made (a stale "Personal", Controlled folder access, a read-only documents folder): its
`chdir` failed, and since #5518 the settings, stats, replay and photos are skipped and every save fails.

| case (game folder read-only unless said) | PC's (origin/main) | the fix |
|---|---|---|
| "Personal" set and writable | Documents; save and `gta_sa.set` written | the same |
| no "Personal" | `data`: save and `gta_sa.set` fail | Documents (the shell's) |
| no "Personal", game folder writable | `data`: both written there | Documents (the shell's) |
| "Personal" too long (#5507's fallback) | `data`: both fail | Documents (the shell's) |
| "Personal" stale (`D:\gone\Documents`) | that folder: `SetDirMyDocuments` false, both fail | Documents (the shell's) |
| Documents read-only | `SetDirMyDocuments` false, both fail | `%LOCALAPPDATA%\GTA San Andreas User Files` |
| Documents and LocalAppData read-only, game folder writable | both fail | `<game>\data` |
| nothing writable | both fail, nothing said | both fail; one message box listing the three folders |

The probe's write test leaves nothing behind (`gta_sa.wtest`, made with `FILE_FLAG_DELETE_ON_CLOSE`).

**Decided.** `InitUserDirectories` chooses once, at its first call (`psInitialize`), the first folder where "GTA San
Andreas User Files" can be made and a file written: the registry's documents folder (PC's), the shell's
(`SHGetFolderPathA(CSIDL_PERSONAL)`, if the registry has none or another), `%LOCALAPPDATA%`
(`CSIDL_LOCAL_APPDATA`: local, not roaming, as User Tracks and the photos can be large), then PC's `data` by its full
name. Gallery and User Tracks are made in it on every call, as PC made them. When none can be written the player is
told once by `psWarningMessage`, and the documents' folder is given, so the writers fail as #5518 has them. The
layout and the files are PC's. A player whose saves were in `data` because of PC's fallback now finds an empty list:
moving them to the new folder keeps them (the wiki's entry says so). The A function follows the process's code page,
UTF-8 with #5511. The Linux and macOS ports' `InitUserDirectories` (osw_linux.cpp) is not changed.

**Next.** A real Windows 10/11 check: the x64 release in Program Files as a standard user with "Personal" removed
(the saves in Documents), with Controlled folder access on (LocalAppData, and whether Windows Security shows its
notice for the write test), and everything read-only (the message box before the window).
