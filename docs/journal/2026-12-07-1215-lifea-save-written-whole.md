# 2026-12-07: a save is written whole or not at all (lifeA, #4427)

Part of #4427: the game's lifecycle on the ports (quitting, signals, focus, window changes), lifeA. The other cases
are in lifeA's results comment on #4427.

**Done.** A scratch build of the i386 port (SDL2 window, null renderer, `scene-hook.patch` and a test block that saves
to slot 2 every 60 frames and, with `LIFE_SAVE_STALL_MS`, waits after each 50 KB buffer written, as a slow disk would)
ran on a private Xvfb with openbox. Slot 2 held an older, valid save. The game was sent SIGTERM, SIGINT, the window's
close (WM_DELETE_WINDOW), SIGHUP and SIGKILL after the save's first buffer, and a full disk was made with
`RLIMIT_FSIZE` at 150,000 bytes (writes past it fail with EFBIG, as with ENOSPC).

**Learned.**

| cut | main (PC's code) | with the change |
|---|---|---|
| SIGTERM, SIGINT, window close (5 each) | the save ends, then the game quits: SDL turns them into its quit event, read after the frame | the same |
| SIGHUP (5) | slot 2 is a 51,200-byte file with a bad checksum: the old save is lost | slot 2 is the old save, valid; `GTASAsf2.b.tmp` is left |
| SIGKILL (5) | the same as SIGHUP | the same as SIGHUP, fixed |
| full disk | slot 2 is a 150,000-byte file with a bad checksum, and the game aborts (double `fclose`, a separate pull request) | slot 2 is the old save, valid |

PC's `OpenFileForWriting` opens the slot's own file with "wb", so the old save is gone before the first byte of the
new one is written. A save takes a few milliseconds, but a crash, a power cut, SIGKILL, SIGHUP (a terminal closed
under the game) or a full disk at that moment costs the player both saves.

**Decided.** The save is written to `<slot file>.tmp` and moved over the slot's file with
`MoveFileExA(MOVEFILE_REPLACE_EXISTING | MOVEFILE_WRITE_THROUGH)` once it's whole; a failed save deletes the `.tmp`.
The file's bytes are PC's. The port's win32.cpp gets `MoveFileExA`: `fsync` of the file, then `rename`, the paths
resolved as `DeleteFileA`'s are. A `.tmp` a killed save leaves behind is overwritten by the next save, and nothing
reads it.

**Next.** The full disk's double `fclose` (its own pull request), and the rest of lifeA's cases.
