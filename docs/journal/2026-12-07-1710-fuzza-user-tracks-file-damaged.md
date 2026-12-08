# 2026-12-07: a damaged sa-utrax.dat no longer crashes the user-track radio (fuzzA, #4427)

Part of #4427: fuzzing the files the ports read back from the user folder, fuzzA. The other files and their results are
in fuzzA's results comment on #4427.

**Done.** `CUserTracksStuff::readSaUtraxDat` and the code that uses its tracks (`GetNextTrackID`, `GetTrackPath`,
`CreateDecoder`) were fuzzed with libFuzzer inside the running i386 and x86-64 ports (clang, ASan and UBSan, the null
renderer). The seeds were the `sa-utrax.dat`/`sa-ufiles.dat` pairs that real scans wrote. On main it crashed in each
build's first minutes. With this change it ran 30 minutes per build, 4.1 million inputs on x86-64 and 3.8 million on
i386, with no finding. Then 75 hand-made damaged pairs were run on each build, before
and after: each of a track's offset, length and type set to -1, 0, 5, 100000, INT_MAX and INT_MIN, on the first and the
last track, in the radio and the random play modes; `sa-ufiles.dat` cut short or empty; `sa-utrax.dat` cut mid-track.

**Learned.** `readSaUtraxDat` takes `size / 12` tracks and reads them as they are; nothing checks them.

| damaged pair (i386 and x86-64 alike) | main | this change |
|---|---|---|
| a type that isn't 1-4 (-1, 5, 100000) | `CreateDecoder` reads `m_bDecoderAvailable[type]` out of bounds (UBSan); a large one crashes (SIGSEGV) | that track and the ones after it are dropped |
| a path length of -1 | `GetTrackPath` allocates 0 bytes and writes its terminator before the block (ASan heap-buffer-overflow) | dropped |
| a path length of INT_MAX or INT_MIN | `GetTrackPath`'s `new[]` fails: the game aborts | dropped |
| a path outside `sa-ufiles.dat` (offset or length too large, or the file cut short) | the path is whatever the allocation held (no report, a garbage path) | dropped; `GetTrackPath` also gives no path if the file has shrunk since |
| `sa-utrax.dat` not whole tracks | the cut track is read as garbage | the whole tracks before it are kept |
| all 75 pairs, per build | 16 end the game (crash or abort); 12 give ASan reports and 20 UBSan reports | the game goes on after all 75; no reports |

Of the 316 `sa-utrax.dat` files that earlier agents' real scans left on this machine, 239 pass the new check whole. The
other 77 are lifeB's scans quit half-way (their last track's path runs past `sa-ufiles.dat`) and 5 of dirA's runs
without an `sa-ufiles.dat`. A whole scan always passes, as it writes each track's path, of 1-65535 bytes, right after
the last, with a type from `getAudioFileTypeByName`, which is never 0.

**Decided.** Keep the tracks up to the first one that a scan can't have written. A file with none is taken as no file
(no tracks until the next scan), as PC does for an empty one. A whole file reads exactly as before. `GetTrackPath`
gives no path when `sa-ufiles.dat` is shorter than the track says, rather than PC's unread bytes.

**Next.** gta_sa.set's own causes are in their own pull request.
