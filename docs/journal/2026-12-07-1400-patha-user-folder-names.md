# 2026-12-07: the port takes the user's own folder names as they are (pathA, #4427)

Part of #4427: paths and the user folder, pathA. The other cases are in pathA's results comment on #4427.

**Done.** A scratch i386 ASan build of the port (headless, null renderer, OpenAL's null driver, `scene-hook.patch` plus
a test block that loads slot 0, saves to every slot, lists the slots, writes the settings, `stats.html` and a gallery
photo, scans "User Tracks" and opens a decoder for each track), on symlink shadows of the user's install, with user and
data folders named in many ways. The user tracks were a WAV, an Ogg and an MP3 with non-ASCII, quote, `%` and emoji
names, and one nine folders deep (a 500-byte path).

**Learned.**

| user / data folder | main | with the change |
|---|---|---|
| é ü, Cyrillic, CJK, emoji, `it's "q" %s %n 100%`, 211 and 323 bytes (user); é/Cyrillic/CJK/emoji/quote/`%s` short and 326 bytes long (data) | all work: load, 8 saves, settings, stats, photo, 3 tracks found and decoded | the same |
| user folder `.../b'q"%s\b` | the save doesn't load ("not valid"), every save fails, no photo, the scan fails; `gta_sa.set` and `stats.html` were written into the data folder (the chdir to the user folder failed) | all work |
| user folder ending in a dot (`udot.`) or a space | the slot's existing file saves; new slots, the photo and the scan fail | all work |
| user folder `Saves` beside `saves`, `SAVES`, `sAves` | slots 2-8, `Gallery/` and the scan's files went to `saves/` | all in `Saves/` |
| data folder `.../data\bs` (`--data`) | "can't open the data folder" | starts and plays |
| missing user folder (three levels) | made, all work | the same |

`ResolvePath` (win32.cpp) turns every backslash into a slash and, for a path not on disk as written (any new file),
matches each component without case after dropping its trailing spaces and dots, as Win32 does to the game's names. The
user's folder is a Linux path: its backslash is a character, its trailing dot is part of its name, and its case is
exact.

**Decided.** A component on disk as spelled is taken as it is; only then Win32's rules and the match without case. The
game's own names aren't on disk as spelled (`DATA\MAPS\...`), so they're found as before, and the folders above them
are found with `access` instead of a directory listing each. A folder with a backslash in its path is given to the game
as `/proc/self/fd/<n>` (macOS: the `/tmp` link), as a long one already was; `--data`/`$GTASA_DATA` are tried as given
first.

**Next.** The Windows exes' code page.
